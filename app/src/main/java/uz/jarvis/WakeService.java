package uz.jarvis;

import android.app.*;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.widget.Toast;
import java.util.*;

public class WakeService extends Service implements RecognitionListener {
    SpeechRecognizer rec;
    View bubble;
    final GradientDrawable circle = new GradientDrawable();

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) {
            if (i != null) Prefs.get(this).edit().putBoolean("bubble", false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("wake", "Jarvis", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, WakeService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "wake")
                .setContentTitle("Jarvis button is on")
                .setContentText("Tap here to remove it")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(stop).build());
        if (bubble == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(this);
            rec.setRecognitionListener(this);
            show();
        }
        return START_NOT_STICKY;
    }

    void show() {
        int size = (int) (Prefs.DP[Prefs.get(this).getInt("size", 1)] * getResources().getDisplayMetrics().density);
        circle.setColor(0xEEFF7A1A);
        bubble = new Orb(this, circle);
        WindowManager wm = getSystemService(WindowManager.class);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.y = size * 4;
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int startX, startY;
            public boolean onTouch(View v, MotionEvent e) {
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX(); downY = e.getRawY(); startX = p.x; startY = p.y;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    p.x = startX + (int) dx; p.y = startY + (int) dy;
                    wm.updateViewLayout(v, p);
                } else if (e.getAction() == MotionEvent.ACTION_UP
                        && Math.abs(dx) < 20 && Math.abs(dy) < 20) listen();
                return true;
            }
        });
        wm.addView(bubble, p);
    }

    boolean hearing;
    final Handler timer = new Handler(Looper.getMainLooper());
    final Runnable giveUp = this::reset;

    // har safar yangi tinglovchi: eskisi qotib qolmaydi
    void reset() {
        timer.removeCallbacks(giveUp);
        hearing = false;
        if (rec != null) rec.destroy();
        rec = SpeechRecognizer.createSpeechRecognizer(this);
        rec.setRecognitionListener(this);
        idle();
    }

    void listen() {
        boolean wasHearing = hearing;
        reset();
        if (wasHearing) return; // ikkinchi bosish: to'xtatish
        hearing = true;
        circle.setColor(0xEEE02020);
        rec.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US"));
        timer.postDelayed(giveUp, 12000);
    }

    void idle() { circle.setColor(0xEEFF7A1A); }

    public void onResults(Bundle b) {
        timer.removeCallbacks(giveUp);
        hearing = false;
        idle();
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty()) return;
        String c = r.get(0).toLowerCase(Locale.US).replace("jarvis", "").trim();
        if (c.isEmpty()) return;
        Card.show(this, c);
        if (Control.on != null && Control.knows(c)) Control.on.act(c);
        else startActivity(new Intent(this, RunActivity.class).putExtra("cmd", "jarvis " + c)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
    public void onError(int e) {
        reset();
        Toast.makeText(this, "Try again (" + e + ")", Toast.LENGTH_SHORT).show();
    }
    public void onReadyForSpeech(Bundle b) {}
    public void onBeginningOfSpeech() {}
    public void onRmsChanged(float v) {}
    public void onBufferReceived(byte[] b) {}
    public void onEndOfSpeech() {}
    public void onPartialResults(Bundle b) {}
    public void onEvent(int t, Bundle b) {}

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        timer.removeCallbacks(giveUp);
        if (bubble != null) getSystemService(WindowManager.class).removeView(bubble);
        if (rec != null) rec.destroy();
    }
}
