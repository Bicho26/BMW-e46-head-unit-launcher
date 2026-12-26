package car.e46.home;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;

/** GPS speed and trip. A foreground service, so the trip keeps counting while Android Auto is on screen. */
public class Trip extends Service implements LocationListener {
    static Location last;
    static long lastAt;
    static float dist, max;
    static long moving;
    private static boolean loaded;
    private long saved;

    static boolean fix() { return last != null && SystemClock.elapsedRealtime() - lastAt < 4000; }
    static float kmh() { return fix() && last.hasSpeed() ? last.getSpeed() * 3.6f : 0; }
    static float avg() { return moving < 1000 ? 0 : dist / (moving / 1000f) * 3.6f; }

    static void load(Context c) {
        if (loaded) return;
        SharedPreferences p = Main.prefs(c);
        dist = p.getFloat("dist", 0); max = p.getFloat("max", 0); moving = p.getLong("moving", 0); loaded = true;
    }
    static void save(Context c) {
        if (loaded) Main.prefs(c).edit().putFloat("dist", dist).putFloat("max", max).putLong("moving", moving).apply();
    }
    static void reset(Context c) { dist = max = 0; moving = 0; save(c); }

    /** Counts one GPS fix; jumps, standing still and poor fixes are left out. */
    static void add(Location l, long now) {
        if (last != null && l.hasSpeed() && l.getSpeed() > 1 && l.getAccuracy() < 40) {
            long dt = now - lastAt;
            float d = last.distanceTo(l);
            if (dt > 0 && dt < 120000 && d / (dt / 1000f) < 85) { dist += d; moving += dt; }
            max = Math.max(max, l.getSpeed() * 3.6f);
        }
        last = l; lastAt = now;
    }

    @Override public void onCreate() {
        load(this); Wake.start(this);
        NotificationManager n = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        n.createNotificationChannel(new NotificationChannel("trip", "Trip", NotificationManager.IMPORTANCE_MIN));
        startForeground(1, new Notification.Builder(this, "trip").setSmallIcon(R.drawable.ic).setContentTitle("E46 is ready").build());
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { stopSelf(); return; }
        try {
            ((LocationManager) getSystemService(LOCATION_SERVICE)).requestLocationUpdates(LocationManager.GPS_PROVIDER, 500, 0, this);
        } catch (RuntimeException e) { stopSelf(); }
    }
    @Override public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }
    @Override public void onDestroy() {
        ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(this);
        save(this);
    }
    @Override public void onLocationChanged(Location l) {
        long now = SystemClock.elapsedRealtime();
        add(l, now);
        if (now - saved > 15000) { saved = now; save(this); }
    }
    @Override public void onStatusChanged(String p, int s, Bundle b) {}
    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}
    @Override public IBinder onBind(Intent i) { return null; }
}
