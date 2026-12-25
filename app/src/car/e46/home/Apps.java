package car.e46.home;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Drawable;
import java.text.Collator;
import java.util.*;
import java.util.regex.Pattern;

/** Finds the apps on the unit. Factory package names vary, so slots are matched by name and can be changed by hand. */
class Apps {
    static class App {
        String label; ComponentName name; ResolveInfo info; Drawable icon;
        String key() { return name.flattenToString(); }
    }
    static final Pattern HIDE = Pattern.compile("(?i)radio|fm radio|dab\\+?|hd2 streaming|jlink|here wego|google|chrome|gallery|video|aux|av ?in|sound recorder|manual|car info|music|cplink");

    static List<App> all(Context c) {
        PackageManager pm = c.getPackageManager();
        List<App> out = new ArrayList<App>();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            if (r.activityInfo.packageName.equals(c.getPackageName())) continue;
            App a = new App();
            a.info = r; a.label = String.valueOf(r.loadLabel(pm)).trim();
            a.name = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            out.add(a);
        }
        final Collator k = Collator.getInstance();
        Collections.sort(out, new Comparator<App>() { public int compare(App x, App y) { return k.compare(x.label, y.label); } });
        return out;
    }

    static boolean hidden(Context c, App a) {
        return Main.prefs(c).getBoolean("hide:" + a.key(), HIDE.matcher(a.label).matches());
    }
    static void hide(Context c, App a, boolean h) { Main.prefs(c).edit().putBoolean("hide:" + a.key(), h).apply(); }

    static App find(Context c, String slot) {
        List<App> l = all(c);
        String chosen = Main.prefs(c).getString("slot:" + slot, null);
        if (chosen != null) for (App a : l) if (a.key().equals(chosen)) return a;
        String pkg = null, re = null;
        if (slot.equals("phone")) { pkg = "com.jancar.bluetooth"; re = "bt call|bt phone|bluetooth call|bluetooth phone|phone|dialer"; }
        else if (slot.equals("sound")) re = "sound settings?|sound|dsp|equalizer|eq";
        else if (slot.equals("auto")) re = "android ?auto|zlink.*|headunit.*";
        else if (slot.equals("maps")) { pkg = "com.waze"; re = "waze"; }
        else if (slot.equals("gmaps")) { pkg = "com.google.android.apps.maps"; re = "maps|google maps"; }
        else if (slot.equals("youtube")) { pkg = "com.google.android.youtube"; re = "youtube"; }
        else if (slot.equals("files")) re = "file ?manager|files|explorer";
        else if (slot.equals("settings")) re = "settings";
        Pattern p = Pattern.compile("(?i)" + re);
        for (App a : l) if (p.matcher(a.label).matches()) return a;
        if (pkg != null) for (App a : l) if (a.name.getPackageName().equals(pkg)) return a;
        return null;
    }

    static boolean open(Context c, App a) {
        if (a == null) return false;
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(a.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
            return true;
        } catch (RuntimeException e) { return false; }
    }
}
