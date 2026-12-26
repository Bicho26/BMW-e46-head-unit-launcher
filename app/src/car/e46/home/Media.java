package car.e46.home;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.media.MediaMetadata;
import android.media.session.*;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.view.KeyEvent;
import java.util.List;

/** Notification access is what lets a home app see and control the Spotify session. */
public class Media extends NotificationListenerService {
    static final String SPOTIFY = "com.spotify.music";

    @Override public void onCreate() { super.onCreate(); Wake.start(this); }

    static ComponentName me(Context c) { return new ComponentName(c, Media.class); }

    static boolean allowed(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        if (s != null) for (String x : s.split(":")) if (me(c).equals(ComponentName.unflattenFromString(x))) return true;
        return false;
    }

    static MediaController spotify(Context c) {
        if (!allowed(c)) return null;
        try {
            List<MediaController> l = ((MediaSessionManager) c.getSystemService(MEDIA_SESSION_SERVICE)).getActiveSessions(me(c));
            for (MediaController m : l) if (SPOTIFY.equals(m.getPackageName())) return m;
        } catch (SecurityException e) { /* access was just taken away */ }
        return null;
    }

    static boolean playing(MediaController m) {
        PlaybackState p = m == null ? null : m.getPlaybackState();
        return p != null && p.getState() == PlaybackState.STATE_PLAYING;
    }

    static long position(MediaController m) {
        PlaybackState p = m == null ? null : m.getPlaybackState();
        if (p == null) return 0;
        long t = p.getPosition();
        if (p.getState() == PlaybackState.STATE_PLAYING && p.getLastPositionUpdateTime() > 0)
            t += (long) ((android.os.SystemClock.elapsedRealtime() - p.getLastPositionUpdateTime()) * p.getPlaybackSpeed());
        return Math.max(0, t);
    }

    static String text(MediaController m, String key) {
        MediaMetadata d = m == null ? null : m.getMetadata();
        String s = d == null ? null : d.getString(key);
        return s == null ? "" : s;
    }

    /** Wakes Spotify when it has no session yet. False when it has no button receiver. */
    static boolean wake(Context c) {
        Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(SPOTIFY);
        List<ResolveInfo> l = c.getPackageManager().queryBroadcastReceivers(i, 0);
        if (l.isEmpty()) return false;
        i.setClassName(SPOTIFY, l.get(0).activityInfo.name);
        try {
            c.sendBroadcast(new Intent(i).putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY)));
            c.sendBroadcast(new Intent(i).putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY)));
            return true;
        } catch (RuntimeException e) { return false; }
    }
}
