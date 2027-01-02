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
    static boolean visible;
    String pending;
    android.widget.EditText input;
    boolean quiet;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        pending = getIntent().getStringExtra("cmd");
        view = new JarvisView(this);
        view.setTextSize(26);
        view.setGravity(Gravity.CENTER);
        view.setText("Say \"Jarvis\"");
        input = new android.widget.EditText(this);
        input.setHint("Type a command");
        input.setSingleLine(true);
        input.setTextColor(0xFFFFF0E0);
        input.setHintTextColor(0xFFB98A66);
        input.setBackgroundColor(0xFF1A0E07);
        input.setPadding(40, 36, 40, 36);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        input.setOnFocusChangeListener((v, focus) -> { if (focus) rec.cancel(); else later(); });
        input.setOnEditorActionListener((v, action, event) -> { typed(); return true; });
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.addView(view);
        root.addView(input, new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.addView(button("\u27A4", 0xFFE8692A, v -> typed()), place(Gravity.BOTTOM | Gravity.END, 40, 62));
        root.addView(button("\u2699", 0xFF26211E, v -> Prefs.open(this)), place(Gravity.TOP | Gravity.END, 40, 60));
        setContentView(root);
        view.setFocusableInTouchMode(true);
        view.requestFocus();
        view.setOnClickListener(v -> {
            quiet = false;
            closeKeyboard();
            awakeUntil = SystemClock.elapsedRealtime() + 10000;
            view.setText("Listening...");
        });
        view.setOnLongClickListener(v -> { Brain.askKey(this); return true; });
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        rec = SpeechRecognizer.createSpeechRecognizer(this);
        rec.setRecognitionListener(this);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                if (pending != null) run(pending); else say("Jarvis is ready");
                pending = null;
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

    TextView button(String icon, int color, View.OnClickListener click) {
        TextView t = new TextView(this);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        t.setBackground(g);
        t.setText(icon);
        t.setTextSize(20);
        t.setTextColor(0xFFFFFFFF);
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(click);
        return t;
    }

    android.widget.FrameLayout.LayoutParams place(int gravity, int side, int edge) {
        int s = (int) (48 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(s, s, gravity);
        p.setMargins(side, edge, side, edge);
        return p;
    }

    void done() { speaking = false; later(); }
    void later() {
        handler.removeCallbacks(listen);
        handler.postDelayed(listen, 300);
    }

    void listen() {
        if (!active || speaking || input.hasFocus()
                || checkSelfPermission(Manifest.permission.RECORD_AUDIO) != 0) return;
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        rec.startListening(i);
    }

    void say(String text) {
        text = text.replace("boss", Prefs.get(this).getString("name", "boss"));
        view.setTextSize(text.startsWith("It is ") ? 60 : 26);
        view.setText(text);
        if (quiet) { later(); return; }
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
        if (Control.fromApp(this, c)) { later(); return; }
        if (Custom.handle(this, c)) { later(); return; }
        if (c.matches("(turn )?(on |off )?background( listening)?( on| off)?")) { background(!c.contains("off")); later(); return; }
        if (Actions.handle(this, c)) { later(); return; }
        if (Extra.handle(this, c)) { later(); return; }
        String digits = c.replaceAll("[^0-9+]", "");
        Intent found = c.startsWith("open ") ? Apps.find(this, c.substring(5)) : null;
        if (found != null) open(found, c.substring(5));
        else if (c.matches("(hello|hi)( there)?")) say("Hello, boss. How can I help?");
        else if (c.matches("(what('s| is)? )?(the )?(current )?time( is it)?( now)?|what time( is it)?( now)?")) say("It is " +
                new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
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

    @Override protected void onPostResume() {
        super.onPostResume();
        if (!(this instanceof RunActivity) && Prefs.get(this).getBoolean("bubble", true)
                && android.provider.Settings.canDrawOverlays(this)
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == 0)
            startForegroundService(new Intent(this, WakeService.class));
    }

    void background(boolean on) {
        Prefs.get(this).edit().putBoolean("bubble", on).apply();
        Intent service = new Intent(this, WakeService.class);
        if (!on) { stopService(service); say("Background listening off"); }
        else if (!android.provider.Settings.canDrawOverlays(this)) {
            say("Allow display over other apps, then ask again");
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } else {
            if (Build.VERSION.SDK_INT >= 33)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
            startForegroundService(service);
            say("Background listening on");
        }
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        String cmd = i.getStringExtra("cmd");
        if (cmd != null) { quiet = false; run(cmd); }
    }

    void closeKeyboard() {
        getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(input.getWindowToken(), 0);
        view.requestFocus();
    }

    void typed() {
        String text = input.getText().toString().trim().toLowerCase(Locale.US);
        if (text.isEmpty()) return;
        input.setText("");
        closeKeyboard();
        quiet = true;
        awakeUntil = SystemClock.elapsedRealtime() + 10000;
        view.setText(text);
        run(text);
    }

    public void onResults(Bundle b) {
        quiet = false;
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

    @Override protected void onResume() { super.onResume(); active = true; visible = true; later(); }
    @Override protected void onPause() {
        super.onPause();
        active = false;
        visible = false;
        handler.removeCallbacks(listen);
        rec.cancel();
    }
    @Override protected void onDestroy() {
        rec.destroy();
        tts.shutdown();
        super.onDestroy();
    }
}
