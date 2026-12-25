package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Album cover, or a drawn one while nothing plays. */
class Cover extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path a = new Path();
    private Bitmap art;
    Cover(Context c) { super(c); }
    void set(Bitmap b) { if (b != art) { art = b; invalidate(); } }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (art != null && !art.isRecycled()) {
            int s = Math.min(art.getWidth(), art.getHeight()), l = (art.getWidth() - s) / 2, t = (art.getHeight() - s) / 2;
            p.setColorFilter(Look.amber());
            c.drawBitmap(art, new Rect(l, t, l + s, t + s), new RectF(0, 0, w, h), p);
            p.setColorFilter(null);
            return;
        }
        c.drawColor(Look.line());
        p.setColor(Look.text()); c.drawCircle(w * .68f, h * .32f, w * .19f, p);
        hill(c, w, h, .68f, .5f, .58f, Look.red()); hill(c, w, h, .83f, .67f, .82f, Look.panel());
    }
    private void hill(Canvas c, float w, float h, float l, float m, float r, int col) {
        a.reset(); a.moveTo(0, h * l); a.quadTo(w * .4f, h * m, w, h * r); a.lineTo(w, h); a.lineTo(0, h); a.close();
        p.setColor(col); c.drawPath(a, p);
    }
}
