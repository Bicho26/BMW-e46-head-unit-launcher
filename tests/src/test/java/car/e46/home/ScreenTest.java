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

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w1280dp-h720dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class ScreenTest {
    Application app; MediaController mc; Main m;
    @Before public void up() {
        app = RuntimeEnvironment.getApplication();
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        ShadowPackageManager pm = shadowOf(app.getPackageManager());
        for (String n : new String[]{"Radio","Music","Video","BT Music","Gallery","File Manager","Car Info","Settings","Sound Settings","Steering-WheelKey","AUX","Manual","Sound Recorder","CPLink","Android Auto","Chrome","Play Store","Maps","YouTube","HERE WeGo","Jlink","DAB+","Google","BT Call","HD2 Streaming","Spotify"}) {
            String pk = n.equals("Spotify") ? Media.SPOTIFY : "x." + n.replaceAll("[^A-Za-z0-9]", "").toLowerCase();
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
        sm.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "A sample song with quite a long title").putString(MediaMetadata.METADATA_KEY_ARTIST, "Sample artist").putLong(MediaMetadata.METADATA_KEY_DURATION, 214000).build());
        sm.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 62000, 1).build());
        shadowOf((MediaSessionManager) app.getSystemService(Context.MEDIA_SESSION_SERVICE)).addController(mc);
    }
    void gps() {
        for (int i = 0; i < 60; i++) { Location l = new Location("gps"); l.setLatitude(39.5 + i * .0002); l.setLongitude(-8.4); l.setSpeed(22.2f); l.setAccuracy(5); l.setAltitude(84);
            Trip.add(l, SystemClock.elapsedRealtime() - (59 - i) * 1000); }
    }
    void start(int night) { Main.prefs(app).edit().putInt("night", night).putString("pl0", "spotify:playlist:a").putString("pn0", "Driving").commit();
        m = Robolectric.buildActivity(Main.class).setup().get(); idle(); }
    void idle() { shadowOf(Looper.getMainLooper()).idle(); }
    void shot(String n) throws Exception {
        idle(); View v = m.getWindow().getDecorView(); Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream("shots/" + n + ".png"); b.compress(Bitmap.CompressFormat.PNG, 100, o); o.close(); }
    View find(View v, String s) { if (v instanceof TextView && s.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = find(((ViewGroup) v).getChildAt(i), s); if (r != null) return r; } return null; }
    View t(String s) { View v = find(m.getWindow().getDecorView(), s); assertNotNull("not on screen: " + s, v); return v; }
    void tap(String s) { View v = t(s); while (!v.isClickable()) v = (View) v.getParent(); v.performClick(); idle(); }

    @Test public void screens() throws Exception {
        media(); gps(); start(1); shot("1home");
        tap("Spotify"); t("Driving"); t("Pause"); shot("2spotify"); tap("Menu");
        tap("On-board computer"); shot("3trip"); tap("Menu");
        tap("Gauges"); shot("4gauges"); tap("Menu");
        tap("Android Auto and apps"); shot("5apps"); tap("All apps"); t("Play Store"); assertNull(find(m.getWindow().getDecorView(), "Radio")); shot("6all");
        tap("Show hidden"); t("Leave out hidden"); m.onBackPressed(); idle(); tap("Menu");
        tap("Settings"); shot("7settings"); tap("Never"); tap("Menu"); shot("8day");
    }
    @Test public void slots() {
        start(1);
        String[][] w = {{"phone","BT Call"},{"sound","Sound Settings"},{"auto","Android Auto"},{"maps","Maps"},{"youtube","YouTube"},{"files","File Manager"},{"settings","Settings"}};
        for (String[] x : w) assertEquals(x[1], Apps.find(app, x[0]).label);
        while (shadowOf(app).getNextStartedActivity() != null) {}
        tap("Telephone"); assertEquals("x.btcall", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
    }
    @Test public void noAccessNoGps() throws Exception { Trip.last = null; start(1); tap("Spotify"); t("Allow access"); shot("9ask"); tap("Allow access"); }
    @Test public void tripMath() { Trip.last = null; Trip.reset(app); gps(); assertEquals(59 * 22.2, Trip.dist, 15); assertEquals(80, Trip.avg(), 1.5);
        Location far = new Location("gps"); far.setLatitude(41); far.setLongitude(-8.4); far.setSpeed(20); far.setAccuracy(5); float d = Trip.dist; Trip.add(far, Trip.lastAt + 1000); assertEquals(d, Trip.dist, .1); }
    @Test public void share() {
        Intent i = new Intent(app, Main.class).setAction(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "https://open.spotify.com/playlist/abc123?si=1");
        m = Robolectric.buildActivity(Main.class, i).setup().get(); idle();
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(DialogInterface.BUTTON_POSITIVE).performClick(); idle();
        assertEquals("spotify:playlist:abc123", Main.prefs(app).getString("pl0", "")); }
    @Test @Config(qualifiers = "w1280dp-h656dp-land-mdpi") public void withFactoryBar() throws Exception { media(); gps(); start(1); shot("a656"); }
}
