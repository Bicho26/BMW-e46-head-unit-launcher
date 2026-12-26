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

    static class Tab { final String id, name; final int icon; Tab(String i, String n, int r) { id = i; name = n; icon = r; } }
    static final Tab[] TABS = {new Tab("home", "Home", R.drawable.i_home), new Tab("spotify", "Spotify", R.drawable.i_music_note), new Tab("phone", "Phone", R.drawable.i_call),
        new Tab("drive", "Drive", R.drawable.i_speed), new Tab("apps", "Apps", R.drawable.i_apps), new Tab("set", "Settings", R.drawable.i_settings)};
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout frame, root;
    private Welcome over;
    private Glow glow;
    private TextView clock, date, song, pill;
    private TextView title, artist, pos, len, speed, tDist, tAvg, tMax, tTime, tAlt;
    private ImageView play;
    private Seek bar;
    private Cover cover;
    private Dial dial;
    private float u = 1;
    private String page = "home", drawn = "";
    private boolean showHidden;
    private int phoneTab, w0, h0;
    private String number = "", callNow = "";
    private TextView typed;

    abstract class Do implements View.OnClickListener {
        abstract void go();
        public void onClick(View v) { go(); }
    }
    private Do to(final String p) { return new Do() { void go() { show(p); } }; }

    private Typeface face(int weight) { return new Typeface.Builder(getAssets(), "Figtree.ttf").setFontVariationSettings("'wght' " + weight).build(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            Typeface f = face(500), d = face(650);
            if (f != null && d != null) { font = f; bold = d; }
        } catch (RuntimeException e) { /* the system font still works */ }
        Trip.load(this);
        if (b != null) page = b.getString("page", "home");
        Wake.start(this);
        frame = new FrameLayout(this); root = new FrameLayout(this);
        frame.addView(root, new FrameLayout.LayoutParams(MATCH, MATCH));
        setContentView(frame);
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int bt, int a, int c, int d, int e) {
                if (r - l == w0 && bt - t == h0) return;
                w0 = r - l; h0 = bt - t;
                u = Math.max(.3f, Math.min(w0 / 1280f, h0 / 720f));
                h.post(new Runnable() { public void run() { draw(); } });
            }
        });
        night();
        Phone.changed = new Runnable() { public void run() { if ((page.equals("phone") || page.equals("home")) && w0 > 0) draw(); } };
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
        super.onResume(); full(); Wake.shown = this;
        if (Wake.welcome) { Wake.welcome = false; if (Wake.on(this)) greet(); else curtain(false); }
        // The unit's fast sleep can stop this app; ask Android to connect the media access again.
        if (Media.allowed(this)) try { NotificationListenerService.requestRebind(Media.me(this)); } catch (RuntimeException e) { }
        trip(); Phone.start(this); night(); if (w0 > 0) draw();
        h.removeCallbacks(tick); h.post(tick);
    }
    @Override protected void onPause() { super.onPause(); Wake.shown = null; h.removeCallbacks(tick); Trip.save(this); }
    @Override public void onWindowFocusChanged(boolean f) { if (f) full(); }
    @Override public void onBackPressed() { if (!page.equals("home")) show("home"); }
    // ---- start-up ----
    private void lift() { if (over != null) { frame.removeView(over); over = null; } }
    /** Black cover while the unit sleeps, so the old page doesn't flash when it wakes. */
    void curtain(boolean on) {
        lift(); if (!on) return;
        over = new Welcome(this, new Runnable() { public void run() { lift(); } });
        frame.addView(over, new FrameLayout.LayoutParams(MATCH, MATCH));
    }
    void greet() { curtain(true); over.play(); }
    private void picture(final Uri u) {
        new Thread("welcome") { public void run() { final boolean ok = Welcome.save(getApplicationContext(), u);
            h.post(new Runnable() { public void run() { if (isDestroyed()) return; if (w0 > 0) draw(); if (ok) greet(); else note("That picture didn't open", "Choose a PNG or JPG file."); } }); } }.start();
    }
    @Override protected void onActivityResult(int q, int r, Intent d) { if (q == 7 && r == RESULT_OK && d != null && d.getData() != null) picture(d.getData()); }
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
        if (p.equals("phone")) { phoneTab = 0; number = ""; Phone.start(this); }
        page = p; draw();
    }
    private void openSlot(String s) { if (!Apps.open(this, Apps.find(this, s))) pick(s); }

    // ---- building blocks ----
    private int px(float v) { return Math.round(v * u); }
    private LinearLayout.LayoutParams lp(float w, float hh, float weight) {
        return new LinearLayout.LayoutParams(w < 0 ? (int) w : px(w), hh < 0 ? (int) hh : px(hh), weight);
    }
    private LinearLayout.LayoutParams gap(LinearLayout.LayoutParams p, float l, float t) { p.leftMargin = px(l); p.topMargin = px(t); return p; }
    private LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout line() { LinearLayout l = new LinearLayout(this); l.setBaselineAligned(false); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private View space() { return new View(this); }
    private TextView text(String s, float size, int col, boolean b) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(0, size * u); t.setTextColor(col); t.setTypeface(b ? bold : font); t.setIncludeFontPadding(false);
        t.setFontFeatureSettings("tnum"); t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private ImageView icon(int res, float size, int col) {
        ImageView i = new ImageView(this); i.setImageResource(res); i.setImageTintList(ColorStateList.valueOf(col)); i.setLayoutParams(lp(size, size, 0)); return i;
    }
    private GradientDrawable shape(int fill, float round) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(round * u); return g; }
    /** Makes a view a button: a surface, a ripple, and a bright edge when the steering wheel or a knob selects it. */
    private <V extends View> V button(V v, int fill, float round, View.OnClickListener c) {
        GradientDrawable f = shape(fill, round); f.setStroke(Math.max(2, px(4)), Look.text());
        StateListDrawable s = new StateListDrawable(); s.addState(new int[]{android.R.attr.state_focused}, f); s.addState(new int[]{}, shape(fill, round));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), s, shape(-1, round)));
        v.setFocusable(true); v.setOnClickListener(c); return v;
    }
    private TextView key(String s, boolean on, View.OnClickListener c) {
        TextView t = text(s, 26, on ? Look.INK : Look.text(), true); t.setGravity(Gravity.CENTER); t.setPadding(px(22), 0, px(22), 0);
        return button(t, on ? Look.accent() : Look.raised(), 26, c);
    }
    private ImageView round(int res, String name, float size, boolean on, View.OnClickListener c) {
        ImageView i = icon(res, size, on ? Look.INK : Look.text()); i.setContentDescription(name); int p = px(size * .25f); i.setPadding(p, p, p, p);
        return button(i, on ? Look.accent() : Look.raised(), size / 2, c);
    }
    private LinearLayout card(boolean vertical, float pad) {
        LinearLayout l = vertical ? col() : line(); l.setBackground(shape(Look.card(), 32)); l.setPadding(px(pad), px(pad), px(pad), px(pad)); return l;
    }
    private View badge(int res, int fill, int col, float size) {
        ImageView i = icon(res, size, col); int p = px(size * .24f); i.setPadding(p, p, p, p); i.setBackground(shape(fill, size / 2)); return i;
    }

    // ---- frame ----
    private void draw() {
        if (w0 == 0) return;
        clock = date = song = pill = title = artist = pos = len = typed = speed = tDist = tAvg = tMax = tTime = tAlt = null; play = null; bar = null; cover = null; dial = null;
        root.removeAllViews();
        glow = new Glow(); root.setBackground(glow);
        LinearLayout all = line(), rail = col(), main = col();
        rail.setPadding(px(12), px(16), 0, px(16));
        for (Tab x : TABS) {
            boolean on = x.id.equals(page);
            LinearLayout b = col(); b.setGravity(Gravity.CENTER); b.setContentDescription(x.name);
            FrameLayout f = new FrameLayout(this); f.setBackground(on ? shape(Look.accent(), 26) : null);
            f.addView(icon(x.icon, 36, on ? Look.INK : Look.dim()), new FrameLayout.LayoutParams(px(36), px(36), Gravity.CENTER));
            b.addView(f, lp(76, 52, 0));
            TextView n = text(x.name, 19, on ? Look.text() : Look.dim(), on); n.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); b.addView(n, gap(lp(WRAP, WRAP, 0), 0, 7));
            rail.addView(button(b, 0, 24, to(x.id)), lp(104, 0, 1));
        }
        all.addView(rail, lp(WRAP, MATCH, 0));
        main.setPadding(px(20), 0, px(28), px(24));
        LinearLayout top = line(); boolean home = page.equals("home");
        if (home) {
            clock = text("", 76, Look.text(), true); top.addView(clock, lp(WRAP, WRAP, 0));
            date = text("", 28, Look.dim(), false); top.addView(date, gap(lp(0, WRAP, 1), 28, 10));
        } else {
            String n = ""; for (Tab x : TABS) if (x.id.equals(page)) n = x.name;
            top.addView(text(n, 40, Look.text(), true), lp(WRAP, WRAP, 0));
            song = text("", 24, Look.dim(), false); song.setOnClickListener(to("spotify"));
            if (page.equals("spotify")) song = null; else top.addView(song, gap(lp(0, MATCH, 1), 32, 0));
            if (song == null) top.addView(space(), lp(0, 1, 1));
        }
        pill = text("", 24, Look.INK, true); pill.setPadding(px(24), 0, px(24), 0); button(pill, Look.accent(), 26, to("phone")); pill.setMaxWidth(px(420)); pill.setVisibility(View.GONE);
        top.addView(pill, gap(lp(WRAP, 52, 0), 20, 0));
        if (!home) { clock = text("", 34, Look.text(), true); top.addView(clock, gap(lp(WRAP, WRAP, 0), 28, 0)); }
        main.addView(top, lp(MATCH, home ? 116 : 92, 0));
        View v = page.equals("spotify") ? spotify() : page.equals("phone") ? phone() : page.equals("drive") ? drive() : page.equals("apps") ? apps() : page.equals("set") ? settings() : home();
        main.addView(v, lp(MATCH, 0, 1));
        all.addView(main, lp(0, MATCH, 1));
        root.addView(all, new FrameLayout.LayoutParams(MATCH, MATCH));
        View shade = new View(this); shade.setBackgroundColor(Look.night ? Color.argb(prefs(this).getInt("dim", 0) * 255 / 100, 0, 0, 0) : 0);
        root.addView(shade, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (!drawn.equals(page)) { drawn = page; v.setAlpha(0); v.setTranslationY(px(18)); v.animate().alpha(1).translationY(0).setDuration(180); }
        live();
    }

    // ---- home ----
    private View home() {
        LinearLayout o = line(), l = card(true, 24), r = col(), p = card(false, 26), q = line();
        dial = new Dial(this, metric() ? 240 : 150, 0, metric() ? "km/h" : "mph", false); l.addView(dial, lp(MATCH, 0, 1));
        LinearLayout s = line();
        tDist = stat(s, "Trip", 0); tTime = stat(s, "Driving", 1);
        l.addView(s, gap(lp(MATCH, WRAP, 0), 0, 12));
        button(l, Look.card(), 32, to("drive")); l.setPadding(px(24), px(24), px(24), px(24));
        o.addView(l, lp(400, MATCH, 0));

        cover = new Cover(this, 24 * u); p.addView(cover, lp(236, 236, 0));
        LinearLayout c = col(), k = line();
        title = text("", 40, Look.text(), true); c.addView(title, lp(MATCH, WRAP, 0));
        artist = text("", 26, Look.dim(), false); c.addView(artist, gap(lp(MATCH, WRAP, 0), 0, 10));
        bar = new Seek(this, null); c.addView(bar, gap(lp(MATCH, 8, 0), 0, 26));
        k.addView(round(R.drawable.i_skip_previous, "Previous", 76, false, new Do() { void go() { control(-1); } }));
        play = round(R.drawable.i_play_arrow, "Play", 88, true, new Do() { void go() { control(0); } }); k.addView(play, gap(lp(88, 88, 0), 20, 0));
        k.addView(round(R.drawable.i_skip_next, "Next", 76, false, new Do() { void go() { control(1); } }), gap(lp(76, 76, 0), 20, 0));
        c.addView(k, gap(lp(WRAP, WRAP, 0), 0, 26));
        p.addView(c, gap(lp(0, WRAP, 1), 32, 0));
        button(p, Look.card(), 32, to("spotify")); p.setPadding(px(26), px(20), px(32), px(20));
        r.addView(p, lp(MATCH, 0, 13));

        Phone.Entry e = Phone.recent.isEmpty() ? null : Phone.recent.get(0);
        q.addView(slot("auto", "Android Auto", "", R.drawable.i_directions_car, true), lp(0, MATCH, 1));
        q.addView(slot("maps", "Maps", mapsApp(), R.drawable.i_map, false), gap(lp(0, MATCH, 1), 16, 0));
        boolean missed = e != null && (e.type == 3 || e.type == 5);
        q.addView(tile(e == null ? "Calls" : e.name, e == null ? "" : (missed ? "Missed " : "Last call ") + e.when, missed ? R.drawable.i_call_missed : R.drawable.i_call, false, to("phone")), gap(lp(0, MATCH, 1), 16, 0));
        r.addView(q, gap(lp(MATCH, 0, 9), 0, 16));
        o.addView(r, gap(lp(0, MATCH, 1), 16, 0));
        return o;
    }
    /** The app behind the Maps button, shown under its name. */
    private String mapsApp() { return prefs(this).contains("slot:maps") && Apps.find(this, "maps") != null ? Apps.find(this, "maps").label : "Via Android Auto"; }
    private TextView stat(LinearLayout to, String name, int i) {
        LinearLayout b = col(); b.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView v = text("", 30, Look.text(), true); b.addView(v, lp(WRAP, WRAP, 0)); b.addView(text(name, 21, Look.dim(), false), gap(lp(WRAP, WRAP, 0), 0, 6));
        to.addView(b, lp(0, WRAP, 1)); return v;
    }
    private LinearLayout tile(String a, String b, int res, boolean on, View.OnClickListener c) {
        LinearLayout t = col(); t.setPadding(px(24), px(22), px(20), px(22));
        t.addView(badge(res, on ? Look.accent() : Look.soft(), on ? Look.INK : Look.accent(), 68)); t.addView(space(), lp(1, 0, 1));
        t.addView(text(a, 28, Look.text(), true), lp(MATCH, WRAP, 0));
        if (!b.isEmpty()) t.addView(text(b, 21, Look.dim(), false), gap(lp(MATCH, WRAP, 0), 0, 6));
        int[] p = {t.getPaddingLeft(), t.getPaddingTop(), t.getPaddingRight(), t.getPaddingBottom()};
        button(t, on ? Look.soft() : Look.card(), 32, c); t.setPadding(p[0], p[1], p[2], p[3]);
        return t;
    }
    private View slot(final String s, String a, String b, int res, boolean on) {
        View t = tile(a, b, res, on, new Do() { void go() { openSlot(s); } }); hold(t, s); return t;
    }

    // ---- Spotify ----
    private View spotify() {
        if (!installed(Media.SPOTIFY)) return ask(R.drawable.i_music_note, "Spotify isn't installed yet", "Install it from the Play Store, open it once and log in.", "Play Store",
            new Do() { void go() { view("market://details?id=" + Media.SPOTIFY, null); } });
        if (!Media.allowed(this)) return ask(R.drawable.i_music_note, "Allow access to Spotify", "Turn on E46 in the next list. This lets the screen show and control the music.", "Allow access",
            new Do() { void go() { access(); } });
        LinearLayout o = col(), m = line(), c = col(), n = line(), k = line(), q = line();
        cover = new Cover(this, 32 * u); m.addView(cover, lp(420, 420, 0));
        cover.setOnClickListener(new Do() { void go() { openSpotify(); } });
        title = text("", 52, Look.text(), true); title.setSingleLine(false); title.setMaxLines(2); c.addView(title, lp(MATCH, WRAP, 0));
        artist = text("", 32, Look.dim(), false); c.addView(artist, gap(lp(MATCH, WRAP, 0), 0, 12));
        bar = new Seek(this, new Seek.To() { public void to(float part) {
            MediaController x = Media.spotify(Main.this); MediaMetadata d = x == null ? null : x.getMetadata();
            if (d != null) x.getTransportControls().seekTo((long) (part * d.getLong(MediaMetadata.METADATA_KEY_DURATION))); } });
        LinearLayout.LayoutParams bp = gap(lp(MATCH, 48, 0), -24, 26); bp.rightMargin = px(-24); c.addView(bar, bp);
        pos = text("", 22, Look.dim(), false); len = text("", 22, Look.dim(), false);
        n.addView(pos, lp(0, WRAP, 1)); n.addView(len, lp(WRAP, WRAP, 0)); c.addView(n, lp(MATCH, WRAP, 0));
        k.addView(round(R.drawable.i_skip_previous, "Previous", 92, false, new Do() { void go() { control(-1); } }), lp(92, 92, 0));
        play = round(R.drawable.i_play_arrow, "Play", 112, true, new Do() { void go() { control(0); } }); k.addView(play, gap(lp(112, 112, 0), 24, 0));
        k.addView(round(R.drawable.i_skip_next, "Next", 92, false, new Do() { void go() { control(1); } }), gap(lp(92, 92, 0), 24, 0));
        k.addView(space(), lp(0, 1, 1));
        k.addView(round(R.drawable.i_open_in_new, "Open Spotify", 76, false, new Do() { void go() { openSpotify(); } }), lp(76, 76, 0));
        c.addView(k, gap(lp(MATCH, WRAP, 0), 0, 22));
        m.addView(c, gap(lp(0, WRAP, 1), 48, 0));
        o.addView(m, lp(MATCH, 0, 1));
        for (int i = 0; i < 4; i++) {
            final int at = i; final String uri = prefs(this).getString("pl" + i, null), name = prefs(this).getString("pn" + i, "");
            LinearLayout b = line(); b.addView(icon(uri == null ? R.drawable.i_add : R.drawable.i_queue_music, 34, uri == null ? Look.dim() : Look.accent()));
            b.addView(text(uri == null ? "Add playlist" : name, 26, uri == null ? Look.dim() : Look.text(), true), gap(lp(0, WRAP, 1), 14, 0));
            button(b, Look.card(), 28, new Do() { void go() {
                if (uri == null) note("Add a playlist", "In Spotify, open a playlist, tap Share, then More, and choose E46."); else playUri(uri); } });
            b.setPadding(px(22), 0, px(16), 0);
            if (uri != null) b.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) {
                new AlertDialog.Builder(Main.this).setTitle("Remove " + name + "?").setNegativeButton("Keep", null)
                    .setPositiveButton("Remove", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                        prefs(Main.this).edit().remove("pl" + at).remove("pn" + at).apply(); draw(); } }).show();
                return true; } });
            q.addView(b, gap(lp(0, 92, 1), i == 0 ? 0 : 14, 0));
        }
        o.addView(q, gap(lp(MATCH, WRAP, 0), 0, 24));
        return o;
    }
    private View ask(int res, String a, String b, String button, View.OnClickListener c) {
        LinearLayout o = card(true, 40); o.setGravity(Gravity.CENTER);
        o.addView(badge(res, Look.soft(), Look.accent(), 120));
        o.addView(text(a, 44, Look.text(), true), gap(lp(WRAP, WRAP, 0), 0, 28));
        TextView t = text(b, 27, Look.dim(), false); t.setSingleLine(false); t.setMaxWidth(px(760)); t.setGravity(Gravity.CENTER); o.addView(t, gap(lp(WRAP, WRAP, 0), 0, 14));
        if (button != null) o.addView(key(button, true, c), gap(lp(300, 84, 0), 0, 34));
        return o;
    }

    // ---- telephone ----
    private View phone() {
        LinearLayout o = col(), m = line(), g = line();
        g.setBackground(shape(Look.card(), 34)); g.setPadding(px(6), px(6), px(6), px(6));
        String[] n = {"Recent", "Contacts", "Dial"};
        for (int i = 0; i < 3; i++) { final int v = i; boolean on = phoneTab == i;
            TextView t = text(n[i], 26, on ? Look.INK : Look.text(), true); t.setGravity(Gravity.CENTER);
            g.addView(button(t, on ? Look.accent() : 0, 28, new Do() { void go() { phoneTab = v; draw(); } }), lp(190, 60, 0)); }
        m.addView(g, lp(WRAP, WRAP, 0)); m.addView(space(), lp(0, 1, 1));
        ImageView bt = round(R.drawable.i_bluetooth, "Bluetooth", 72, false, new Do() { void go() { openSlot("phone"); } }); hold(bt, "phone"); m.addView(bt);
        o.addView(m, lp(MATCH, WRAP, 0));
        final Phone.Call c = Phone.call();
        callNow = sign(c);
        if (c != null) {
            boolean in = Phone.ringing(c); String who = c.number.isEmpty() ? "Private number" : Phone.name(c.number);
            LinearLayout b = card(false, 14), w = col(); b.setBackground(shape(Look.soft(), 32)); b.setPadding(px(20), px(12), px(20), px(12));
            TextView av = avatar(who, 76); av.setBackground(shape(Look.accent(), 38)); av.setTextColor(Look.INK); b.addView(av); w.addView(text(who, 34, Look.text(), true), lp(MATCH, WRAP, 0));
            w.addView(text(Phone.label(c), 23, Look.accent(), true), gap(lp(MATCH, WRAP, 0), 0, 6));
            b.addView(w, gap(lp(0, WRAP, 1), 20, 0));
            if (in) b.addView(round(R.drawable.i_call, "Answer", 80, true, new Do() { void go() { Phone.answer(); } }), lp(80, 80, 0));
            ImageView x = round(R.drawable.i_call_end, in ? "Decline" : "Hang up", 80, false, null);
            button(x, Look.RED, 40, new Do() { void go() { Phone.end(c); } }); x.setImageTintList(ColorStateList.valueOf(-1)); b.addView(x, gap(lp(80, 80, 0), 20, 0));
            o.addView(b, gap(lp(MATCH, WRAP, 0), 0, 14));
        }
        View v = phoneTab == 2 ? dial(c != null) : !Phone.allowed(this)
            ? ask(R.drawable.i_call, "Allow calls and contacts", "This lets the screen show your recent calls and contacts.", "Allow", new Do() { void go() { callAccess(); } })
            : phoneTab == 1 ? contacts() : Phone.recent.isEmpty() ? empty("No recent calls") : list(Phone.recent, true);
        o.addView(v, gap(lp(MATCH, 0, 1), 0, 16));
        return o;
    }
    private TextView avatar(String name, float size) {
        TextView t = text(initial(name), size * .42f, Look.accent(), true); t.setGravity(Gravity.CENTER); t.setBackground(shape(Look.night ? 0xFF3A1C0D : 0xFF47260F, size / 2)); t.setLayoutParams(lp(size, size, 0)); return t;
    }
    private static String initial(String n) { return n.isEmpty() || !Character.isLetter(n.charAt(0)) ? "#" : n.substring(0, 1).toUpperCase(); }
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
        return ask(on ? R.drawable.i_call : R.drawable.i_bluetooth, !Phone.loaded ? "Reading your phone" : on ? a : "No phone connected",
            on ? "They can take a minute to arrive after your phone connects. Your phone may ask to share them." : "Connect your phone to see your calls and contacts here.",
            on ? null : "Connect phone", new Do() { void go() { openSlot("phone"); } });
    }
    private ListView list(final List<Phone.Entry> l, final boolean calls) {
        ListView v = new ListView(this); v.setDivider(null); v.setBackground(shape(Look.card(), 32)); v.setClipToOutline(true);
        v.setPadding(px(12), px(10), px(12), px(10)); v.setClipToPadding(false); v.setVerticalScrollBarEnabled(false);
        v.setSelector(shape(Look.raised(), 24));
        v.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup p) {
                LinearLayout r;
                if (old == null) {
                    r = line(); r.setPadding(px(14), 0, px(18), 0); r.setLayoutParams(new AbsListView.LayoutParams(MATCH, px(88)));
                    r.addView(avatar("", 60)); r.addView(text("", 30, Look.text(), true), gap(lp(0, WRAP, 1), 20, 0));
                    r.addView(icon(R.drawable.i_call_made, 28, Look.dim())); r.addView(text("", 24, Look.dim(), false), gap(lp(WRAP, WRAP, 0), 10, 0));
                } else r = (LinearLayout) old;
                Phone.Entry e = l.get(i); boolean missed = calls && (e.type == 3 || e.type == 5);
                ((TextView) r.getChildAt(0)).setText(initial(e.name));
                TextView a = (TextView) r.getChildAt(1), b = (TextView) r.getChildAt(3); ImageView d = (ImageView) r.getChildAt(2);
                a.setText(e.name + (e.times > 1 ? " (" + e.times + ")" : "")); a.setTextColor(missed ? Look.accent() : Look.text());
                d.setVisibility(calls ? View.VISIBLE : View.GONE); d.setImageResource(missed ? R.drawable.i_call_missed : e.type == 2 ? R.drawable.i_call_made : R.drawable.i_call_received);
                d.setContentDescription(missed ? "Missed" : e.type == 2 ? "Outgoing" : "Incoming"); d.setImageTintList(ColorStateList.valueOf(missed ? Look.accent() : Look.dim()));
                b.setText(calls ? e.when : e.number.equals(e.name) ? "" : e.number);
                return r;
            }
        });
        v.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View x, int i, long id) { call(l.get(i).number); } });
        return v;
    }
    private View contacts() {
        final List<Phone.Entry> l = Phone.contacts;
        if (l.isEmpty()) return empty("No contacts yet");
        LinearLayout o = line(), j = col();
        final ListView v = list(l, false); o.addView(v, lp(0, MATCH, 1));
        final String[] g = {"ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ"};
        for (int i = 0; i < 8; i += 2) {
            LinearLayout r = line();
            for (int k = i; k < i + 2; k++) { final char first = g[k].charAt(0);
                r.addView(key(g[k], false, new Do() { void go() {
                    for (int n = 0; n < l.size(); n++) { char c = Phone.letter(l.get(n).name); if (c >= first || c == '#') { v.setSelection(n); return; } }
                    v.setSelection(l.size() - 1); } }), gap(lp(0, MATCH, 1), k == i ? 0 : 12, 0)); }
            j.addView(r, gap(lp(MATCH, 0, 1), 0, i == 0 ? 0 : 12));
        }
        o.addView(j, gap(lp(290, MATCH, 0), 16, 0));
        return o;
    }
    private View dial(final boolean inCall) {
        LinearLayout o = line(), l = card(true, 36), k = col(), b = line();
        l.setGravity(Gravity.CENTER);
        typed = text("", 54, Look.text(), true); typed.setEllipsize(TextUtils.TruncateAt.START); typed.setGravity(Gravity.CENTER); l.addView(typed, lp(MATCH, WRAP, 0));
        final TextView who = text("", 28, Look.accent(), true); who.setGravity(Gravity.CENTER); l.addView(who, gap(lp(MATCH, 36, 0), 0, 10));
        final Runnable show = new Runnable() { public void run() { typed.setText(number.isEmpty() ? inCall ? "Keypad" : "Enter a number" : number); typed.setTextColor(number.isEmpty() ? Look.dim() : Look.text());
            String n = Phone.name(number); who.setText(n.equals(number) ? "" : n); } };
        show.run();
        if (!inCall) b.addView(round(R.drawable.i_call, "Call", 104, true, new Do() { void go() {
            if (number.isEmpty()) { for (Phone.Entry e : Phone.recent) if (e.type == 2) { number = e.number; break; } show.run(); } else call(number); } }), lp(104, 104, 0));
        ImageView d = round(R.drawable.i_backspace, "Delete", 84, false, new Do() { void go() { if (!number.isEmpty()) number = number.substring(0, number.length() - 1); show.run(); } });
        d.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { number = ""; show.run(); return true; } });
        b.addView(d, gap(lp(84, 84, 0), inCall ? 0 : 24, 0));
        l.addView(b, gap(lp(WRAP, WRAP, 0), 0, inCall ? 8 : 30));
        String keys = "123456789*0#";
        for (int y = 0; y < 4; y++) { LinearLayout r = line();
            for (int x = 0; x < 3; x++) { final char n = keys.charAt(y * 3 + x);
                TextView t = key(n == '0' ? "0 +" : String.valueOf(n), false, new Do() { void go() { if (number.length() < 20) number += n; if (inCall) Phone.tone(n); show.run(); } });
                t.setTextSize(0, 40 * u); button(t, Look.card(), 28, null); final View.OnClickListener c = new Do() { void go() { if (number.length() < 20) number += n; if (inCall) Phone.tone(n); show.run(); } }; t.setOnClickListener(c);
                if (n == '0') t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { number += "+"; show.run(); return true; } });
                r.addView(t, gap(lp(0, MATCH, 1), x == 0 ? 0 : 12, 0)); }
            k.addView(r, gap(lp(MATCH, 0, 1), 0, y == 0 ? 0 : 12)); }
        o.addView(l, lp(0, MATCH, 1)); o.addView(k, gap(lp(0, MATCH, 1), 16, 0));
        return o;
    }

    // ---- drive ----
    private View drive() {
        LinearLayout o = line(), a = card(true, 20), r = col(); boolean k = metric();
        dial = new Dial(this, k ? 240 : 150, k ? 40 : 30, k ? "km/h" : "mph", true); a.addView(dial, lp(MATCH, MATCH, 1)); o.addView(a, lp(0, MATCH, 11));
        LinearLayout x = line(), y = line(), z = line();
        tDist = fact(x, "Trip", R.drawable.i_route, 0); tTime = fact(x, "Driving time", R.drawable.i_timer, 1);
        tAvg = fact(y, "Average", R.drawable.i_speed, 0); tMax = fact(y, "Highest", R.drawable.i_trending_up, 1);
        tAlt = fact(z, "Altitude", R.drawable.i_landscape, 0);
        z.addView(tile("Reset trip", "", R.drawable.i_restart_alt, false, new Do() { void go() { Trip.reset(Main.this); live(); } }), gap(lp(0, MATCH, 1), 16, 0));
        r.addView(x, lp(MATCH, 0, 1)); r.addView(y, gap(lp(MATCH, 0, 1), 0, 16)); r.addView(z, gap(lp(MATCH, 0, 1), 0, 16));
        o.addView(r, gap(lp(0, MATCH, 10), 16, 0));
        return o;
    }
    private TextView fact(LinearLayout to, String name, int res, int i) {
        LinearLayout c = card(true, 24), t = line();
        t.addView(icon(res, 32, Look.accent())); t.addView(text(name, 24, Look.dim(), false), gap(lp(0, WRAP, 1), 12, 0)); c.addView(t, lp(MATCH, WRAP, 0));
        c.addView(space(), lp(1, 0, 1)); TextView v = text("", 38, Look.text(), true); c.addView(v, lp(MATCH, WRAP, 0));
        to.addView(c, gap(lp(0, MATCH, 1), i == 0 ? 0 : 16, 0)); return v;
    }

    // ---- apps ----
    private View apps() {
        LinearLayout o = col(), q = line(), g = card(true, 20), f = line();
        final Object[][] a = {{"auto", "Android Auto", R.drawable.i_directions_car}, {"maps", "Maps", R.drawable.i_map}, {"youtube", "YouTube", R.drawable.i_smart_display},
            {"files", "Files", R.drawable.i_folder}, {"sound", "Sound", R.drawable.i_graphic_eq}, {"settings", "Unit settings", R.drawable.i_settings}};
        for (int i = 0; i < 6; i++) {
            final String s = (String) a[i][0]; LinearLayout b = col(); b.setGravity(Gravity.CENTER);
            b.addView(icon((Integer) a[i][2], 44, Look.accent())); b.addView(text((String) a[i][1], 22, Look.text(), true), gap(lp(WRAP, WRAP, 0), 0, 12));
            button(b, i == 0 ? Look.soft() : Look.card(), 28, new Do() { void go() { openSlot(s); } }); hold(b, s);
            q.addView(b, gap(lp(0, 128, 1), i == 0 ? 0 : 12, 0));
        }
        o.addView(q, lp(MATCH, WRAP, 0));
        final List<Apps.App> l = new ArrayList<Apps.App>();
        for (Apps.App x : Apps.all(this)) if (showHidden || !Apps.hidden(this, x)) l.add(x);
        GridView v = new GridView(this); v.setNumColumns(7); v.setVerticalSpacing(px(8)); v.setSelector(shape(Look.raised(), 24)); v.setVerticalScrollBarEnabled(false);
        v.setAdapter(new BaseAdapter() {
            public int getCount() { return l.size(); }
            public Object getItem(int i) { return l.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup p) {
                Apps.App x = l.get(i);
                if (x.icon == null) x.icon = x.info.loadIcon(getPackageManager());
                LinearLayout c = col(); c.setGravity(Gravity.CENTER); c.setLayoutParams(new AbsListView.LayoutParams(MATCH, px(138)));
                ImageView im = new ImageView(Main.this); im.setImageDrawable(x.icon); im.setColorFilter(Look.calm()); c.addView(im, lp(72, 72, 0));
                TextView t = text(x.label, 20, Look.text(), false); t.setGravity(Gravity.CENTER); c.addView(t, gap(lp(MATCH, WRAP, 0), 0, 12));
                c.setAlpha(Apps.hidden(Main.this, x) ? .4f : 1);
                return c;
            }
        });
        v.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> p, View x, int i, long id) { Apps.open(Main.this, l.get(i)); } });
        v.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { public boolean onItemLongClick(AdapterView<?> p, View x, int i, long id) {
            Apps.App z = l.get(i); Apps.hide(Main.this, z, !Apps.hidden(Main.this, z)); draw(); return true; } });
        g.addView(v, lp(MATCH, 0, 1));
        f.addView(text("Hold an app to hide it. Hold a top button to change its app.", 22, Look.dim(), false), lp(0, WRAP, 1));
        f.addView(key(showHidden ? "Leave out hidden" : "Show hidden", false, new Do() { void go() { showHidden = !showHidden; draw(); } }), lp(260, 64, 0));
        g.addView(f, gap(lp(MATCH, WRAP, 0), 8, 10));
        o.addView(g, gap(lp(MATCH, 0, 1), 0, 16));
        return o;
    }
    private void hold(View v, final String slot) {
        v.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { pick(slot); return true; } });
    }
    private void pick(final String slot) {
        final List<Apps.App> l = Apps.all(this);
        String[] n = new String[l.size()]; for (int i = 0; i < n.length; i++) n[i] = l.get(i).label;
        new AlertDialog.Builder(this).setTitle("Choose the app for this button").setItems(n, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int i) { prefs(Main.this).edit().putString("slot:" + slot, l.get(i).key()).apply(); draw(); }
        }).setNegativeButton("Cancel", null).show();
    }


    // ---- settings ----
    private LinearLayout setting(LinearLayout to, int res, String a, boolean first) {
        LinearLayout r = card(false, 0); r.setPadding(px(22), 0, px(22), 0);
        r.addView(badge(res, Look.soft(), Look.accent(), 60)); r.addView(text(a, 30, Look.text(), true), gap(lp(0, WRAP, 1), 22, 0));
        to.addView(r, gap(lp(MATCH, 104, 0), 0, first ? 0 : 14)); return r;
    }
    private LinearLayout group(LinearLayout r) { LinearLayout g = line(); g.setBackground(shape(Look.raised(), 32)); g.setPadding(px(5), px(5), px(5), px(5)); r.addView(g, lp(WRAP, WRAP, 0)); return g; }
    private void choice(LinearLayout g, String s, boolean on, View.OnClickListener c) {
        TextView t = text(s, 25, on ? Look.INK : Look.text(), true); t.setGravity(Gravity.CENTER); g.addView(button(t, on ? Look.accent() : 0, 27, c), lp(150, 58, 0));
    }
    private View settings() {
        LinearLayout o = col();
        final int m = prefs(this).getInt("night", 0), d = prefs(this).getInt("dim", 0);
        final boolean auto = Wake.on(this), own = Welcome.file(this).exists();
        LinearLayout g = group(setting(o, R.drawable.i_power_settings_new, "Open when the car starts", true));
        choice(g, "On", auto, new Do() { void go() { prefs(Main.this).edit().putBoolean("autostart", true).apply(); draw(); } });
        choice(g, "Off", !auto, new Do() { void go() { prefs(Main.this).edit().putBoolean("autostart", false).apply(); draw(); } });
        g = group(setting(o, R.drawable.i_image, "Start-up picture", false));
        choice(g, "Choose", false, new Do() { void go() {
            try { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 7); }
            catch (RuntimeException e) { note("Share the picture instead", "Open it in Gallery or File Manager, tap Share, and choose E46."); } } });
        if (own) choice(g, "Remove", false, new Do() { void go() { Welcome.file(Main.this).delete(); draw(); } });
        choice(g, "Play", false, new Do() { void go() { greet(); } });
        g = group(setting(o, R.drawable.i_dark_mode, "Night colours", false));
        String[] n = {"Sunset", "Always", "Never"};
        for (int i = 0; i < 3; i++) { final int v = i; choice(g, n[i], m == i, new Do() { void go() { put("night", v); night(); draw(); } }); }
        g = group(setting(o, R.drawable.i_brightness_medium, "Extra night dimming", false));
        choice(g, "−", false, new Do() { void go() { put("dim", Math.max(0, d - 10)); draw(); } });
        TextView t = text(d + "%", 28, Look.text(), true); t.setGravity(Gravity.CENTER); g.addView(t, lp(150, 58, 0));
        choice(g, "+", false, new Do() { void go() { put("dim", Math.min(70, d + 10)); draw(); } });
        g = group(setting(o, R.drawable.i_speed, "Speed units", false));
        choice(g, "km/h", metric(), new Do() { void go() { put("mph", 0); draw(); } }); choice(g, "mph", !metric(), new Do() { void go() { put("mph", 1); draw(); } });
        boolean ok = Media.allowed(this);
        setting(o, R.drawable.i_music_note, "Spotify access", false).addView(key(ok ? "Allowed" : "Allow", !ok, new Do() { void go() { access(); } }), lp(310, 68, 0));
        setting(o, R.drawable.i_home, "Home screen", false).addView(key("Choose home screen", false, new Do() { void go() {
            if (!start(new Intent(Settings.ACTION_HOME_SETTINGS))) note("Home screen", "This unit has no home screen page. Uninstall E46 to get the original one back."); } }), lp(310, 68, 0));
        ScrollView s = new ScrollView(this); s.setVerticalScrollBarEnabled(false); s.setVerticalFadingEdgeEnabled(true); s.setFadingEdgeLength(px(60)); s.addView(o); return s;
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
        if (i.getType() != null && i.getType().startsWith("image/")) {
            Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM); i.setAction(Intent.ACTION_MAIN); page = "set"; if (u != null) picture(u); return true;
        }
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
    private String spd(float kmh, boolean ok) { return ok ? Math.round(metric() ? kmh : kmh * .6214f) + (metric() ? " km/h" : " mph") : "–"; }
    private static void put(TextView t, String s) { if (t != null && !s.contentEquals(t.getText())) t.setText(s); }
    private void live() {
        if (clock == null) return;
        Date now = new Date();
        put(clock, new SimpleDateFormat("HH:mm", Locale.UK).format(now)); put(date, new SimpleDateFormat("EEEE d MMMM", Locale.UK).format(now));
        boolean fix = Trip.fix();
        put(tAvg, spd(Trip.avg(), Trip.moving > 1000)); put(tMax, spd(Trip.max, Trip.max > 0));
        put(tDist, String.format(Locale.UK, metric() ? "%.1f km" : "%.1f mi", Trip.dist / (metric() ? 1000 : 1609.34f)));
        long min = Trip.moving / 60000; put(tTime, min < 60 ? min + " min" : min / 60 + " h " + min % 60);
        put(tAlt, fix && Trip.last.hasAltitude() ? Math.round(Trip.last.getAltitude()) + " m" : "–");
        if (dial != null) dial.set(metric() ? Trip.kmh() : Trip.kmh() * .6214f, fix);
        Phone.Call pc = Phone.call();
        if (!sign(pc).equals(callNow)) { callNow = sign(pc); if (page.equals("phone")) { draw(); return; } }
        pill.setVisibility(pc == null || page.equals("phone") ? View.GONE : View.VISIBLE);
        if (pc != null) put(pill, Phone.label(pc) + ": " + (pc.number.isEmpty() ? "Private number" : Phone.name(pc.number)));
        MediaController m = Media.spotify(this);
        String t = Media.text(m, MediaMetadata.METADATA_KEY_TITLE), a = Media.text(m, MediaMetadata.METADATA_KEY_ARTIST);
        boolean on = Media.playing(m);
        put(song, on ? t + (a.isEmpty() ? "" : "  ·  " + a) : "");
        if (title == null) return;
        boolean ready = Media.allowed(this);
        put(title, !t.isEmpty() ? t : ready ? "Nothing playing" : "Spotify"); put(artist, !t.isEmpty() ? a : ready ? "Press play to start" : "Tap here to set it up");
        String name = on ? "Pause" : "Play";
        if (!name.contentEquals(play.getContentDescription())) { play.setContentDescription(name); play.setImageResource(on ? R.drawable.i_pause : R.drawable.i_play_arrow); }
        MediaMetadata d = m == null ? null : m.getMetadata();
        long total = d == null ? 0 : d.getLong(MediaMetadata.METADATA_KEY_DURATION), at = total > 0 ? Math.min(total, Media.position(m)) : 0;
        put(pos, mmss(at)); put(len, mmss(total)); bar.set(total > 0 ? (float) at / total : 0);
        Bitmap b = d == null ? null : d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null && d != null) b = d.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (cover.set(b)) glow.tint(page.equals("spotify") ? Cover.tint(b) : Look.accent());
    }
}
