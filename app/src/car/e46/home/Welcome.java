package car.e46.home;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.os.SystemClock;
import android.view.*;
import java.io.*;

/** The start-up picture: it fades in from black with an orange light, then makes way for the home screen. */
class Welcome extends View {
    static final int TIME = 2600;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final Bitmap art;
    private final Runnable done;
    private final boolean photo, disc;
    private long from;

    Welcome(Context c, Runnable done) {
        super(c); this.done = done;
        art = file(c).exists() ? BitmapFactory.decodeFile(file(c).getPath()) : null;
        float r = art == null ? 1 : (float) art.getWidth() / art.getHeight();
        boolean solid = art != null && solid(art);
        photo = solid && r > 1.35f;          // a wide photo fills the screen
        disc = solid && r > .9f && r < 1.1f; // a square logo loses its plain corners
    }
    static File file(Context c) { return new File(c.getFilesDir(), "welcome.png"); }
    private static boolean solid(Bitmap b) {
        int w = b.getWidth() - 1, h = b.getHeight() - 1;
        for (int c : new int[]{b.getPixel(0, 0), b.getPixel(w, 0), b.getPixel(0, h), b.getPixel(w, h)}) if (Color.alpha(c) < 250) return false;
        return true;
    }

    /** Keeps a copy no larger than the screen. False when it is not a picture. */
    static boolean save(Context c, Uri u) {
        InputStream i = null; OutputStream o = null; File t = new File(c.getFilesDir(), "welcome.tmp");
        try {
            BitmapFactory.Options q = new BitmapFactory.Options(); q.inJustDecodeBounds = true;
            i = c.getContentResolver().openInputStream(u); BitmapFactory.decodeStream(i, null, q); i.close();
            if (q.outWidth <= 0) return false;
            int n = 1; while (Math.max(q.outWidth, q.outHeight) / (n * 2) >= 1280) n *= 2;
            q = new BitmapFactory.Options(); q.inSampleSize = n;
            i = c.getContentResolver().openInputStream(u); Bitmap b = BitmapFactory.decodeStream(i, null, q);
            if (b == null) return false;
            float s = 1280f / Math.max(b.getWidth(), b.getHeight());
            if (s < 1) b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * s)), Math.max(1, Math.round(b.getHeight() * s)), true);
            o = new FileOutputStream(t); if (!b.compress(Bitmap.CompressFormat.PNG, 100, o)) return false;
            o.close(); return t.renameTo(file(c));
        } catch (Exception e) { return false; }
        finally { try { if (i != null) i.close(); if (o != null) o.close(); } catch (IOException e) { } t.delete(); }
    }

    void play() { from = SystemClock.uptimeMillis(); invalidate(); }
    boolean playing() { return from > 0; }
    @Override public boolean onTouchEvent(MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) done.run(); return true; }

    private static float ease(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    @Override protected void onDraw(Canvas c) { paint(c, from == 0 ? 0 : (float) (SystemClock.uptimeMillis() - from) / TIME); }

    void paint(Canvas c, float t) {
        float w = getWidth(), h = getHeight(), in = ease(t / .35f), out = ease((t - .82f) / .18f);
        c.drawColor(Color.argb(Math.round(255 * (1 - out)), 0, 0, 0));
        if (from == 0 && t == 0) return;
        int a = Math.round(255 * in * (1 - out));
        float grow = (photo ? 1 : .93f) + .07f * ease(t / .6f) + .05f * out;
        c.save(); c.scale(grow, grow, w / 2, h / 2);
        if (!photo) {
            float r = h * (.35f + .35f * in);
            p.setShader(new RadialGradient(w / 2, h / 2, r, new int[]{0x66FF6A1F, 0x1CFF6A1F, 0x00FF6A1F}, new float[]{0, .55f, 1}, Shader.TileMode.CLAMP));
            p.setAlpha(a); c.drawCircle(w / 2, h / 2, r, p); p.setShader(null);
        }
        p.setAlpha(a);
        if (art != null) {
            float s = photo ? Math.max(w / art.getWidth(), h / art.getHeight()) : Math.min(w * .62f / art.getWidth(), h * .52f / art.getHeight()), x = art.getWidth() * s / 2, y = art.getHeight() * s / 2;
            box.set(w / 2 - x, h / 2 - y, w / 2 + x, h / 2 + y);
            if (disc) { clip.reset(); clip.addCircle(w / 2, h / 2, Math.min(x, y) * .99f, Path.Direction.CW); c.clipPath(clip); }
            c.drawBitmap(art, null, box, p);
        } else {
            p.setTypeface(Main.bold); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(h * .26f); p.setColor(0xFFFFF1E6); p.setAlpha(a);
            c.drawText("E46", w / 2, h * .56f, p);
        }
        c.restore();
        if (!photo) {
            float k = w * .2f * ease((t - .15f) / .5f), y = h * .84f;
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(h * .006f); p.setColor(0xFFFF6A1F); p.setAlpha(a); c.drawLine(w / 2 - k, y, w / 2 + k, y, p);
        }
        p.setAlpha(255);
        if (from == 0) return;
        if (t >= 1) post(done); else postInvalidateOnAnimation();
    }
}
