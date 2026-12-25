package car.e46.home;
import android.graphics.*;
import java.util.Calendar;

/** Neutral dark surfaces with one accent, the orange of the instrument cluster. Night is warmer and dimmer. */
class Look {
    static boolean night = true;
    static final int RED = 0xFFE5443A, INK = 0xFF1A0A02;
    static int ground() { return night ? 0xFF070505 : 0xFF0C0C0E; }
    static int card() { return night ? 0xFF171210 : 0xFF1D1D21; }
    static int raised() { return night ? 0xFF282019 : 0xFF303036; }
    static int text() { return night ? 0xFFF2DFD0 : 0xFFFFFFFF; }
    static int dim() { return night ? 0xFFA38D7E : 0xFFB4B1B4; }
    static int accent() { return night ? 0xFFFF6A1F : 0xFFFF7A2E; }
    static int soft() { return night ? 0xFF3A1C0D : 0xFF47260F; }

    /** Takes the glare off album covers and app icons at night. */
    static ColorFilter calm() {
        return night ? new ColorMatrixColorFilter(new float[]{.88f, 0, 0, 0, 0, 0, .8f, 0, 0, 0, 0, 0, .7f, 0, 0, 0, 0, 0, 1, 0}) : null;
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
