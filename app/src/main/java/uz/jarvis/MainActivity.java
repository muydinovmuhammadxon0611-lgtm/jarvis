package uz.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.hardware.camera2.CameraManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.speech.*;
import android.speech.tts.*;
import android.view.*;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity implements RecognitionListener {
    TextView view;
    SpeechRecognizer rec;
    TextToSpeech tts;
    Handler handler = new Handler(Looper.getMainLooper());
    Runnable listen = this::listen;
    boolean active, speaking;
    long awakeUntil;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        view = new JarvisView(this);
        view.setTextSize(26);
        view.setGravity(Gravity.CENTER);
        view.setText("Say \"Jarvis\"");
        setContentView(view);
        view.setOnClickListener(v -> {
            awakeUntil = SystemClock.elapsedRealtime() + 10000;
            view.setText("Listening...");
        });
        view.setOnLongClickListener(v -> { Brain.askKey(this); return true; });
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        rec = SpeechRecognizer.createSpeechRecognizer(this);
        rec.setRecognitionListener(this);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                if (tts.setLanguage(new Locale("uz", "UZ")) < 0)
                    tts.setLanguage(new Locale("tr", "TR"));
                say("Jarvis is ready");
            } else view.setText("Voice engine not found");
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onDone(String id) { done(); }
            public void onError(String id) { done(); }
        });
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_CONTACTS}, 1);
    }

    void done() { speaking = false; later(); }
    void later() {
        handler.removeCallbacks(listen);
        handler.postDelayed(listen, 600);
    }

    void listen() {
        if (!active || speaking
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0) return;
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "uz-UZ");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        rec.startListening(i);
    }

    void say(String text) {
        text = Uzbek.reply(text);
        view.setText(text);
        speaking = true;
        rec.cancel();
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "j") != TextToSpeech.SUCCESS) {
            view.setText(text + "\n(no voice)");
            done();
        }
    }

    void torch(boolean on) {
        try {
            CameraManager c = getSystemService(CameraManager.class);
            c.setTorchMode(c.getCameraIdList()[0], on);
            say(on ? "Flashlight on" : "Flashlight off");
        } catch (Exception e) { say("Flashlight failed"); }
    }

    void open(Intent i, String name) {
        try {
            if (i == null) throw new Exception();
            say("Opening " + name);
            startActivity(i);
        } catch (Exception e) { say("I cannot open " + name); }
    }

    void app(String pkg, String name) {
        open(getPackageManager().getLaunchIntentForPackage(pkg), name);
    }

    void run(String s) {
        long now = SystemClock.elapsedRealtime();
        boolean called = s.contains("jarvis");
        if (!called && now > awakeUntil) { later(); return; }
        String c = s.replace("jarvis", "").trim();
        if (c.isEmpty()) { awakeUntil = now + 10000; say("Yes, boss"); return; }
        awakeUntil = 0;
        c = Uzbek.command(c);
        if (Actions.handle(this, c)) { later(); return; }
        String digits = c.replaceAll("[^0-9+]", "");
                Intent found = c.startsWith("open ") ? Apps.find(this, c.substring(5)) : null;
        if (found != null) open(found, c.substring(5));
        else if (c.contains("hello")) say("Hello, boss. How can I help?");
        else if (c.contains("time")) say("It is " +
                new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        else if (c.contains("flashlight") || c.contains("torch")) torch(!c.contains("off"));
        else if (c.contains("youtube")) app("com.google.android.youtube", "YouTube");
        else if (c.contains("telegram")) app("org.telegram.messenger", "Telegram");
        else if (c.contains("chrome")) app("com.android.chrome", "Chrome");
        else if (c.contains("camera"))
            open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "camera");
        else if (digits.length() >= 3)
            open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + digits)), "dialer");
        else Brain.ask(this, c);
        later();
    }

    public void onResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty()) { later(); return; }
        String best = r.get(0).toLowerCase(Locale.US);
        for (String x : r) {
            String s = x.toLowerCase(Locale.US)
                    .replaceAll("\\b(travis|jervis|service)\\b", "jarvis");
            if (s.contains("jarvis")) { best = s; break; }
        }
        view.setText(best);
        run(best);
    }
    public void onError(int e) {
        if (e != 6 && e != 7) view.setText("Microphone error: " + e);
        later();
    }
    public void onReadyForSpeech(Bundle b) {}
    public void onBeginningOfSpeech() {}
    public void onRmsChanged(float v) {}
    public void onBufferReceived(byte[] b) {}
    public void onEndOfSpeech() {}
    public void onPartialResults(Bundle b) {}
    public void onEvent(int t, Bundle b) {}

    @Override protected void onResume() { super.onResume(); active = true; later(); }
    @Override protected void onPause() {
        super.onPause();
        active = false;
        handler.removeCallbacks(listen);
        rec.cancel();
    }
    @Override protected void onDestroy() {
        rec.destroy();
        tts.shutdown();
        super.onDestroy();
    }
}
