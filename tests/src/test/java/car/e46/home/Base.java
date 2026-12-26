package car.e46.home;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.location.Location;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.TextView;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;

/** A unit with the factory apps, and helpers to press buttons and save screens. */
@Config(sdk = 28, qualifiers = "w1280dp-h720dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public abstract class Base {
    Application app; MediaController mc; Main m;
    @Before public void up() {
        app = RuntimeEnvironment.getApplication();
        Wake.reset(); Main.prefs(app).edit().putLong("alive", SystemClock.elapsedRealtime()).commit();
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        ShadowPackageManager pm = shadowOf(app.getPackageManager());
        for (String n : new String[]{"Radio","Music","Video","BT Music","Gallery","File Manager","Car Info","Settings","Sound Settings","Steering-WheelKey","AUX","Manual","Sound Recorder","CPLink","Android Auto","Chrome","Play Store","Maps","YouTube","HERE WeGo","Jlink","DAB+","Google","BT Call","HD2 Streaming","Spotify","Waze"}) {
            String pk = n.equals("Spotify") ? Media.SPOTIFY : n.equals("Waze") ? "com.waze" : "x." + n.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
            PackageInfo pi = new PackageInfo(); pi.packageName = pk; pi.applicationInfo = new ApplicationInfo(); pi.applicationInfo.packageName = pk; pm.installPackage(pi);
            ActivityInfo ai = new ActivityInfo(); ai.packageName = pk; ai.name = pk + ".Main"; ai.applicationInfo = pi.applicationInfo; ai.nonLocalizedLabel = n; ai.exported = true;
            pm.addOrUpdateActivity(ai);
            IntentFilter f = new IntentFilter(Intent.ACTION_MAIN); f.addCategory(Intent.CATEGORY_LAUNCHER); 
            try { pm.addIntentFilterForActivity(new ComponentName(pk, ai.name), f); } catch (Exception e) { throw new RuntimeException(e); }
        }
    }
    void media() {
        Settings.Secure.putString(app.getContentResolver(), "enabled_notification_listeners", Media.me(app).flattenToString());
        MediaSession s = new MediaSession(app, "t"); mc = new MediaController(app, s.getSessionToken());
        ShadowMediaController sm = shadowOf(mc); sm.setPackageName(Media.SPOTIFY);
        sm.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "A sample song with quite a long title").putString(MediaMetadata.METADATA_KEY_ARTIST, "Sample artist").putLong(MediaMetadata.METADATA_KEY_DURATION, 214000).putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art()).build());
        sm.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 62000, 1).build());
        shadowOf((MediaSessionManager) app.getSystemService(Context.MEDIA_SESSION_SERVICE)).addController(mc);
    }
    Bitmap art() { Bitmap b = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); Paint p = new Paint(1); p.setShader(new LinearGradient(0, 0, 0, 300, 0xFF1B2A6B, 0xFFE0567A, Shader.TileMode.CLAMP)); c.drawPaint(p);
        p.setShader(null); p.setColor(0xFFFFD9A0); c.drawCircle(150, 170, 62, p); p.setColor(0xFF141B40); c.drawRect(0, 205, 300, 300, p); return b; }
    void gps() {
        for (int i = 0; i < 60; i++) { Location l = new Location("gps"); l.setLatitude(39.5 + i * .0002); l.setLongitude(-8.4); l.setSpeed(22.2f); l.setAccuracy(5); l.setAltitude(84);
            Trip.add(l, SystemClock.elapsedRealtime() - (59 - i) * 1000); }
    }
    void start(int night) { Main.prefs(app).edit().putInt("night", night).putString("pl0", "spotify:playlist:a").putString("pn0", "Driving").commit();
        m = Robolectric.buildActivity(Main.class).setup().get(); idle(); }
    void idle() { shadowOf(Looper.getMainLooper()).idle(); }
    void wait(int ms) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms)); }
    void shot(String n) throws Exception {
        wait(400); View v = m.getWindow().getDecorView(); Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); for (int i = 0; i < 60; i++) v.draw(new Canvas(b)); // lets the speed arc finish moving
        FileOutputStream o = new FileOutputStream("shots/" + n + ".png"); b.compress(Bitmap.CompressFormat.PNG, 100, o); o.close(); }
    View find(View v, String s) { if (v.getVisibility() != View.VISIBLE) return null; if (s.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v; if (v instanceof TextView && s.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = find(((ViewGroup) v).getChildAt(i), s); if (r != null) return r; } return null; }
    View t(String s) { View v = find(m.getWindow().getDecorView(), s); assertNotNull("not on screen: " + s, v); return v; }
    void tap(String s) { View v = t(s); while (!v.isClickable()) v = (View) v.getParent(); v.performClick(); idle(); }
}
