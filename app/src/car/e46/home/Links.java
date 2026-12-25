package car.e46.home;
import java.util.regex.*;

/** Reads a Spotify link out of shared text. */
class Links {
    private static final Pattern WEB = Pattern.compile("open\\.spotify\\.com/(?:intl-[a-z-]+/)?(?:user/[^/\\s]+/)?(playlist|album|artist|show|track|episode)/([A-Za-z0-9]+)");
    private static final Pattern URI = Pattern.compile("spotify:(playlist|album|artist|show|track|episode):([A-Za-z0-9]+)");
    static String parse(String s) {
        if (s == null) return null;
        for (Pattern p : new Pattern[]{WEB, URI}) { Matcher m = p.matcher(s); if (m.find()) return "spotify:" + m.group(1) + ":" + m.group(2); }
        return null;
    }
}
