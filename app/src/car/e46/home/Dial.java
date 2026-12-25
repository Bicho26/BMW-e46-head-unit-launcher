package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** One round gauge, drawn like the cluster. */
class Dial extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float max, step, minor;
    private final String unit;
    private float want, shown;
    private boolean valid;

    Dial(Context c, float max, float step, float minor, String unit) {
        super(c); this.max = max; this.step = step; this.minor = minor; this.unit = unit;
    }
    void set(float v, boolean ok) { want = Math.min(max, Math.max(0, v)); valid = ok; if (!ok) want = 0; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = Math.min(w, h) * .48f, x = w / 2, y = h / 2 + r * .06f;
        p.setTypeface(Main.bold); p.setTextAlign(Paint.Align.CENTER);
        int n = Math.round(max / minor);
        for (int i = 0; i <= n; i++) {
            float v = i * minor;
            boolean big = Math.abs(v / step - Math.round(v / step)) < .01f;
            double a = Math.toRadians(135 + 270 * v / max);
            float cs = (float) Math.cos(a), sn = (float) Math.sin(a), in = r * (big ? .9f : .945f);
            p.setColor(Look.text()); p.setStrokeWidth(r * (big ? .02f : .012f));
            c.drawLine(x + cs * r, y + sn * r, x + cs * in, y + sn * in, p);
            if (big) { p.setTextSize(r * .125f); c.drawText(String.valueOf(Math.round(v)), x + cs * r * .77f, y + sn * r * .77f + r * .045f, p); }
        }
        p.setColor(Look.dim()); p.setTextSize(r * .11f); c.drawText(unit, x, y + r * .46f, p);
        p.setColor(Look.text()); p.setTextSize(r * .26f); c.drawText(valid ? String.valueOf(Math.round(want)) : "– –", x, y + r * .8f, p);
        double a = Math.toRadians(135 + 270 * shown / max);
        p.setColor(Look.red()); p.setStrokeWidth(r * .03f);
        c.drawLine(x - (float) Math.cos(a) * r * .1f, y - (float) Math.sin(a) * r * .1f, x + (float) Math.cos(a) * r * .91f, y + (float) Math.sin(a) * r * .91f, p);
        p.setColor(Look.panel()); c.drawCircle(x, y, r * .1f, p);
        if (Math.abs(want - shown) > max / 1000) { shown += (want - shown) * .12f; postInvalidateOnAnimation(); }
    }
}
