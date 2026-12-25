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
public class ScreenTest extends Base {
    @Test public void screens() throws Exception {
        media(); gps(); start(1); t("Pause"); shot("1home");
        tap("Spotify"); t("Driving"); t("Pause"); shot("2spotify");
        tap("Drive"); shot("4drive");
        tap("Apps"); t("Play Store"); assertNull(find(m.getWindow().getDecorView(), "Radio")); shot("5apps");
        tap("Show hidden"); t("Leave out hidden");
        tap("Settings"); shot("7settings"); tap("mph"); tap("km/h"); tap("Never"); tap("Home"); shot("8day"); tap("Drive"); m.onBackPressed(); idle(); t("Maps");
    }
    @Test public void slots() {
        start(1);
        String[][] w = {{"phone","BT Call"},{"sound","Sound Settings"},{"auto","Android Auto"},{"maps","Waze"},{"gmaps","Maps"},{"youtube","YouTube"},{"files","File Manager"},{"settings","Settings"}};
        for (String[] x : w) assertEquals(x[1], Apps.find(app, x[0]).label);
        while (shadowOf(app).getNextStartedActivity() != null) {}
        tap("Phone"); t("Recent"); assertNull(shadowOf(app).getNextStartedActivity());
        tap("Bluetooth"); assertEquals("x.btcall", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
    }
    @Test public void mapsOpensWaze() {
        start(1); while (shadowOf(app).getNextStartedActivity() != null) {}
        tap("Maps"); assertEquals("com.waze", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
        tap("Apps"); tap("Maps"); assertEquals("com.waze", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
    }
    @Test public void withoutWazeOffersIt() {
        shadowOf(app.getPackageManager()).removeActivity(new ComponentName("com.waze", "com.waze.Main")); shadowOf(app.getPackageManager()).removePackage("com.waze"); start(1); while (shadowOf(app).getNextStartedActivity() != null) {}
        tap("Maps"); AlertDialog d = (AlertDialog) ShadowDialog.getLatestDialog();
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick(); idle(); assertEquals("market://details?id=com.waze", shadowOf(app).getNextStartedActivity().getDataString());
        tap("Maps"); ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(DialogInterface.BUTTON_NEUTRAL).performClick(); idle();
        assertEquals("x.maps", shadowOf(app).getNextStartedActivity().getComponent().getPackageName());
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
