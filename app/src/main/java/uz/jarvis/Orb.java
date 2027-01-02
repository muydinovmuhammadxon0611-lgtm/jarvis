package uz.jarvis;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;

public class Orb extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final GradientDrawable state;

    public Orb(Context c, GradientDrawable state) {
        super(c);
        this.state = state;
    }

    @Override protected void onDraw(Canvas canvas) {
        boolean hearing = state.getColor() != null && state.getColor().getDefaultColor() == 0xEEE02020;
        float t = SystemClock.uptimeMillis() / 1000f;
        float c = getWidth() / 2f, r = c * 0.74f;
        float pulse = (float) Math.sin(t * (hearing ? 8 : 2));

        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(c, c, c, new int[]{0xAAFF7A30, 0x00FF7A30},
                new float[]{0.65f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(c, c, c * (0.94f + 0.06f * pulse), p);

        p.setShader(new LinearGradient(c - r, c - r, c + r, c + r,
                hearing ? 0xFFFF6A88 : Prefs.SHADES[Prefs.get(getContext()).getInt("color", 0)][0],
                hearing ? 0xFFB3261E : Prefs.SHADES[Prefs.get(getContext()).getInt("color", 0)][1],
                Shader.TileMode.CLAMP));
        canvas.drawCircle(c, c, r, p);

        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.13f);
        float[] heights = {0.22f, 0.45f, 0.65f, 0.45f, 0.22f};
        for (int i = 0; i < 5; i++) {
            float x = c + (i - 2) * r * 0.27f;
            float k = hearing ? 0.6f + 0.4f * (float) Math.sin(t * 10 + i) : 1;
            float half = r * heights[i] * k / 2;
            canvas.drawLine(x, c - half, x, c + half, p);
        }
        postInvalidateDelayed(33);
    }
}
