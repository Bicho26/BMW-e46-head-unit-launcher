package car.e46.home;
import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import java.lang.reflect.Method;
import java.text.*;
import java.util.*;

/**
 * Calls and phone book over Bluetooth. Android's own Bluetooth app copies the phone's contacts and call history into
 * the unit's database, so they are read from there. Calls go through the hands-free client profile, which Android 9
 * has but does not publish, so its methods are called by name (this needs targetSdkVersion 27 or lower).
 */
class Phone {
    static final String[] PERMS = {Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG};
    static final int HANDS_FREE_CLIENT = 16;
    static final int ACTIVE = 0, HELD = 1, DIALING = 2, ALERTING = 3, INCOMING = 4, WAITING = 5, ENDED = 7;

    static class Entry { String name = "", number = "", when = ""; int type, times = 1; }
    static class Call { int state; String number = ""; Object raw; }

    static Object client;
    static List<Entry> recent = new ArrayList<Entry>(), contacts = new ArrayList<Entry>();
    static boolean loaded;
    static Runnable changed;
    private static boolean started, watching, busy, again;
    private static final Handler main = new Handler(Looper.getMainLooper());

    static boolean allowed(Context c) {
        for (String p : PERMS) if (c.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    static void start(Context context) {
        final Context c = context.getApplicationContext();
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (!started && a != null) try {
            started = a.getProfileProxy(c, new BluetoothProfile.ServiceListener() {
                public void onServiceConnected(int p, BluetoothProfile x) { client = x; tell(); }
                public void onServiceDisconnected(int p) { client = null; started = false; tell(); }
            }, HANDS_FREE_CLIENT);
        } catch (RuntimeException e) { /* no hands-free client on this unit */ }
        if (!watching && allowed(c)) {
            watching = true;
            ContentObserver o = new ContentObserver(main) { public void onChange(boolean self) {
                // A sync writes hundreds of rows; read once it has gone quiet.
                main.removeCallbacksAndMessages(o_token); main.postAtTime(new Runnable() { public void run() { load(c); } }, o_token, SystemClock.uptimeMillis() + 1000); } };
            c.getContentResolver().registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, o);
            c.getContentResolver().registerContentObserver(CallLog.Calls.CONTENT_URI, true, o);
        }
        load(c);
    }
    private static final Object o_token = new Object();
    private static void tell() { if (changed != null) changed.run(); }

    /** Reads both lists away from the screen's thread. */
    static void load(final Context context) {
        final Context c = context.getApplicationContext();
        if (!allowed(c)) return;
        if (busy) { again = true; return; }
        busy = true;
        new Thread("phonebook") { public void run() {
            final List<Entry> p = readContacts(c), r = readRecent(c, p);
            main.post(new Runnable() { public void run() {
                contacts = p; recent = r; loaded = true; busy = false; tell();
                if (again) { again = false; load(c); } } });
        } }.start();
    }

    static List<Entry> readContacts(Context c) {
        List<Entry> out = new ArrayList<Entry>();
        Set<String> seen = new HashSet<String>();
        Cursor q = null;
        try {
            q = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
            while (q != null && q.moveToNext()) {
                Entry e = new Entry(); e.number = text(q, 1); e.name = text(q, 0).trim();
                if (e.number.isEmpty()) continue;
                if (e.name.isEmpty()) e.name = e.number;
                if (seen.add(e.name + "|" + tail(e.number))) out.add(e);
            }
        } catch (RuntimeException e) { /* an empty list is shown */ } finally { if (q != null) q.close(); }
        final Collator k = Collator.getInstance(); k.setStrength(Collator.PRIMARY);
        Collections.sort(out, new Comparator<Entry>() { public int compare(Entry a, Entry b) {
            boolean x = letter(a.name) == '#', y = letter(b.name) == '#';
            return x != y ? (x ? 1 : -1) : k.compare(a.name, b.name); } });
        return out;
    }

    static List<Entry> readRecent(Context c, List<Entry> book) {
        List<Entry> out = new ArrayList<Entry>();
        Map<String, String> names = new HashMap<String, String>();
        for (Entry e : book) if (!names.containsKey(tail(e.number))) names.put(tail(e.number), e.name);
        Cursor q = null;
        try {
            q = c.getContentResolver().query(CallLog.Calls.CONTENT_URI, new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE},
                null, null, CallLog.Calls.DATE + " DESC");
            while (q != null && out.size() < 60 && q.moveToNext()) {
                Entry e = new Entry(); e.number = text(q, 1); e.type = q.getInt(2); e.name = text(q, 0).trim();
                if (e.name.isEmpty() && names.containsKey(tail(e.number))) e.name = names.get(tail(e.number));
                if (e.name.isEmpty()) e.name = e.number.isEmpty() ? "Private number" : e.number;
                e.when = when(q.getLong(3), System.currentTimeMillis());
                Entry l = out.isEmpty() ? null : out.get(out.size() - 1);
                if (l != null && l.type == e.type && tail(l.number).equals(tail(e.number))) l.times++; else out.add(e);
            }
        } catch (RuntimeException e) { /* an empty list is shown */ } finally { if (q != null) q.close(); }
        return out;
    }
    private static String text(Cursor q, int i) { String s = q.getString(i); return s == null ? "" : s; }

