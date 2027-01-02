package uz.jarvis;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.TextView;

public class Card {
    static TextView view;
    static final Handler handler = new Handler(Looper.getMainLooper());

    static void show(Context c, String text) {
        handler.post(() -> {
            Context app = c.getApplicationContext();
            if (!android.provider.Settings.canDrawOverlays(app)) return;
            WindowManager wm = (WindowManager) app.getSystemService(Context.WINDOW_SERVICE);
            handler.removeCallbacksAndMessages(null);
            if (view == null) {
                view = new TextView(app);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(0xF2201B18);
                bg.setCornerRadius(48);
                bg.setStroke(2, 0x66FF8A3D);
                view.setBackground(bg);
                view.setTextColor(0xFFF5EFE8);
                view.setTextSize(17);
                view.setPadding(56, 40, 56, 40);
                WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                        app.getResources().getDisplayMetrics().widthPixels - 80, -2,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                        PixelFormat.TRANSLUCENT);
                p.gravity = Gravity.TOP;
                p.y = 80;
                p.alpha = 0.95f;
                wm.addView(view, p);
            }
            view.setText(text);
            handler.postDelayed(() -> { wm.removeView(view); view = null; }, 6000);
        });
    }
}
