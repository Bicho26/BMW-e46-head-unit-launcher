package car.e46.home;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;

@RunWith(RobolectricTestRunner.class)
public class WakeTest extends Base {
    ActivityController<Main> a;
    void begin() { a = Robolectric.buildActivity(Main.class).setup(); m = a.get(); idle(); clear(); }
    void clear() { while (shadowOf(app).getNextStartedActivity() != null) {} }
    void send(String s, Boolean acc) { Intent i = new Intent(s); if (acc != null) i.putExtra("acc", acc); app.sendBroadcast(i); idle(); }
    int opened() { int n = 0; Intent i; while ((i = shadowOf(app).getNextStartedActivity()) != null) if (i.getComponent() != null && i.getComponent().getClassName().equals(Main.class.getName())) n++; return n; }
    Welcome over(View v) { if (v instanceof Welcome) return (Welcome) v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { Welcome r = over(((ViewGroup) v).getChildAt(i)); if (r != null) return r; } return null; }
    Welcome over() { return over(m.getWindow().getDecorView()); }

    @Test public void ignitionOpensIt() {
        begin(); a.pause(); send(Wake.ACC, false); send(Wake.ACC, true); assertEquals(1, opened()); assertTrue(Wake.welcome);
        send(Intent.ACTION_SCREEN_ON, null); assertEquals(0, opened());
        wait(3100); assertEquals("asks once more while another app is in front", 1, opened()); wait(20000); assertEquals(0, opened());
        a.resume(); assertNotNull(over()); assertTrue(over().playing()); assertFalse(Wake.welcome);
    }
    @Test public void screenBackAfterSleep() {
        begin(); send(Intent.ACTION_SCREEN_OFF, null); assertNotNull(over()); assertFalse(over().playing());
        wait(5000); send(Intent.ACTION_SCREEN_ON, null); assertNull("a short screen-off just comes back", over()); assertEquals(0, opened());
        send(Intent.ACTION_SCREEN_OFF, null); wait(120000); send(Intent.ACTION_SCREEN_ON, null); assertEquals(1, opened());
    }
    @Test public void boot() { new Wake().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED)); assertEquals(1, opened()); }
    @Test public void offMeansOff() {
        begin(); tap("Settings"); tap("Off"); a.pause(); send(Wake.ACC, false); send(Wake.ACC, true); wait(4000); assertEquals(0, opened());
        new Wake().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED)); assertEquals(0, opened());
    }
    @Test public void freshStartGreetsAndEnds() {
        Main.prefs(app).edit().remove("alive").commit(); m = Robolectric.buildActivity(Main.class).setup().get(); assertNotNull(over()); assertTrue(over().playing());
        Welcome w = over(); wait(Welcome.TIME + 50); w.draw(new Canvas(Bitmap.createBitmap(w.getWidth(), w.getHeight(), Bitmap.Config.ARGB_8888))); idle(); assertNull(over()); t("Maps");
    }
    @Test public void touchSkips() { begin(); m.greet(); over().dispatchTouchEvent(MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 5, 5, 0)); assertNull(over()); }
    @Test public void notAfterAShortRestart() { begin(); assertNull(over()); }

    Uri file(Bitmap b, String n) throws Exception { File f = new File(app.getCacheDir(), n); FileOutputStream o = new FileOutputStream(f); b.compress(Bitmap.CompressFormat.PNG, 100, o); o.close(); return Uri.fromFile(f); }
    void frame(String n, float t) throws Exception { m.greet(); View v = m.getWindow().getDecorView(); v.measure(View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY)); v.layout(0, 0, 1280, 720);
        Bitmap b = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888); over().paint(new Canvas(b), t); new File("shots").mkdirs(); FileOutputStream o = new FileOutputStream("shots/" + n + ".png"); b.compress(Bitmap.CompressFormat.PNG, 100, o); o.close(); }
    @Test public void pictures() throws Exception {
        begin(); frame("w1default", .6f); frame("w0early", .15f);
        Bitmap big = Bitmap.createBitmap(3000, 3000, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(big); c.drawColor(-1); Paint p = new Paint(1); p.setColor(0xFF2B2B30); c.drawCircle(1500, 1500, 1490, p); p.setColor(0xFFE8E8EC); c.drawCircle(1500, 1500, 900, p);
        assertTrue(Welcome.save(app, file(big, "square.png"))); assertEquals(1280, BitmapFactory.decodeFile(Welcome.file(app).getPath()).getWidth()); frame("w2square", .6f);
        Bitmap wide = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888); c = new Canvas(wide); p.setShader(new LinearGradient(0, 0, 0, 900, 0xFF1B2A6B, 0xFFE0567A, Shader.TileMode.CLAMP)); c.drawPaint(p);
        assertTrue(Welcome.save(app, file(wide, "wide.png"))); frame("w3photo", .6f);
        File bad = new File(app.getCacheDir(), "bad.txt"); FileOutputStream o = new FileOutputStream(bad); o.write(65); o.close(); assertFalse(Welcome.save(app, Uri.fromFile(bad))); assertTrue(Welcome.file(app).exists());
        m.curtain(false); m.show("set"); idle(); t("Choose"); t("Play"); shot("w4settings"); tap("Remove"); assertFalse(Welcome.file(app).exists());
    }
}
