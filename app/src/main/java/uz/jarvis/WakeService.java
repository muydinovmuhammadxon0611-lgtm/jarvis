package uz.jarvis;

import android.app.*;
import android.content.Intent;
import android.os.*;
import android.speech.*;
import java.util.*;

public class WakeService extends Service implements RecognitionListener {
    SpeechRecognizer rec;
    final Handler handler = new Handler(Looper.getMainLooper());
    final Runnable listen = this::listen;

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("wake", "Jarvis", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, WakeService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "wake")
                .setContentTitle("Jarvis is listening")
                .setContentText("Tap to stop")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(stop).build());
        if (rec == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(this);
            rec.setRecognitionListener(this);
            later(1000);
        }
        return START_NOT_STICKY;
    }

    void later(long ms) {
        handler.removeCallbacks(listen);
        handler.postDelayed(listen, ms);
    }

    void listen() {
        if (MainActivity.visible) { later(2000); return; }
        rec.startListening(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US"));
    }

    public void onResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        String s = r == null || r.isEmpty() ? "" : r.get(0).toLowerCase(Locale.US);
        if (s.contains("jarvis") && !MainActivity.visible)
            startActivity(new Intent(this, MainActivity.class).putExtra("cmd", s)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP));
        later(1000);
    }
    public void onError(int e) { later(1500); }
    public void onReadyForSpeech(Bundle b) {}
    public void onBeginningOfSpeech() {}
    public void onRmsChanged(float v) {}
    public void onBufferReceived(byte[] b) {}
    public void onEndOfSpeech() {}
    public void onPartialResults(Bundle b) {}
    public void onEvent(int t, Bundle b) {}

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        handler.removeCallbacks(listen);
        if (rec != null) rec.destroy();
    }
}
