package car.e46.home;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends Activity {
    static Typeface font = Typeface.DEFAULT, bold = Typeface.DEFAULT_BOLD;
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("e46", 0); }

    static final String[][] MENU = {{"spotify", "Spotify"}, {"phone", "Telephone"}, {"trip", "On-board computer"}, {"gauges", "Gauges"},
        {"apps", "Android Auto and apps"}, {"sound", "Sound"}, {"set", "Settings"}};
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout root, body;
    private View shade;
    private TextView clock, foot, footR;
    private TextView bigClock, date, title, artist, pos, len, play, speed, tDist, tAvg, tMax, tTime, tAlt;
    private ProgressBar bar;
    private Cover cover;
    private Dial dial;
    private float u = 1;
    private String page = "home", opened = "spotify";
    private boolean showHidden;
    private int tab;
    private String number = "", callNow = "";
    private TextView typed;
    private int w0, h0;

    abstract class Do implements View.OnClickListener {
        abstract void go();
        public void onClick(View v) { go(); }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            font = Typeface.createFromAsset(getAssets(), "BarlowSemiCondensed-Medium.ttf");
            bold = Typeface.createFromAsset(getAssets(), "BarlowSemiCondensed-SemiBold.ttf");
        } catch (RuntimeException e) { /* the system font still works */ }
        Trip.load(this);
        if (b != null) page = b.getString("page", "home");
        root = new FrameLayout(this);
        root.setBackgroundColor(Look.GROUND);
        setContentView(root);
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int bt, int a, int c, int d, int e) {
                if (r - l == w0 && bt - t == h0) return;
                w0 = r - l; h0 = bt - t;
                u = Math.max(.3f, Math.min(w0 / 1280f, h0 / 720f));
                h.post(new Runnable() { public void run() { draw(); } });
            }
        });
        night();
        Phone.changed = new Runnable() { public void run() { if (page.equals("phone") && w0 > 0) draw(); } };
        shared(getIntent());
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
    }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putString("page", page); }
    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { trip(); Phone.start(this); draw(); }
    @Override protected void onDestroy() { super.onDestroy(); if (isFinishing()) Phone.changed = null; }
    private void trip() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            startForegroundService(new Intent(this, Trip.class));
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i); setIntent(i);
        if (!shared(i)) show("home");
    }
    @Override protected void onResume() {
        super.onResume(); full();
        // The unit's fast sleep can stop this app; ask Android to connect the media access again.
        if (Media.allowed(this)) try { NotificationListenerService.requestRebind(Media.me(this)); } catch (RuntimeException e) { }
        trip(); Phone.start(this); night(); if (w0 > 0) draw();
        h.removeCallbacks(tick); h.post(tick);
    }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); Trip.save(this); }
    @Override public void onWindowFocusChanged(boolean f) { if (f) full(); }
    @Override public void onBackPressed() { if (page.equals("all")) show("apps"); else if (!page.equals("home")) show("home"); }
    private void full() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private final Runnable tick = new Runnable() { public void run() { if (night()) draw(); else live(); h.postDelayed(this, 500); } };

    /** Works out day or night; true when it changed. */
    private boolean night() {
        int m = prefs(this).getInt("night", 0);
        double lat = 40, lon = TimeZone.getDefault().getRawOffset() / 240000.0;
        if (Trip.last != null) { lat = Trip.last.getLatitude(); lon = Trip.last.getLongitude(); }
        boolean n = m == 1 || m == 0 && Look.dark(Calendar.getInstance(), lat, lon), ch = n != Look.night;
        Look.night = n;
        return ch;
    }

    void show(String p) {
        if (p.equals("sound")) { opened = p; openSlot(p); draw(); return; }
        if (p.equals("phone")) { tab = 0; number = ""; Phone.start(this); }
        for (String[] m : MENU) if (m[0].equals(p)) opened = p;
        page = p; draw();
    }
    private void openSlot(String s) { if (!Apps.open(this, Apps.find(this, s))) pick(s); }

    // ---- building blocks ----
    private int px(float v) { return Math.round(v * u); }
    private TextView text(String s, float size, int col, boolean b) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(0, size * u); t.setTextColor(col); t.setTypeface(b ? bold : font); t.setIncludeFontPadding(false);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private Drawable box(int fill, int edge, int w) {
        GradientDrawable g = new GradientDrawable(); g.setColor(fill); if (w > 0) g.setStroke(Math.max(1, px(w)), edge); return g;
    }
    private TextView key(String s, boolean on, View.OnClickListener c) {
        TextView t = text(s, 32, Look.text(), on);
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, box(Look.red(), Look.red(), 2));
        d.addState(new int[]{android.R.attr.state_focused}, box(on ? Look.red() : Look.line(), Look.text(), 4));
        d.addState(new int[]{}, box(on ? Look.red() : Look.panel(), on ? Look.red() : Look.line(), 2));
        t.setBackground(d);
        t.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_pressed}, {}}, new int[]{Look.INK, on ? Look.INK : Look.text()}));
        t.setGravity(Gravity.CENTER); t.setPadding(px(16), 0, px(16), 0); t.setFocusable(true); t.setOnClickListener(c);
        return t;
    }
    private LinearLayout box(boolean vertical) {
        LinearLayout l = new LinearLayout(this); l.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        l.setBaselineAligned(false); return l;
    }
    private LinearLayout.LayoutParams lp(float w, float hh, float weight) {
        return new LinearLayout.LayoutParams(w < 0 ? (int) w : px(w), hh < 0 ? (int) hh : px(hh), weight);
    }
    private LinearLayout.LayoutParams gap(LinearLayout.LayoutParams p, float l, float t) { p.leftMargin = px(l); p.topMargin = px(t); return p; }
    private View rule() { View v = new View(this); v.setBackgroundColor(Look.line()); return v; }
    private TextView row(LinearLayout to, String a, String b, float hh) {
        LinearLayout r = box(false); r.setPadding(px(8), 0, px(8), 0); r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(a, 30, Look.text(), false), lp(0, WRAP, 1));
        TextView v = text(b, 42, Look.text(), true); r.addView(v, lp(WRAP, WRAP, 0));
        to.addView(r, lp(MATCH, hh, 0)); to.addView(rule(), lp(MATCH, 1, 0));
        return v;
    }
    private LinearLayout setting(LinearLayout to, String a) {
        LinearLayout r = box(false); r.setPadding(px(8), 0, px(8), 0); r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(a, 34, Look.text(), false), lp(0, WRAP, 1));
        to.addView(r, lp(MATCH, 0, 1)); to.addView(rule(), lp(MATCH, 1, 0));
        return r;
    }

    // ---- pages ----
    private void draw() {
        if (w0 == 0) return;
        bigClock = date = title = artist = pos = len = play = typed = speed = tDist = tAvg = tMax = tTime = tAlt = null; bar = null; cover = null; dial = null;
        root.removeAllViews();
        LinearLayout all = box(true);
        LinearLayout top = box(false); top.setBackgroundColor(Look.panel()); top.setPadding(px(32), 0, px(32), 0); top.setGravity(Gravity.CENTER_VERTICAL);
        if (!page.equals("home")) {
            TextView b = text("Menu", 30, Look.red(), true); b.setPadding(0, 0, px(32), 0); b.setFocusable(true);
            b.setOnClickListener(new Do() { void go() { show("home"); } });
            top.addView(b, lp(WRAP, MATCH, 0));
        }
        String t = page.equals("all") ? "All apps" : "";
        for (String[] m : MENU) if (m[0].equals(page)) t = m[1];
        top.addView(text(t, 30, Look.text(), true), lp(0, MATCH, 1));
        clock = text("", 30, Look.text(), false); top.addView(clock, lp(WRAP, MATCH, 0));
        all.addView(top, lp(MATCH, 64, 0));
        View r = new View(this); r.setBackgroundColor(Look.red()); all.addView(r, lp(MATCH, 2, 0));
        body = new FrameLayout(this); body.setPadding(px(32), px(24), px(32), px(24));
        all.addView(body, lp(MATCH, 0, 1));
        all.addView(rule(), lp(MATCH, 2, 0));
        LinearLayout f = box(false); f.setBackgroundColor(Look.panel()); f.setPadding(px(32), 0, px(32), 0);
        foot = text("", 26, Look.dim(), false); f.addView(foot, lp(0, MATCH, 1));
        foot.setOnClickListener(new Do() { void go() { show("spotify"); } });
        footR = text("", 26, Look.dim(), false); footR.setOnClickListener(new Do() { void go() { if (!callNow.isEmpty()) show("phone"); } });
        f.addView(footR, lp(WRAP, MATCH, 0));
        all.addView(f, lp(MATCH, 70, 0));
        View v = page.equals("spotify") ? spotify() : page.equals("phone") ? phone() : page.equals("trip") ? tripPage() : page.equals("gauges") ? gauges()
            : page.equals("apps") ? apps() : page.equals("all") ? allApps() : page.equals("set") ? settings() : home();
        body.addView(v, new FrameLayout.LayoutParams(MATCH, MATCH));
        root.addView(all, new FrameLayout.LayoutParams(MATCH, MATCH));
        shade = new View(this); shade.setBackgroundColor(Look.night ? Color.argb(prefs(this).getInt("dim", 10) * 255 / 100, 0, 0, 0) : 0);
        root.addView(shade, new FrameLayout.LayoutParams(MATCH, MATCH));
        live();
    }

    private View home() {
        LinearLayout o = box(false), m = box(true), s = box(true);
        for (final String[] x : MENU) {
            boolean on = x[0].equals(opened);
            TextView t = key(x[1], on, new Do() { void go() { show(x[0]); } });
            t.setTextSize(0, 36 * u); t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(px(24), 0, px(16), 0);
            if (!on) {
                StateListDrawable d = new StateListDrawable();
                d.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(Look.red()));
                d.addState(new int[]{android.R.attr.state_focused}, box(Look.line(), Look.text(), 4));
                d.addState(new int[]{}, new ColorDrawable(0)); t.setBackground(d);
            }
            if (x[0].equals("sound")) hold(t, x[0]);
            m.addView(t, lp(MATCH, 0, 1)); m.addView(rule(), lp(MATCH, 1, 0));
            if (on) t.requestFocus();
        }
        s.setGravity(Gravity.CENTER_VERTICAL);
        bigClock = text("", 168, Look.text(), false); s.addView(bigClock, lp(MATCH, WRAP, 0));
        date = text("", 44, Look.dim(), false); s.addView(date, gap(lp(MATCH, WRAP, 0), 6, 4));
        s.addView(new View(this), lp(MATCH, 30, 0));
        speed = row(s, "Speed", "", 80); tDist = row(s, "Trip", "", 80);
        o.addView(m, lp(520, MATCH, 0)); o.addView(s, gap(lp(0, MATCH, 1), 48, 0));
        return o;
    }

    private View spotify() {
        if (!installed(Media.SPOTIFY)) return ask("Spotify isn't installed yet", "Install it from the Play Store, open it once and log in.", "Play Store",
            new Do() { void go() { view("market://details?id=" + Media.SPOTIFY, null); } });
        if (!Media.allowed(this)) return ask("Allow access to Spotify", "Turn on E46 in the next list. This lets the screen show and control the music.", "Allow access",
            new Do() { void go() { access(); } });
        LinearLayout o = box(false), c = box(true), k = box(false), p = box(true), n = box(false);
        o.setGravity(Gravity.CENTER_VERTICAL); 
        cover = new Cover(this); o.addView(cover, lp(300, 300, 0));
        cover.setOnClickListener(new Do() { void go() { openSpotify(); } });
        title = text("", 52, Look.text(), true); c.addView(title, lp(MATCH, WRAP, 0));
        artist = text("", 34, Look.dim(), false); c.addView(artist, gap(lp(MATCH, WRAP, 0), 0, 10));
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.setMax(1000);
        LayerDrawable ld = new LayerDrawable(new Drawable[]{new ColorDrawable(Look.line()), new ClipDrawable(new ColorDrawable(Look.red()), Gravity.LEFT, ClipDrawable.HORIZONTAL)});
        ld.setId(0, android.R.id.background); ld.setId(1, android.R.id.progress); bar.setProgressDrawable(ld);
        c.addView(bar, gap(lp(MATCH, 14, 0), 0, 34));
        pos = text("", 28, Look.text(), false); len = text("", 28, Look.text(), false);
        n.addView(pos, lp(0, WRAP, 1)); n.addView(len, lp(WRAP, WRAP, 0)); c.addView(n, gap(lp(MATCH, WRAP, 0), 0, 10));
        k.addView(key("Previous", false, new Do() { void go() { control(-1); } }), lp(0, 84, 1));
        play = key("Play", true, new Do() { void go() { control(0); } }); k.addView(play, gap(lp(0, 84, 1), 12, 0));
        k.addView(key("Next", false, new Do() { void go() { control(1); } }), gap(lp(0, 84, 1), 12, 0));
        c.addView(k, gap(lp(MATCH, WRAP, 0), 0, 24));
        o.addView(c, gap(lp(0, WRAP, 1), 36, 0));
        for (int i = 0; i < 4; i++) {
            final int at = i; final String uri = prefs(this).getString("pl" + i, null);
            final String name = prefs(this).getString("pn" + i, "");
            TextView t = key(uri == null ? "Add playlist" : name, false, new Do() { void go() {
                if (uri == null) note("Add a playlist", "In Spotify, open a playlist, tap Share, then More, and choose E46."); else playUri(uri); } });
            if (uri == null) t.setTextColor(Look.dim());
            else t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
                new AlertDialog.Builder(Main.this).setTitle("Remove " + name + "?").setNegativeButton("Keep", null)
                    .setPositiveButton("Remove", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                        prefs(Main.this).edit().remove("pl" + at).remove("pn" + at).apply(); draw(); } }).show();
                return true; } });
            t.setGravity(Gravity.CENTER_VERTICAL); p.addView(t, gap(lp(MATCH, 84, 0), 0, i == 0 ? 0 : 14));
        }
        p.addView(key("Open Spotify", false, new Do() { void go() { openSpotify(); } }), gap(lp(MATCH, 84, 0), 0, 14));
        o.addView(p, gap(lp(330, WRAP, 0), 36, 0));
        return o;
    }
    private View ask(String a, String b, String button, View.OnClickListener c) {
        LinearLayout o = box(true); o.setGravity(Gravity.CENTER_VERTICAL);
        o.addView(text(a, 64, Look.text(), true), lp(MATCH, WRAP, 0));
        TextView t = text(b, 34, Look.dim(), false); t.setSingleLine(false); o.addView(t, gap(lp(900, WRAP, 0), 0, 16));
        o.addView(key(button, true, c), gap(lp(360, 96, 0), 0, 40));
        return o;
    }

    // ---- telephone ----
    private View phone() {
        LinearLayout o = box(true), m = box(false);
        String[] n = {"Recent", "Contacts", "Dial"};
        for (int i = 0; i < 3; i++) { final int v = i; m.addView(key(n[i], tab == i, new Do() { void go() { tab = v; draw(); } }), gap(lp(200, 72, 0), i == 0 ? 0 : 12, 0)); }
        m.addView(new View(this), lp(0, 1, 1));
        TextView bt = key("Bluetooth", false, new Do() { void go() { openSlot("phone"); } }); hold(bt, "phone");
        m.addView(bt, lp(200, 72, 0));
        o.addView(m, lp(MATCH, WRAP, 0));
        final Phone.Call c = Phone.call();
        callNow = sign(c);
        if (c != null) {
            LinearLayout b = box(false); b.setGravity(Gravity.CENTER_VERTICAL); b.setBackground(box(Look.panel(), Look.red(), 3)); b.setPadding(px(24), 0, px(14), 0);
            LinearLayout w = box(true);
            w.addView(text(Phone.label(c), 24, Look.dim(), false), lp(MATCH, WRAP, 0));
            w.addView(text(c.number.isEmpty() ? "Private number" : Phone.name(c.number), 38, Look.text(), true), gap(lp(MATCH, WRAP, 0), 0, 4));
            b.addView(w, lp(0, WRAP, 1));
            boolean in = Phone.ringing(c);
            if (in) b.addView(key("Answer", true, new Do() { void go() { Phone.answer(); } }), lp(200, 80, 0));
            b.addView(key(in ? "Decline" : "Hang up", !in, new Do() { void go() { Phone.end(c); } }), gap(lp(200, 80, 0), 12, 0));
            o.addView(b, gap(lp(MATCH, 108, 0), 0, 16));
        }
        View v = tab == 2 ? dial(c != null) : !Phone.allowed(this)
            ? ask("Allow calls and contacts", "This lets the screen show your recent calls and contacts.", "Allow", new Do() { void go() { callAccess(); } })
            : tab == 1 ? contacts() : recent();
        o.addView(v, gap(lp(MATCH, 0, 1), 0, 16));
        return o;
    }
    private void callAccess() {
        boolean asked = prefs(this).getBoolean("askedCalls", false), refused = true;
        for (String p : Phone.PERMS) if (shouldShowRequestPermissionRationale(p)) refused = false;
        prefs(this).edit().putBoolean("askedCalls", true).apply();
        // Android stops asking after "don't ask again"; its app page still has the switch.
        if (asked && refused) start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        else requestPermissions(Phone.PERMS, 2);
    }
    private static String sign(Phone.Call c) { return c == null ? "" : c.state + "/" + c.number; }
    private void call(String to) {
        if (to.isEmpty()) return;
        if (Phone.dial(to)) { h.removeCallbacks(tick); h.postDelayed(tick, 200); return; }
        if (Phone.device() == null) note("No phone connected", "Turn on Bluetooth on your phone, then tap Bluetooth here to connect it.");
        else note("The call didn't start", "Try again, or tap Bluetooth to use the unit's own phone page.");
    }
    private View empty(String a) {
        boolean on = Phone.device() != null;
        LinearLayout o = box(true); o.setGravity(Gravity.CENTER_VERTICAL);
        o.addView(text(!Phone.loaded ? "Reading your phone" : on ? a : "No phone connected", 52, Look.text(), true), lp(MATCH, WRAP, 0));
        TextView t = text(on ? "They can take a minute to arrive after your phone connects. Your phone may ask to share them." : "Tap Bluetooth to connect your phone.", 32, Look.dim(), false);
        t.setSingleLine(false); o.addView(t, gap(lp(900, WRAP, 0), 0, 14));
        return o;
    }
    private ListView list(final List<Phone.Entry> l, final boolean calls) {
        ListView v = new ListView(this); v.setDivider(new ColorDrawable(Look.line())); v.setDividerHeight(Math.max(1, px(1)));
        v.setSelector(new ColorDrawable(Look.line())); v.setVerticalScrollBarEnabled(false);
        v.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup p) {
                TextView a, b; LinearLayout r;
                if (old == null) {
                    r = box(false); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(px(12), 0, px(12), 0); r.setLayoutParams(new AbsListView.LayoutParams(MATCH, px(86)));
                    r.addView(text("", 36, Look.text(), true), lp(0, WRAP, 1)); r.addView(text("", 28, Look.dim(), false), gap(lp(WRAP, WRAP, 0), 16, 0));
                } else r = (LinearLayout) old;
                a = (TextView) r.getChildAt(0); b = (TextView) r.getChildAt(1);
                Phone.Entry e = l.get(i); boolean missed = calls && (e.type == 3 || e.type == 5);
                a.setText(e.name + (e.times > 1 ? " (" + e.times + ")" : "")); a.setTextColor(missed ? Look.red() : Look.text());
                b.setText(!calls ? e.number.equals(e.name) ? "" : e.number : (missed ? "Missed" : e.type == 2 ? "Outgoing" : "Incoming") + "   " + e.when);
                return r;
            }
        });
        v.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View x, int i, long id) { call(l.get(i).number); } });
        return v;
    }
    private View recent() { return Phone.recent.isEmpty() ? empty("No recent calls") : list(Phone.recent, true); }
    private View contacts() {
        final List<Phone.Entry> l = Phone.contacts;
        if (l.isEmpty()) return empty("No contacts yet");
        LinearLayout o = box(false), j = box(true);
        final ListView v = list(l, false); o.addView(v, lp(0, MATCH, 1));
        final String[] g = {"ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ"};
        for (int i = 0; i < 8; i += 2) {
            LinearLayout r = box(false);
            for (int k = i; k < i + 2; k++) { final char first = g[k].charAt(0);
                r.addView(key(g[k], false, new Do() { void go() {
                    for (int n = 0; n < l.size(); n++) { char c = Phone.letter(l.get(n).name); if (c >= first || c == '#') { v.setSelection(n); return; } }
                    v.setSelection(l.size() - 1); } }), gap(lp(0, MATCH, 1), k == i ? 0 : 12, 0)); }
            j.addView(r, gap(lp(MATCH, 0, 1), 0, i == 0 ? 0 : 12));
        }
        o.addView(j, gap(lp(300, MATCH, 0), 32, 0));
        return o;
    }
    private View dial(final boolean inCall) {
        LinearLayout o = box(false), l = box(true), k = box(true), b = box(false);
        l.setGravity(Gravity.CENTER_VERTICAL);
        typed = text("", 60, Look.text(), true); typed.setEllipsize(TextUtils.TruncateAt.START); l.addView(typed, lp(MATCH, WRAP, 0));
        final TextView who = text("", 32, Look.dim(), false); l.addView(who, gap(lp(MATCH, WRAP, 0), 0, 10));
        final Runnable show = new Runnable() { public void run() { typed.setText(number.isEmpty() ? inCall ? "Keypad" : "Dial a number" : number);
            String n = Phone.name(number); who.setText(n.equals(number) ? "" : n); } };
        show.run();
        TextView c = key("Call", true, new Do() { void go() {
            if (number.isEmpty()) { for (Phone.Entry e : Phone.recent) if (e.type == 2) { number = e.number; break; } show.run(); } else call(number); } });
        c.setEnabled(!inCall); c.setAlpha(inCall ? .4f : 1);
        b.addView(c, lp(0, 88, 1));
        TextView d = key("Delete", false, new Do() { void go() { if (!number.isEmpty()) number = number.substring(0, number.length() - 1); show.run(); } });
        d.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { number = ""; show.run(); return true; } });
        b.addView(d, gap(lp(0, 88, 1), 12, 0));
        l.addView(b, gap(lp(MATCH, WRAP, 0), 0, 28));
        String keys = "123456789*0#";
        for (int y = 0; y < 4; y++) { LinearLayout r = box(false);
            for (int x = 0; x < 3; x++) { final char n = keys.charAt(y * 3 + x);
                TextView t = key(String.valueOf(n), false, new Do() { void go() { if (number.length() < 20) number += n; if (inCall) Phone.tone(n); show.run(); } });
                t.setTextSize(0, 42 * u);
                if (n == '0') { t.setText("0 +"); t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { number += "+"; show.run(); return true; } }); }
                r.addView(t, gap(lp(0, MATCH, 1), x == 0 ? 0 : 12, 0)); }
            k.addView(r, gap(lp(MATCH, 0, 1), 0, y == 0 ? 0 : 12)); }
        o.addView(l, lp(0, MATCH, 1)); o.addView(k, gap(lp(0, MATCH, 1), 48, 0));
        return o;
    }

    private View tripPage() {
        LinearLayout o = box(true), c = box(false), l = box(true), r = box(true);
        speed = row(l, "Speed", "", 128); tAvg = row(l, "Average speed", "", 128); tMax = row(l, "Highest speed", "", 128);
        tDist = row(r, "Trip distance", "", 128); tTime = row(r, "Driving time", "", 128); tAlt = row(r, "Altitude", "", 128);
        c.addView(l, lp(0, WRAP, 1)); c.addView(r, gap(lp(0, WRAP, 1), 48, 0));
        o.addView(c, lp(MATCH, 0, 1));
        o.addView(key("Reset trip", false, new Do() { void go() { Trip.reset(Main.this); live(); } }), lp(360, 88, 0));
        return o;
    }
    private View gauges() {
        LinearLayout o = box(false), r = box(true); boolean k = metric();
        dial = new Dial(this, k ? 240 : 150, k ? 20 : 10, k ? 10 : 5, k ? "km/h" : "mph"); o.addView(dial, lp(0, MATCH, 6));
        r.setGravity(Gravity.CENTER_VERTICAL);
        tAvg = row(r, "Average speed", "", 116); tDist = row(r, "Trip distance", "", 116); tTime = row(r, "Driving time", "", 116); tAlt = row(r, "Altitude", "", 116);
        o.addView(r, gap(lp(0, MATCH, 5), 40, 0));
        return o;
    }

    private View apps() {
        final String[][] a = {{"auto", "Android Auto"}, {"maps", "Maps"}, {"youtube", "YouTube"}, {"files", "File manager"}, {"settings", "Unit settings"}, {"all", "All apps"}};
        LinearLayout o = box(true);
        for (int y = 0; y < 2; y++) {
            LinearLayout r = box(false);
            for (int x = 0; x < 3; x++) {
                final String[] s = a[y * 3 + x];
                TextView t = key(s[1], false, new Do() { void go() { if (s[0].equals("all")) show("all"); else openSlot(s[0]); } });
                t.setTextSize(0, 36 * u); if (!s[0].equals("all")) hold(t, s[0]);
                r.addView(t, gap(lp(0, MATCH, 1), x == 0 ? 0 : 14, 0));
            }
            o.addView(r, gap(lp(MATCH, 0, 1), 0, y == 0 ? 0 : 14));
        }
        o.addView(text("Hold a button to choose a different app for it.", 28, Look.dim(), false), gap(lp(MATCH, WRAP, 0), 0, 18));
        return o;
    }
    private void hold(View v, final String slot) {
        v.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { pick(slot); return true; } });
    }
    private void pick(final String slot) {
        final List<Apps.App> l = Apps.all(this);
        String[] n = new String[l.size()]; for (int i = 0; i < n.length; i++) n[i] = l.get(i).label;
        new AlertDialog.Builder(this).setTitle("Choose the app for this button").setItems(n, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) { prefs(Main.this).edit().putString("slot:" + slot, l.get(i).key()).apply(); }
        }).setNegativeButton("Cancel", null).show();
    }

    private View allApps() {
        LinearLayout o = box(true), f = box(false);
        final List<Apps.App> l = new ArrayList<Apps.App>();
        for (Apps.App a : Apps.all(this)) if (showHidden || !Apps.hidden(this, a)) l.add(a);
        GridView g = new GridView(this); g.setNumColumns(6); g.setVerticalSpacing(px(12)); g.setHorizontalSpacing(px(12));
        g.setSelector(box(Look.line(), Look.text(), 3));
        g.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                Apps.App a = l.get(i);
                if (a.icon == null) a.icon = a.info.loadIcon(getPackageManager());
                LinearLayout c = box(true); c.setGravity(Gravity.CENTER); c.setLayoutParams(new AbsListView.LayoutParams(MATCH, px(150)));
                ImageView im = new ImageView(Main.this); im.setImageDrawable(a.icon); im.setColorFilter(Look.amber()); c.addView(im, lp(80, 80, 0));
                TextView t = text(a.label, 24, Look.text(), false); t.setGravity(Gravity.CENTER); c.addView(t, gap(lp(MATCH, WRAP, 0), 0, 10));
                c.setAlpha(Apps.hidden(Main.this, a) ? .45f : 1);
                return c;
            }
        });
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View v, int i, long id) { Apps.open(Main.this, l.get(i)); } });
        g.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { public boolean onItemLongClick(AdapterView<?> p, View v, int i, long id) {
            Apps.App a = l.get(i); Apps.hide(Main.this, a, !Apps.hidden(Main.this, a)); draw(); return true; } });
        o.addView(g, lp(MATCH, 0, 1));
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.addView(text("Hold an app to hide it or bring it back.", 28, Look.dim(), false), lp(0, WRAP, 1));
        f.addView(key(showHidden ? "Leave out hidden" : "Show hidden", false, new Do() { void go() { showHidden = !showHidden; draw(); } }), lp(320, 80, 0));
        o.addView(f, gap(lp(MATCH, WRAP, 0), 0, 12));
        return o;
    }

    private View settings() {
        LinearLayout o = box(true);
        final int m = prefs(this).getInt("night", 0), d = prefs(this).getInt("dim", 10);
        LinearLayout r = setting(o, "Night colours");
        String[] n = {"Sunset", "Always", "Never"};
        for (int i = 0; i < 3; i++) { final int v = i; r.addView(key(n[i], m == i, new Do() { void go() { put("night", v); night(); draw(); } }), gap(lp(180, 72, 0), 12, 0)); }
        r = setting(o, "Night dimming");
        r.addView(key("−", false, new Do() { void go() { put("dim", Math.max(0, d - 10)); draw(); } }), lp(120, 72, 0));
        TextView t = text(d + "%", 38, Look.text(), true); t.setGravity(Gravity.CENTER); r.addView(t, lp(140, 72, 0));
        r.addView(key("+", false, new Do() { void go() { put("dim", Math.min(70, d + 10)); draw(); } }), lp(120, 72, 0));
        r = setting(o, "Speed units");
        r.addView(key("km/h", metric(), new Do() { void go() { put("mph", 0); draw(); } }), lp(180, 72, 0));
        r.addView(key("mph", !metric(), new Do() { void go() { put("mph", 1); draw(); } }), gap(lp(180, 72, 0), 12, 0));
        r = setting(o, "Spotify access");
        r.addView(key(Media.allowed(this) ? "Allowed" : "Allow", !Media.allowed(this), new Do() { void go() { access(); } }), lp(372, 72, 0));
        r = setting(o, "Home screen");
        r.addView(key("Choose home screen", false, new Do() { void go() {
            if (!start(new Intent(Settings.ACTION_HOME_SETTINGS))) note("Home screen", "This unit has no home screen page. Uninstall E46 to get the original one back."); } }), lp(372, 72, 0));
        return o;
    }

    // ---- actions ----
    private void put(String k, int v) { prefs(this).edit().putInt(k, v).apply(); }
    private boolean metric() { return prefs(this).getInt("mph", 0) == 0; }
    private boolean installed(String p) { try { getPackageManager().getPackageInfo(p, 0); return true; } catch (PackageManager.NameNotFoundException e) { return false; } }
    private boolean start(Intent i) { try { startActivity(i); return true; } catch (RuntimeException e) { return false; } }
    private boolean view(String uri, String pkg) { return start(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    private void note(String t, String m) { new AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK", null).show(); }
    private void access() {
        if (!start(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
            note("Allow it from a computer", "This unit has no page for it. Run: adb shell cmd notification allow_listener car.e46.home/car.e46.home.Media");
    }
    private void openSpotify() { Intent i = getPackageManager().getLaunchIntentForPackage(Media.SPOTIFY); if (i != null) start(i); }
    private void control(int what) {
        MediaController m = Media.spotify(this);
        if (m == null) { if (!Media.wake(this)) openSpotify(); return; }
        MediaController.TransportControls t = m.getTransportControls();
        if (what < 0) t.skipToPrevious(); else if (what > 0) t.skipToNext(); else if (Media.playing(m)) t.pause(); else t.play();
    }
    private void playUri(String uri) {
        MediaController m = Media.spotify(this);
        PlaybackState p = m == null ? null : m.getPlaybackState();
        if (p != null && (p.getActions() & PlaybackState.ACTION_PLAY_FROM_URI) != 0) m.getTransportControls().playFromUri(Uri.parse(uri), null);
        else if (!view(uri, Media.SPOTIFY)) openSpotify();
    }

    /** A playlist shared from Spotify becomes a button. */
    private boolean shared(Intent i) {
        if (i == null || !Intent.ACTION_SEND.equals(i.getAction())) return false;
        String s = i.getStringExtra(Intent.EXTRA_TEXT); final String uri = Links.parse(s);
        i.setAction(Intent.ACTION_MAIN); page = "spotify"; if (w0 > 0) draw();
        if (uri == null) { note("No Spotify link found", "Share a playlist, album or artist from the Spotify app."); return true; }
        int free = 3; for (int k = 3; k >= 0; k--) if (!prefs(this).contains("pl" + k)) free = k;
        final int at = free;
        final EditText e = new EditText(this); e.setSingleLine(true); e.setHint("Name on the button");
        String sub = i.getStringExtra(Intent.EXTRA_SUBJECT); if (sub != null) e.setText(sub);
        new AlertDialog.Builder(this).setTitle(prefs(this).contains("pl" + at) ? "Replace the last playlist button" : "Add playlist button").setView(e)
            .setNegativeButton("Cancel", null).setPositiveButton("Save", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                String n = e.getText().toString().trim();
                prefs(Main.this).edit().putString("pl" + at, uri).putString("pn" + at, n.isEmpty() ? "Playlist " + (at + 1) : n).apply(); draw(); } }).show();
        return true;
    }

    // ---- live values ----
    private static String mmss(long ms) { long s = ms / 1000; return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    private String spd(float kmh, boolean ok) { return ok ? Math.round(metric() ? kmh : kmh * .6214f) + (metric() ? " km/h" : " mph") : "– –"; }
    private static void put(TextView t, String s) { if (t != null && !s.contentEquals(t.getText())) t.setText(s); }
    private void live() {
        if (clock == null) return;
        Date now = new Date();
        String c = new SimpleDateFormat("HH:mm", Locale.UK).format(now);
        put(clock, c); put(bigClock, c); put(date, new SimpleDateFormat("EEEE d MMMM", Locale.UK).format(now));
        boolean fix = Trip.fix();
        put(speed, spd(Trip.kmh(), fix)); put(tAvg, spd(Trip.avg(), Trip.moving > 1000)); put(tMax, spd(Trip.max, Trip.max > 0));
        put(tDist, String.format(Locale.UK, metric() ? "%.1f km" : "%.1f mi", Trip.dist / (metric() ? 1000 : 1609.34f)));
        long min = Trip.moving / 60000; put(tTime, min / 60 + " h " + min % 60 + " min");
        put(tAlt, fix && Trip.last.hasAltitude() ? Math.round(Trip.last.getAltitude()) + " m" : "– –");
        if (dial != null) dial.set(metric() ? Trip.kmh() : Trip.kmh() * .6214f, fix);
        Phone.Call pc = Phone.call();
        if (!sign(pc).equals(callNow)) { callNow = sign(pc); if (page.equals("phone")) { draw(); return; } }
        put(footR, pc != null ? Phone.label(pc) + ": " + (pc.number.isEmpty() ? "Private number" : Phone.name(pc.number)) : fix ? "" : "Waiting for GPS");
        MediaController m = Media.spotify(this);
        String t = Media.text(m, MediaMetadata.METADATA_KEY_TITLE), a = Media.text(m, MediaMetadata.METADATA_KEY_ARTIST);
        boolean on = Media.playing(m);
        put(foot, t.isEmpty() ? "" : t + (on ? "" : " (paused)"));
        if (title == null) return;
        put(title, t.isEmpty() ? "Nothing playing" : t); put(artist, t.isEmpty() ? "Press Play or pick a playlist" : a); put(play, on ? "Pause" : "Play");
        MediaMetadata d = m == null ? null : m.getMetadata();
        long total = d == null ? 0 : d.getLong(MediaMetadata.METADATA_KEY_DURATION), at = total > 0 ? Math.min(total, Media.position(m)) : 0;
        put(pos, mmss(at)); put(len, mmss(total)); bar.setProgress(total > 0 ? (int) (at * 1000 / total) : 0);
        Bitmap b = d == null ? null : d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null && d != null) b = d.getBitmap(MediaMetadata.METADATA_KEY_ART);
        cover.set(b);
    }
}
