package com.rog.lootalerts;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** A panel with two cut corners, an outline and, if wanted, a bright bottom edge. */
final class Cut extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int fill, line, edge;
    private final float cut, width;
    Cut(int fill, int line, int edge, float cut, float width) { this.fill = fill; this.line = line; this.edge = edge; this.cut = cut; this.width = width; }
    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float h = width / 2, l = b.left + h, t = b.top + h, r = b.right - h, m = b.bottom - h, k = Math.min(cut, (m - t) / 2);
        Path p = new Path();
        p.moveTo(l + k, t); p.lineTo(r, t); p.lineTo(r, m - k); p.lineTo(r - k, m); p.lineTo(l, m); p.lineTo(l, t + k); p.close();
        paint.setStyle(Paint.Style.FILL); paint.setColor(fill); c.drawPath(p, paint);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(width); paint.setColor(line); c.drawPath(p, paint);
        if (edge != 0) { paint.setStrokeWidth(width * 2); paint.setColor(edge); c.drawLine(l, m, r - k, m, paint); }
    }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
