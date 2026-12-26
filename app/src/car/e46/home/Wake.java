package car.e46.home;
import android.content.*;
import android.os.*;

/**
 * Opens the app when the car starts. The unit normally sleeps instead of switching off, so there are two signals:
 * its own ignition broadcast (com.jancar.services.action.acc) and the screen coming back after a while.
 */
public class Wake extends BroadcastReceiver {
    static final String ACC = "com.jancar.services.action.acc";
    static final long SLEPT = 60000, ALIVE = 30000;
    static boolean welcome;
    static Main shown;
    private static boolean started;
    private static long offAt = -1, openedAt = -100000;
    private static final Handler h = new Handler(Looper.getMainLooper());

    static boolean on(Context c) { return Main.prefs(c).getBoolean("autostart", true); }

    /** Listens for as long as this process lives; the trip and media services keep it alive. */
    static void start(Context context) {
        if (started) return;
        started = true;
        final Context c = context.getApplicationContext();
        long last = Main.prefs(c).getLong("alive", -1), now = SystemClock.elapsedRealtime();
        // A new process after a restart or a long gap: the car has just been started.
        if (last < 0 || now < last || now - last > ALIVE + SLEPT) welcome = true;
        IntentFilter f = new IntentFilter(ACC); f.addAction(Intent.ACTION_SCREEN_ON); f.addAction(Intent.ACTION_SCREEN_OFF);
        c.registerReceiver(new Wake(), f);
        new Runnable() { public void run() { Main.prefs(c).edit().putLong("alive", SystemClock.elapsedRealtime()).apply(); h.postDelayed(this, ALIVE); } }.run();
    }

    @Override public void onReceive(final Context c, Intent i) {
        String a = i.getAction(); long now = SystemClock.elapsedRealtime();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a)) { open(c, now); return; }
        if (Intent.ACTION_SCREEN_OFF.equals(a) || ACC.equals(a) && !i.getBooleanExtra("acc", true)) {
            if (offAt < 0) offAt = now;
            if (shown != null) shown.curtain(true);
        } else if (offAt >= 0 && (ACC.equals(a) || Intent.ACTION_SCREEN_ON.equals(a))) {
            boolean slept = ACC.equals(a) || now - offAt > SLEPT;
            offAt = -1;
            if (slept) open(c, now); else if (shown != null) shown.curtain(false);
        }
    }

    private static void open(Context context, long now) {
        final Context c = context.getApplicationContext();
        if (!on(c)) { if (shown != null) shown.curtain(false); return; }
        if (now - openedAt < 10000) return;
        openedAt = now; welcome = true; launch(c);
        // The unit can bring its last app back a moment later; ask once more.
        h.postDelayed(new Runnable() { public void run() { if (shown == null) launch(c); } }, 3000);
    }
    private static void launch(Context c) {
        try { c.startActivity(new Intent(c, Main.class).setAction(Intent.ACTION_MAIN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { android.util.Log.w("E46", "open: " + e); }
    }
    static void reset() { started = false; welcome = false; shown = null; offAt = -1; openedAt = -100000; h.removeCallbacksAndMessages(null); }
}
