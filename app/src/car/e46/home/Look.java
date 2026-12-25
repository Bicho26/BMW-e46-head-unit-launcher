package car.e46.home;
import android.graphics.*;
import java.util.Calendar;

/** The two palettes. Night amber is sampled from the instrument cluster. */
class Look {
    static boolean night = true;
    static int text() { return night ? 0xFFFEAF4E : 0xFFFFF0DC; }
    static int red() { return night ? 0xFFF0561D : 0xFFFF6A26; }
    static int dim() { return night ? 0xFFD0834A : 0xFFC79A77; }
    static int panel() { return night ? 0xFF260E06 : 0xFF23140D; }
    static int line() { return night ? 0xFF66290F : 0xFF6B3A22; }
    static final int GROUND = 0xFF050201, INK = 0xFF120400;

    /** Turns album covers and app icons amber at night, so nothing white glares. */
    static ColorFilter amber() {
        if (!night) return null;
        float r = .3f, g = .59f, b = .11f;
        return new ColorMatrixColorFilter(new float[]{
            r, g, b, 0, 0, r * .66f, g * .66f, b * .66f, 0, 0, r * .28f, g * .28f, b * .28f, 0, 0, 0, 0, 0, 1, 0});
    }

    /** True between sunset and sunrise at this place. */
    static boolean dark(Calendar now, double lat, double lon) {
        double day = now.get(Calendar.DAY_OF_YEAR), g = 2 * Math.PI / 365 * (day - 1);
        double eq = 229.18 * (.000075 + .001868 * Math.cos(g) - .032077 * Math.sin(g) - .014615 * Math.cos(2 * g) - .040849 * Math.sin(2 * g));
        double dec = .006918 - .399912 * Math.cos(g) + .070257 * Math.sin(g) - .006758 * Math.cos(2 * g) + .000907 * Math.sin(2 * g);
        double tz = (now.get(Calendar.ZONE_OFFSET) + now.get(Calendar.DST_OFFSET)) / 60000.0;
        double min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) + eq + 4 * lon - tz;
        double h = Math.toRadians(min / 4 - 180), f = Math.toRadians(lat);
        double alt = Math.asin(Math.sin(f) * Math.sin(dec) + Math.cos(f) * Math.cos(dec) * Math.cos(h));
        return Math.toDegrees(alt) < -.83;
    }
}
