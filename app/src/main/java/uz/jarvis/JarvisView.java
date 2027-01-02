package uz.jarvis;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

public class JarvisView extends TextView {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    float energy;

    public JarvisView(Context c) {
        super(c);
        setTextColor(0xFFF5EFE8);
        setLineSpacing(8, 1.1f);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        View input = ((ViewGroup) getParent()).getChildAt(1);
        if (input == null) return;
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xFF26211E);
        pill.setCornerRadius(100);
        pill.setStroke(2, 0xFF453B34);
        input.setBackground(pill);
        input.setPadding(56, 40, 56, 40);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) input.getLayoutParams();
        lp.setMargins(40, 0, (int) (48 * getResources().getDisplayMetrics().density) + 70, 60);
        input.setLayoutParams(lp);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        setPadding(80, (int) (h * 0.52f), 80, (int) (h * 0.14f));
    }

    @Override protected void onTextChanged(CharSequence s, int a, int b, int c) {
        super.onTextChanged(s, a, b, c);
        energy = 1;
    }

    @Override protected void onDraw(Canvas canvas) {
        float t = SystemClock.uptimeMillis() / 1000f;
        float w = getWidth(), h = getHeight();
        float cx = w / 2, cy = h * 0.32f;
        float r = Math.min(w * 0.24f, h * 0.17f) * (1 + 0.03f * (float) Math.sin(t * 1.6));

        canvas.drawColor(0xFF171412);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, r * 2.4f, 0x55FF7A30, 0, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r * 2.4f, p);

        int[] colors = {0x66FF5A36, 0x88FF8A3D, 0xEEFFB067};
        for (int layer = 0; layer < 3; layer++) {
            path.reset();
            for (int i = 0; i <= 90; i++) {
                double a = i * Math.PI / 45;
                double wave = Math.sin(3 * a + t * (1.3 + layer * 0.4) + layer * 2)
                        + 0.5 * Math.sin(5 * a - t * 1.7);
                float k = (float) (r * (1 - layer * 0.12) * (1 + (0.04 + 0.09 * energy) * wave));
                float x = cx + k * (float) Math.cos(a), y = cy + k * (float) Math.sin(a);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.close();
            p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                    colors[layer], 0xCCD9482B, Shader.TileMode.CLAMP));
            canvas.drawPath(path, p);
        }

        p.setShader(null);
        p.setColor(0xFFF5EFE8);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        p.setTextSize(w * 0.055f);
        canvas.drawText("Jarvis", cx, h * 0.07f, p);

        energy *= 0.96f;
        super.onDraw(canvas);
        postInvalidateOnAnimation();
    }
}
