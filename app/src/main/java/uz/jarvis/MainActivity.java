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
        view = new TextView(this);
        view.setTextSize(26);
        view.setGravity(Gravity.CENTER);
        view.setText("\"Jarvis\" deb chaqiring");
        setContentView(view);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        rec = SpeechRecognizer.createSpeechRecognizer(this);
        rec.setRecognitionListener(this);
        tts = new TextToSpeech(this, s -> {});
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            public void onStart(String id) {}
            public void onDone(String id) { done(); }
            public void onError(String id) { done(); }
        });
        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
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
        rec.startListening(i);
    }

    void say(String text) {
        view.setText(text);
        speaking = true;
        rec.cancel();
        if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "j") != TextToSpeech.SUCCESS) done();
    }

    void torch(boolean on) {
        try {
            CameraManager c = getSystemService(CameraManager.class);
            c.setTorchMode(c.getCameraIdList()[0], on);
            say(on ? "Fonar yondi" : "Fonar o'chdi");
        } catch (Exception e) { say("Fonar ishlamadi"); }
    }

    void open(Intent i) {
        try {
            if (i == null) throw new Exception();
            startActivity(i);
        } catch (Exception e) { say("Bu ilova ochilmadi"); }
    }

    void app(String pkg) { open(getPackageManager().getLaunchIntentForPackage(pkg)); }

    void run(String s) {
        long now = SystemClock.elapsedRealtime();
        boolean called = s.contains("arvis") || s.contains("арвис");
        if (!called && now > awakeUntil) { later(); return; }
        String c = s.replaceAll("\\S*(arvis|арвис)\\S*", "").trim();
        if (c.isEmpty()) { awakeUntil = now + 10000; say("Eshitaman"); return; }
        awakeUntil = 0;
        String digits = c.replaceAll("[^0-9+]", "");
        if (c.contains("salom")) say("Salom! Nima xizmat?");
        else if (c.contains("soat")) say("Soat " +
                new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        else if (c.contains("fonar")) torch(!c.contains("o'chir"));
        else if (c.contains("youtube")) app("com.google.android.youtube");
        else if (c.contains("telegram")) app("org.telegram.messenger");
        else if (c.contains("chrome")) app("com.android.chrome");
        else if (c.contains("kamera"))
            open(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        else if (digits.length() >= 3)
            open(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + digits)));
        else say("Bu buyruqni hali bilmayman");
        later();
    }

    public void onResults(Bundle b) {
        ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (r == null || r.isEmpty()) { later(); return; }
        run(r.get(0).toLowerCase().replaceAll("[‘’ʻʼ`]", "'"));
    }
    public void onError(int e) {
        if (e != 6 && e != 7) view.setText("Mikrofon xatosi: " + e);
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
