package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Album cover with round corners, or a quiet placeholder. */
class Cover extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final float round;
    private Bitmap art;
    Cover(Context c, float round) { super(c); this.round = round; }
    boolean set(Bitmap b) { if (b == art) return false; art = b; p.setShader(null); invalidate(); return true; }

    /** The cover's own colour, for the light behind the page. */
    static int tint(Bitmap b) {
        if (b == null) return Look.accent();
        try {
            Bitmap s = Bitmap.createScaledBitmap(b, 8, 8, true);
            float[] h = new float[3]; float best = -1; int out = Look.accent();
            for (int i = 0; i < 64; i++) { int c = s.getPixel(i % 8, i / 8); Color.colorToHSV(c, h); float v = h[1] * h[2]; if (v > best) { best = v; out = c; } }
            return best < .12f ? 0xFF8A8580 : out;
        } catch (RuntimeException e) { return Look.accent(); }
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(); box.set(0, 0, w, h);
        if (art != null && !art.isRecycled()) {
            if (p.getShader() == null) {
                Matrix m = new Matrix(); float s = Math.max(w / art.getWidth(), h / art.getHeight());
                m.setScale(s, s); m.postTranslate((w - art.getWidth() * s) / 2, (h - art.getHeight() * s) / 2);
                BitmapShader b = new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); b.setLocalMatrix(m); p.setShader(b);
            }
            p.setColorFilter(Look.calm()); c.drawRoundRect(box, round, round, p); p.setColorFilter(null);
            return;
        }
        p.setShader(new LinearGradient(0, 0, w, h, Look.accent(), 0xFF5A1E06, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, round, round, p); p.setShader(null);
        Drawable d = getContext().getDrawable(R.drawable.i_music_note).mutate(); int s = Math.round(w * .42f), l = Math.round((w - s) / 2);
        d.setTint(0xE6FFE9DA); d.setBounds(l, l, l + s, l + s); d.draw(c);
    }
}
