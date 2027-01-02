package uz.jarvis;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.widget.TextView;

public class JarvisView extends TextView {
    static final int N = 7000;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float[] back = new float[N * 2], front = new float[N * 2];
    float energy;

    public JarvisView(Context c) {
        super(c);
        setTextColor(0xFFFFF0E0);
        setShadowLayer(12, 0, 0, Color.BLACK);
    }

    @Override protected void onTextChanged(CharSequence s, int a, int b, int c) {
        super.onTextChanged(s, a, b, c);
        energy = 1;
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawColor(Color.BLACK);
        float t = SystemClock.uptimeMillis() / 1000f;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = getWidth() * 0.33f * (1 + 0.03f * (float) Math.sin(t * 1.5));
        int nb = 0, nf = 0;
        for (int i = 0; i < N; i++) {
            double y = 1 - 2 * (i + 0.5) / N;
            double q = Math.sqrt(1 - y * y);
            double a = i * 2.39996 + t * 0.25;
            double x = Math.cos(a) * q, z = Math.sin(a) * q;
            double k = r * (1 + (0.05 + 0.12 * energy)
                    * Math.sin(5 * x + 2 * t) * Math.sin(5 * y + 1.6 * t));
            float px = cx + (float) (x * k), py = cy + (float) (y * k);
            if (z < 0) { back[nb++] = px; back[nb++] = py; }
            else { front[nf++] = px; front[nf++] = py; }
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(3);
        p.setColor(0x77C8501E);
        canvas.drawPoints(back, 0, nb, p);
        p.setStrokeWidth(5);
        p.setColor(0xEEFF8A2A);
        canvas.drawPoints(front, 0, nf, p);

        p.setColor(0xBBFF7A1A);
        p.setStrokeWidth(4);
        for (int i = 0; i < 3; i++) {
            float rr = r * (1.18f + i * 0.08f);
            float start = (t * (i == 1 ? -35 : 20) + i * 120) % 360;
            RectF box = new RectF(cx - rr, cy - rr, cx + rr, cy + rr);
            canvas.drawArc(box, start, 100, false, p);
            canvas.drawArc(box, start + 180, 60, false, p);
        }
        for (int i = 0; i < 72; i++) {
            double a = i * Math.PI / 36;
            float len = r * (0.04f + 0.1f * energy * (float) Math.abs(Math.sin(i * 1.7 + t * 8)));
            float in = r * 1.42f;
            canvas.drawLine(cx + in * (float) Math.cos(a), cy + in * (float) Math.sin(a),
                    cx + (in + len) * (float) Math.cos(a), cy + (in + len) * (float) Math.sin(a), p);
        }
        energy *= 0.97f;
        super.onDraw(canvas);
        postInvalidateOnAnimation();
    }
}
