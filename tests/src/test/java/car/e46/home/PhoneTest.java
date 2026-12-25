package car.e46.home;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.lang.reflect.Method;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;

@RunWith(RobolectricTestRunner.class)
public class PhoneTest extends Base {
    /** Stands in for Android's hands-free client, with the same method names. */
    public static class Line { public int state; public String number; public int getState() { return state; } public String getNumber() { return number; } }
    public static class Client {
        List<Object> devices = new ArrayList<Object>(), calls = new ArrayList<Object>(); String log = "";
        public List<Object> getConnectedDevices() { return devices; }
        public List<Object> getCurrentCalls(BluetoothDevice d) { return calls; }
        public Object dial(BluetoothDevice d, String n) { log += "dial " + n + ";"; Line l = new Line(); l.state = 2; l.number = n; calls.add(l); return l; }
        public boolean acceptCall(BluetoothDevice d, int f) { log += "answer;"; ((Line) calls.get(0)).state = 0; return true; }
        public boolean rejectCall(BluetoothDevice d) { log += "reject;"; calls.clear(); return true; }
        public boolean terminateCall(BluetoothDevice d, Object c) { log += "end;"; calls.remove(c); return true; }
        public boolean sendDTMF(BluetoothDevice d, byte c) { log += "tone " + (char) c + ";"; return true; }
    }
    public static class Db extends ContentProvider {
        static boolean blank;
        public boolean onCreate() { return true; }
        public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
            MatrixCursor m = new MatrixCursor(p); long now = System.currentTimeMillis(), min = 60000;
            if (blank) return m;
            if (u.getAuthority().equals("call_log")) {
                m.addRow(new Object[]{null, "912000001", 3, now - 2 * min}); m.addRow(new Object[]{null, "+351912000001", 3, now - 5 * min});
                m.addRow(new Object[]{"Oficina", "210000002", 2, now - 26 * 60 * min}); m.addRow(new Object[]{null, "930000009", 1, now - 80 * 60 * min}); m.addRow(new Object[]{null, "", 1, now - 99 * 60 * min});
            } else {
                String[] n = {"Zé Manel", "Ana Silva", "Álvaro Costa", "Bruno", "Carla", "Diogo", "Mãe", "Oficina", "Pedro", "Rita", "Tiago", "112 Teste"};
                for (int i = 0; i < n.length; i++) m.addRow(new Object[]{n[i], n[i].equals("Ana Silva") ? "+351 912 000 001" : n[i].equals("Oficina") ? "210 000 002" : "96000000" + i});
                m.addRow(new Object[]{"Ana Silva", "912000001"});
            }
            return m;
        }
        public String getType(Uri u) { return null; }
        public Uri insert(Uri u, ContentValues v) { return null; }
        public int delete(Uri u, String s, String[] a) { return 0; }
        public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
    }
    Client bt;
    @Before public void phone() {
        Db.blank = false; bt = new Client(); bt.devices.add(ShadowBluetoothDevice.newInstance("00:11:22:33:44:55")); Phone.client = bt;
        Phone.recent = new ArrayList<Phone.Entry>(); Phone.contacts = new ArrayList<Phone.Entry>(); Phone.loaded = false;
        ShadowContentResolver.registerProviderInternal("com.android.contacts", Robolectric.setupContentProvider(Db.class));
        ShadowContentResolver.registerProviderInternal("call_log", Robolectric.setupContentProvider(Db.class));
    }
    void open() throws Exception { shadowOf(app).grantPermissions(Phone.PERMS); media(); gps(); start(1); tap("Phone"); settle(); }
    void settle() throws Exception { for (int i = 0; i < 40 && !Phone.loaded; i++) { Thread.sleep(25); idle(); } idle(); }
    ListView list(View v) { if (v instanceof ListView) return (ListView) v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { ListView r = list(((ViewGroup) v).getChildAt(i)); if (r != null) return r; } return null; }
    ListView list() { return list(m.getWindow().getDecorView()); }
    void tick() { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(700)); }

    @Test public void opensOnRecent() throws Exception {
        open(); tap("Home"); t("Ana Silva"); tap("Phone"); t("Ana Silva (2)"); t("Oficina"); t("930000009"); t("Private number"); assertEquals(4, list().getCount()); shot("p1recent");
        tap("Dial"); tap("Home"); tap("Phone"); t("Ana Silva (2)");
    }
    @Test public void contactsSortedAndJump() throws Exception {
        open(); tap("Contacts"); assertEquals(12, list().getCount());
        assertEquals("Álvaro Costa", Phone.contacts.get(0).name); assertEquals("Ana Silva", Phone.contacts.get(1).name); assertEquals("112 Teste", Phone.contacts.get(11).name);
        shot("p2contacts"); tap("PQRS"); shot("p2jump"); t("Pedro");
    }
    @Test public void callAndHangUp() throws Exception {
        open(); list().performItemClick(null, 0, 0); assertEquals("dial 912000001;", bt.log); tick(); t("Calling"); t("Ana Silva");
        ((Line) bt.calls.get(0)).state = 0; tick(); t("In call"); shot("p4call");
        tap("Dial"); tap("5"); assertTrue(bt.log.endsWith("tone 5;")); shot("p5callDial");
        tap("Hang up"); assertTrue(bt.log.endsWith("end;")); tick(); assertNull(find(m.getWindow().getDecorView(), "Hang up"));
    }
    @Test public void dialPad() throws Exception {
        open(); tap("Dial"); shot("p3dial"); for (String k : new String[]{"9","1","2","0 +","0 +","0 +","0 +","0 +","1"}) tap(k); t("912000001"); t("Ana Silva");
        tap("Delete"); t("91200000"); tap("1"); tap("Call"); assertEquals("dial 912000001;", bt.log);
        bt.calls.clear(); tick(); for (int i = 0; i < 9; i++) tap("Delete"); tap("Call"); t("210000002"); assertEquals("dial 912000001;", bt.log);
    }
    @Test public void incoming() throws Exception {
        open(); tap("Home"); Line l = new Line(); l.state = 4; l.number = "+351960000004"; bt.calls.add(l); tick(); shot("p0pill"); tap("Incoming call: Carla");
        shot("p6incoming"); tap("Answer"); tick(); t("In call"); tap("Hang up"); tick();
        l.state = 4; bt.calls.add(l); tick(); tap("Decline"); assertEquals("answer;end;reject;", bt.log);
    }
    @Test public void nothingThere() throws Exception {
        Db.blank = true; bt.devices.clear(); open(); t("No phone connected"); shot("p7none"); tap("Dial"); tap("1"); tap("Call"); assertEquals("", bt.log);
        assertNotNull(ShadowDialog.getLatestDialog());
    }
    @Test public void asksFirst() throws Exception { start(1); tap("Phone"); t("Allow calls and contacts"); tap("Allow"); }
    /** The names used by reflection must exist in Android 9 itself. */
    @Test public void realAndroidHasTheseMethods() throws Exception {
        Class<?> c = Class.forName("android.bluetooth.BluetoothHeadsetClient"), k = Class.forName("android.bluetooth.BluetoothHeadsetClientCall"), d = BluetoothDevice.class;
        assertNotNull(c.getMethod("getConnectedDevices")); c.getMethod("getCurrentCalls", d); c.getMethod("dial", d, String.class); c.getMethod("acceptCall", d, int.class);
        c.getMethod("rejectCall", d); c.getMethod("terminateCall", d, k); c.getMethod("sendDTMF", d, byte.class); k.getMethod("getState"); k.getMethod("getNumber");
        for (String n : new String[]{"dial", "getCurrentCalls", "acceptCall", "rejectCall", "terminateCall", "sendDTMF"}) { int x = 0; for (Method q : c.getMethods()) if (q.getName().equals(n)) x++; assertEquals(n, 1, x); }
        assertEquals(16, BluetoothProfile.class.getField("HEADSET_CLIENT").getInt(null));
    }
}
