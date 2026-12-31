package com.rog.lootalerts;
import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
/** A small graph: a line for amounts, bars for changes. Tap it to read one value. */
final class Chart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private double[] values = {};
    private String[] labels = {};
    private boolean bars;
    private int color, picked = -1;
    private final float d;

    Chart(Context c) { super(c); d = c.getResources().getDisplayMetrics().density; }

    /** NaN values are gaps. */
    void show(double[] values, String[] labels, boolean bars, int color) {
        if (values.length != this.values.length || bars != this.bars) picked = -1;
        this.values = values; this.labels = labels; this.bars = bars; this.color = color;
        invalidate();
    }

    static String number(double v) {
        double a = Math.abs(v);
        return a >= 1e6 ? String.format(java.util.Locale.ENGLISH, "%.2fM", v / 1e6) : a >= 1e4 ? String.format(java.util.Locale.ENGLISH, "%.1fK", v / 1e3) : a >= 100 || v == Math.rint(v) ? String.format(java.util.Locale.ENGLISH, "%,.0f", v) : String.format(java.util.Locale.ENGLISH, "%.1f", v);
    }

    private float left() { return 4 * d; }
    private float slot() { return (getWidth() - 8 * d) / Math.max(1, values.length); }

    @Override protected void onDraw(Canvas c) {
        int n = values.length;
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double v : values) if (!Double.isNaN(v)) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        if (n == 0 || hi < lo) return;
        double top = hi, low = lo;
        if (bars) { lo = Math.min(0, lo); hi = Math.max(0, hi); }
        if (hi - lo < 1e-9) { hi += 1; if (!bars) lo -= 1; }
        float t = 24 * d, b = getHeight() - 22 * d, x0 = left(), s = slot();
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(d); paint.setColor(0xFF1E2836);
        for (int i = 0; i <= 3; i++) { float y = t + (b - t) * i / 3; c.drawLine(x0, y, getWidth() - 4 * d, y, paint); }
        paint.setTypeface(Typeface.create("sans-serif-condensed", Typeface.NORMAL));
        paint.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        if (bars) {
            float zero = (float) (b - (b - t) * (0 - lo) / (hi - lo));
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < n; i++) if (!Double.isNaN(values[i])) {
                float y = (float) (b - (b - t) * (values[i] - lo) / (hi - lo)), gap = Math.min(3 * d, s * 0.2f);
                if (Math.abs(y - zero) < d) y = zero - d;
                paint.setColor(i == picked ? 0xFFFFFFFF : values[i] < 0 ? 0xFFF2766B : color);
                c.drawRect(x0 + i * s + gap, Math.min(y, zero), x0 + (i + 1) * s - gap, Math.max(y, zero), paint);
            }
        } else {
            Path p = new Path(); boolean on = false;
            float px = 0, py = 0;
            for (int i = 0; i < n; i++) {
                if (Double.isNaN(values[i])) { on = false; continue; }
                float x = x0 + (i + 0.5f) * s, y = (float) (b - (b - t) * (values[i] - lo) / (hi - lo));
                if (on) p.lineTo(x, y); else p.moveTo(x, y);
                on = true;
                if (i == picked || picked < 0) { px = x; py = y; }
            }
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2 * d); paint.setColor(color); c.drawPath(p, paint);
            paint.setStyle(Paint.Style.FILL); c.drawCircle(px, py, 4 * d, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        boolean chosen = picked >= 0 && picked < n && !Double.isNaN(values[picked]);
        paint.setColor(chosen ? 0xFFFFFFFF : 0xFF93A0B4);
        c.drawText(chosen ? labels[picked] + ": " + number(values[picked]) : Lang.tr((bars ? "Highest " : "High ") + number(top) + (bars ? "" : ", low " + number(low))), x0, 14 * d, paint);
        paint.setColor(0xFF93A0B4);
        c.drawText(labels[0], x0, getHeight() - 5 * d, paint);
        String end = labels[n - 1];
        c.drawText(end, getWidth() - 4 * d - paint.measureText(end), getHeight() - 5 * d, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() != MotionEvent.ACTION_DOWN || values.length == 0) return super.onTouchEvent(e);
        int i = Math.max(0, Math.min(values.length - 1, (int) ((e.getX() - left()) / slot())));
        picked = i == picked ? -1 : i;
        invalidate();
        return true;
    }
}
