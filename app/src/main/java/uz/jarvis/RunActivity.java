package uz.jarvis;

import android.os.Bundle;

// Buyruqni ekranda ko'rinmasdan bajaradi va yopiladi
public class RunActivity extends MainActivity {
    final Runnable bye = this::finish;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setAlpha(0);
        handler.postDelayed(bye, 30000);
    }

    @Override void listen() {}

    @Override void say(String text) {
        Card.show(this, text);
        super.say(text);
    }

    @Override void done() {
        speaking = false;
        handler.removeCallbacks(bye);
        handler.postDelayed(bye, 3500);
    }
}