    /** The last nine digits, so +351 912… and 912… are the same person. */
    static String tail(String n) { String d = n.replaceAll("[^0-9*#]", ""); return d.length() > 9 ? d.substring(d.length() - 9) : d; }
    /** First letter without its accent, or # for anything else. */
    static char letter(String n) {
        if (n.isEmpty()) return '#';
        char x = Character.toUpperCase(Normalizer.normalize(n.substring(0, 1), Normalizer.Form.NFD).charAt(0));
        return x >= 'A' && x <= 'Z' ? x : '#';
    }
    static String when(long t, long now) {
        Calendar a = Calendar.getInstance(), b = Calendar.getInstance(); a.setTimeInMillis(t); b.setTimeInMillis(now);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return new SimpleDateFormat("HH:mm", Locale.UK).format(a.getTime());
        b.add(Calendar.DAY_OF_YEAR, -1);
        if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)) return "Yesterday";
        return new SimpleDateFormat("d MMM", Locale.UK).format(a.getTime());
    }
    static String name(String number) {
        if (number.isEmpty()) return "";
        String t = tail(number);
        if (t.length() >= 6) for (Entry e : contacts) if (tail(e.number).equals(t)) return e.name;
        return number;
    }

    // ---- calls ----
    private static Object run(Object on, String method, Object... args) {
        if (on == null) return null;
        for (Method m : on.getClass().getMethods()) if (m.getName().equals(method) && m.getParameterTypes().length == args.length)
            try { m.setAccessible(true); return m.invoke(on, args); } catch (Exception e) { android.util.Log.w("E46", method + ": " + e); return null; }
        return null;
    }
    static Object device() {
        Object l = run(client, "getConnectedDevices");
        return l instanceof List && !((List<?>) l).isEmpty() ? ((List<?>) l).get(0) : null;
    }
    static boolean dial(String number) {
        Object d = device();
        if (d == null || number.isEmpty()) return false;
        Object r = run(client, "dial", d, number);
        return r != null && !Boolean.FALSE.equals(r);
    }
    /** The call to show first: ringing, then talking, then held. */
    static Call call() {
        Object d = device(), l = d == null ? null : run(client, "getCurrentCalls", d);
        Call best = null;
        if (l instanceof List) for (Object o : (List<?>) l) {
            Object s = run(o, "getState"), n = run(o, "getNumber");
            if (!(s instanceof Integer) || (Integer) s >= ENDED) continue;
            Call x = new Call(); x.state = (Integer) s; x.number = n == null ? "" : n.toString(); x.raw = o;
            if (best == null || rank(x) < rank(best)) best = x;
        }
        return best;
    }
    private static int rank(Call c) { return c.state == INCOMING || c.state == WAITING ? 0 : c.state == HELD ? 2 : 1; }
    static boolean ringing(Call c) { return c != null && (c.state == INCOMING || c.state == WAITING); }
    static String label(Call c) {
        return ringing(c) ? "Incoming call" : c.state == HELD ? "On hold" : c.state == DIALING || c.state == ALERTING ? "Calling" : "In call";
    }
    static void answer() { Object d = device(); if (d != null) run(client, "acceptCall", d, 0); }
    static void end(Call c) {
        Object d = device(); if (d == null || c == null) return;
        if (ringing(c)) run(client, "rejectCall", d); else run(client, "terminateCall", d, c.raw);
    }
    static void tone(char k) { Object d = device(); if (d != null) run(client, "sendDTMF", d, (byte) k); }
}
