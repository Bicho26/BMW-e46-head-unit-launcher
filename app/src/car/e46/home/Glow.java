package car.e46.home;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A soft light in one corner of the screen. */
class Glow extends Drawable {
    private final Paint p = new Paint(Paint.DITHER_FLAG);
    private int col = Look.accent();
    void tint(int c) { col = c; p.setShader(null); invalidateSelf(); }
    @Override protected void onBoundsChange(Rect r) { p.setShader(null); }
    @Override public void draw(Canvas c) {
        Rect r = getBounds(); c.drawColor(Look.ground());
        if (p.getShader() == null) p.setShader(new RadialGradient(r.width() * .86f, -r.height() * .12f, r.width() * .72f,
            new int[]{col & 0xFFFFFF | (Look.night ? 0x40000000 : 0x55000000), col & 0xFFFFFF | 0x16000000, col & 0xFFFFFF}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(r, p);
    }
    @Override public void setAlpha(int a) {}
    @Override public void setColorFilter(ColorFilter f) {}
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
