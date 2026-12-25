package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.view.*;

/** A slim song bar that can be dragged. */
class Seek extends View {
    interface To { void to(float part); }
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final To to;
    private float at; private boolean hold;
    Seek(Context c, To to) { super(c); this.to = to; }
    void set(float v) { if (!hold && Math.abs(v - at) > .0005f) { at = v; invalidate(); } }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (to == null) return false;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_CANCEL) { hold = false; return true; }
        float k = getHeight() / 2f; at = Math.max(0, Math.min(1, (e.getX() - k) / (getWidth() - 2 * k))); hold = a != MotionEvent.ACTION_UP;
        getParent().requestDisallowInterceptTouchEvent(true);
        if (!hold) to.to(at);
        invalidate(); return true;
    }
    @Override protected void onDraw(Canvas c) {
        float h = getHeight(), k = h / 2, w = getWidth() - 2 * k, y = h / 2, t = h * (to == null ? .5f : .11f);
        p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(t * 2);
        p.setColor(Look.raised()); c.drawLine(k, y, k + w, y, p);
        if (at > 0) { p.setColor(Look.accent()); c.drawLine(k, y, k + w * at, y, p); }
        if (to != null) { p.setColor(Look.text()); c.drawCircle(k + w * at, y, h * (hold ? .36f : .26f), p); }
    }
}
