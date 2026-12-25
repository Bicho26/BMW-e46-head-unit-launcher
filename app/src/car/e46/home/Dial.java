package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** The speed arc: a glowing sweep around one large number. */
class Dial extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float max, step;
    private final String unit;
    private final boolean marks;
    private float want, shown;
    private boolean valid;
    private Shader sweep;

    Dial(Context c, float max, float step, String unit, boolean marks) {
        super(c); this.max = max; this.step = step; this.unit = unit; this.marks = marks;
    }
    void set(float v, boolean ok) {
        float w = ok ? Math.min(max, Math.max(0, v)) : 0;
        if (w == want && ok == valid) return;
        want = w; valid = ok; invalidate();
    }
    @Override protected void onSizeChanged(int w, int h, int a, int b) { sweep = null; }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = Math.min(w / 2, h / 1.78f) * .95f, x = w / 2, y = r + (h - r * 1.75f) / 2, t = r * .1f;
        if (sweep == null) {
            sweep = new SweepGradient(x, y, new int[]{0xFFB83C08, Look.accent(), 0xFFFFB070, 0xFFB83C08}, new float[]{0, .5f, .78f, 1});
            Matrix m = new Matrix(); m.setRotate(130, x, y); sweep.setLocalMatrix(m);
        }
        box.set(x - r + t, y - r + t, x + r - t, y + r - t);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(t); p.setColor(Look.raised());
        c.drawArc(box, 135, 270, false, p);
        if (shown > max / 400) {
            p.setShader(sweep); p.setAlpha(50); p.setStrokeWidth(t * 1.9f); c.drawArc(box, 135, 270 * shown / max, false, p);
            p.setAlpha(255); p.setStrokeWidth(t); c.drawArc(box, 135, 270 * shown / max, false, p); p.setShader(null);
        }
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setFontFeatureSettings("tnum");
        if (marks) {
            p.setTypeface(Main.font); p.setTextSize(r * .085f);
            for (float v = 0; v <= max + .1f; v += step) {
                double a = Math.toRadians(135 + 270 * v / max);
                p.setColor(v <= shown + .5f && valid ? Look.text() : Look.dim());
                c.drawText(String.valueOf(Math.round(v)), x + (float) Math.cos(a) * r * .72f, y + (float) Math.sin(a) * r * .72f + r * .03f, p);
            }
        }
        p.setTypeface(Main.bold); p.setColor(valid ? Look.text() : Look.dim()); p.setTextSize(r * (marks ? .56f : .66f));
        c.drawText(valid ? String.valueOf(Math.round(want)) : "–", x, y + r * .17f, p);
        p.setTypeface(Main.font); p.setColor(Look.dim()); p.setTextSize(r * .13f); c.drawText(unit, x, y + r * .4f, p);
        if (Math.abs(want - shown) > max / 1000) { shown += (want - shown) * .14f; postInvalidateOnAnimation(); }
    }
}
