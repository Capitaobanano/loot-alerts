package com.rog.lootalerts;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Draws what is saved. Nothing here waits for the network: the worker reads the game on its own. */
public class MainActivity extends Activity implements Worker.Screen {
    static final int BACK = 0xFF06080C, PANEL = 0xFF0B0F16, RAISED = 0xFF121924, LINE = 0xFF1E2836;
    static final int TEXT = 0xFFE6EBF2, DIM = 0xFF93A0B4, GOLD = 0xFFF0B64B, GREEN = 0xFF3DDC97, RED = 0xFFF2766B, BLUE = 0xFF5AA5F5, PURPLE = 0xFFC084FC;
    static final int[] LEADS = {10, 15, 20, 30, 45, 60};
    static final int[] RARITY_COLOR = {0, DIM, 0xFF4CC38A, BLUE, PURPLE, GOLD, RED};
    static final String[] SHORT = {"", "Com", "Unc", "Rare", "Epic", "Leg", "Mythic"};
    static final int[] CLOSES = {0, 5, 15, 30, 60};
    static final String[] TABS = {"Snipes", "Battles", "Bounty", "League", "Gear", "Growth", "Economy", "Staff", "Build", "Settings"};
    static final int[] TAB_COLOR = {GOLD, RED, GREEN, BLUE, PURPLE, GREEN, GOLD, PURPLE, RED, BLUE};
    static final int SNIPES = 0, BATTLES = 1, BOUNTY = 2, LEAGUE = 3, GEAR = 4, GROWTH = 5, ECONOMY = 6, STAFF = 7, BUILD = 8, SETTINGS = 9;
    private final android.os.Handler clock = new android.os.Handler();
    private final Runnable minute = new Runnable() { public void run() { use(); render(); clock.postDelayed(this, 30000); } };
    private final LinearLayout[] pages = new LinearLayout[TABS.length];
    private final TextView[] tabs = new TextView[TABS.length];
    private final java.util.List<Runnable> choices = new java.util.ArrayList<Runnable>(); // each repaints one row of choices
    private final java.util.Set<String> opened = new java.util.HashSet<String>(); // goods whose details are shown
    private LinearLayout list, battery, snipes, goods, planBox, factories, crafting, tiles, gearList, priceList, logBox, holding, leagueBox, leagueNote, trainBox, sellBox, diaryBox, flipBox, dealBox, floorBox, missedBox;
    private ScrollView scroll;
    private Chart chart;
    private LinearLayout graphStyle;
    private int current;
    private long drawn; private boolean waiting; // when the screen was last drawn, and whether a drawing is on its way
    private Chart logChart;
    private TextView status, strip, keyState, graphNote, loadState, playerName;
    private final EditText[] gearPrices = new EditText[7];
    private TextView maxNote; // the hit limit in damage
    private EditText max, alertPrice, addStat, addCrit, rivals, leagueLevel, dealStat, dealCrit, dealAsk;
    private String pastedNote = "";
    private Button check;

    // ---- building blocks ----
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size, int color) {
        TextView t = new Words(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        return t;
    }
    /** Text on the screen, in the chosen language whenever it changes. */
    static final class Words extends TextView {
        Words(Context c) { super(c); }
        @Override public void setText(CharSequence t, BufferType b) { super.setText(t instanceof String ? Lang.tr((String) t) : t, b); }
    }
    /** A question in the chosen language. */
    static final class Ask extends android.app.AlertDialog.Builder {
        Ask(Context c) { super(c); }
        @Override public Ask setTitle(CharSequence t) { super.setTitle(Lang.tr(t.toString())); return this; }
        @Override public Ask setMessage(CharSequence t) { super.setMessage(Lang.tr(t.toString())); return this; }
        @Override public Ask setItems(CharSequence[] t, DialogInterface.OnClickListener l) { super.setItems(t, l); return this; }
        @Override public Ask setNegativeButton(CharSequence t, DialogInterface.OnClickListener l) { super.setNegativeButton(Lang.tr(t.toString()), l); return this; }
        @Override public Ask setPositiveButton(CharSequence t, DialogInterface.OnClickListener l) { super.setPositiveButton(Lang.tr(t.toString()), l); return this; }
    }
    /** A short label in the narrow capital style. */
    private TextView label(String s, int size, int color) {
        TextView t = text(Lang.tr(s).toUpperCase(), size, color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setLetterSpacing(0.04f);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }
    private TextView number(String s, int size, int color) {
        TextView t = text(s, size, color);
        t.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        t.setSingleLine();
        return t;
    }
    private Cut box(int fill, int line, int edge) { return new Cut(fill, line, edge, dp(6), dp(1)); }

    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout across() { LinearLayout l = new LinearLayout(this); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private static LinearLayout.LayoutParams share(float weight) { return new LinearLayout.LayoutParams(0, -2, weight); }
    private LinearLayout.LayoutParams below(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }

    /** A titled panel. Returns the part to fill. */
    private LinearLayout panel(LinearLayout parent, String title, int color) {
        LinearLayout l = column();
        l.setBackground(box(PANEL, LINE, 0));
        l.setPadding(dp(12), dp(10), dp(12), dp(12));
        parent.addView(l, below(10));
        if (title != null) {
            LinearLayout head = across();
            View tick = new View(this);
            tick.setBackgroundColor(color);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(4), dp(14));
            tp.rightMargin = dp(8);
            head.addView(tick, tp);
            head.addView(label(title, 15, TEXT), share(1));
            l.addView(head);
            line(l, 8, 4);
        }
        return l;
    }
    private void line(LinearLayout parent, int above, int under) {
        View v = new View(this);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        p.topMargin = dp(above); p.bottomMargin = dp(under);
        parent.addView(v, p);
    }
    private void note(LinearLayout parent, String s, int color) { parent.addView(text(s, 13, color), below(6)); }

    private Button button(String s, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(Lang.tr(s).toUpperCase()); b.setTextSize(13); b.setTextColor(TEXT);
        b.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        b.setBackground(box(RAISED, 0xFF33425A, 0));
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48)); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setStateListAnimator(null);
        b.setOnClickListener(l);
        return b;
    }

    private EditText field(int value, String hint, String about, int digits, final Number got) {
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(digits)});
        if (value > 0) e.setText(String.valueOf(value));
        style(e, hint, about);
        if (got != null) e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) {
                int v = 0; // empty means not set
                try { v = Integer.parseInt(s.toString().trim()); } catch (NumberFormatException ignored) { }
                got.changed(v);
            }
        });
        return e;
    }
    interface Number { void changed(int v); }
    private void style(EditText e, String hint, String about) {
        e.setTextSize(15); e.setTextColor(TEXT); e.setHint(Lang.tr(hint)); e.setHintTextColor(DIM);
        e.setBackground(box(BACK, LINE, 0));
        e.setPadding(dp(10), 0, dp(10), 0);
        e.setMinHeight(dp(48));
        e.setSingleLine();
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setContentDescription(Lang.tr(about));
    }

    private void row(LinearLayout parent, String name, View field) {
        LinearLayout r = across();
        r.setMinimumHeight(dp(52));
        r.addView(text(name, 15, TEXT), share(1));
        r.addView(field, new LinearLayout.LayoutParams(dp(150), -2));
        parent.addView(r, below(4));
    }

    private LinearLayout named(String name, View field) {
        LinearLayout l = column();
        l.addView(label(name, 12, DIM));
        l.addView(field, below(2));
        return l;
    }

    /** A row of choices, saved under key. */
    private void choose(LinearLayout parent, String name, final String[] names, final int[] values, final String key, final int start, final int[] colors, final Runnable then) {
        final SharedPreferences p = Scanner.prefs(this);
        LinearLayout r = across();
        if (name != null) r.addView(label(name, 12, DIM), new LinearLayout.LayoutParams(dp(56), -2));
        final TextView[] all = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int value = values[i];
            TextView t = label(names[i], 13, DIM);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(44));
            t.setContentDescription(Lang.tr((name == null ? "" : name + ": ") + names[i]));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (p.getInt(key, start) == value) return;
                p.edit().putInt(key, value).apply();
                render();
                if (then != null) then.run();
            } });
            LinearLayout.LayoutParams lp = share(1);
            if (i > 0) lp.leftMargin = dp(4);
            r.addView(t, lp);
            all[i] = t;
        }
        parent.addView(r, below(6));
        Runnable paint = new Runnable() { public void run() {
            int v = p.getInt(key, start);
            for (int i = 0; i < all.length; i++) {
                boolean on = values[i] == v;
                int color = colors.length == 1 ? colors[0] : colors[i];
                all[i].setTextColor(on ? color : DIM);
                all[i].setBackground(on ? box((color & 0xFFFFFF) | 0x26000000, color, color) : box(BACK, LINE, 0));
                all[i].setSelected(on);
            }
        } };
        choices.add(paint);
        paint.run();
    }

    private Spinner spinner(String[] items, int selected, final String key, final int[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Lang.all(items));
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(a);
        s.setSelection(selected);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                int value = values == null ? pos : values[pos];
                SharedPreferences sp = Scanner.prefs(MainActivity.this);
                if (sp.contains(key) && sp.getInt(key, 0) == value) return;
                boolean first = !sp.contains(key);
                sp.edit().putInt(key, value).apply();
                if (!first) settingsChanged();
            }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        return s;
    }

    /** New limits apply to rounds that were already judged under the old ones. */
    private void settingsChanged() {
        Scanner.prefs(this).edit().remove("alerted").remove("looked").apply();
        if (Scanner.any(this)) Scanner.schedule(this, System.currentTimeMillis() + 5000);
    }

    // ---- the screen ----
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences p = Scanner.prefs(this);
        Scanner.language(p);
        if (p.contains("foes") || p.contains("outsider")) p.edit().remove("outsider").remove("foes").remove("foesAt").remove("hitters").remove("hittersAt").apply(); // the app is open to everyone since 5.6.15
        begin();
    }

    private void begin() {
        SharedPreferences p = Scanner.prefs(this);
        Scanner.channel(this);
        draw();
        tab(SNIPES);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        if (Scanner.any(this)) Scanner.backup(this);
        Scanner.planLoads(this);
        render(); // what is saved, at once
        if (p.getString("userId", null) == null) askName(null);
    }

    /** Builds every tab. Done again when the language changes. */
    void draw() {
        SharedPreferences p = Scanner.prefs(this);
        choices.clear();
        LinearLayout root = column();
        root.setBackgroundColor(BACK);
        root.setFocusableInTouchMode(true);

        // Always on top: the tabs, then your health and the Refresh button.
        LinearLayout bar = column(), half = null;
        bar.setPadding(dp(6), dp(3), dp(6), dp(6));
        for (int i = 0; i < TABS.length; i++) {
            final int n = i;
            tabs[i] = label(TABS[i], 11, DIM);
            tabs[i].setGravity(Gravity.CENTER);
            tabs[i].setMinHeight(dp(44));
            tabs[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tab(n); } });
            if (i % 5 == 0) { half = across(); bar.addView(half, below(3)); }
            LinearLayout.LayoutParams lp = share(1);
            if (i % 5 > 0) lp.leftMargin = dp(3);
            tabs[i].setContentDescription(Lang.tr(TABS[i]));
            half.addView(tabs[i], lp);
            pages[i] = column();
        }
        root.addView(bar);
        LinearLayout top = across();
        top.setPadding(dp(10), 0, dp(6), dp(4));
        LinearLayout said = column();
        strip = text("", 14, TEXT);
        strip.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        said.addView(strip);
        status = text("", 12, DIM);
        status.setMaxLines(3);
        said.addView(status);
        top.addView(said, share(1));
        check = button("Refresh", new View.OnClickListener() { public void onClick(View v) { save(); reread(true); } });
        top.addView(check, new LinearLayout.LayoutParams(-2, -2));
        root.addView(top);
        line(root, 2, 0);
        cookieBox = column();
        cookieBox.setPadding(dp(10), 0, dp(10), 0);
        asking = false;
        root.addView(cookieBox);

        scroll = new ScrollView(this);
        LinearLayout all = column();
        all.setPadding(dp(10), 0, dp(10), dp(28));
        for (LinearLayout page : pages) all.addView(page);
        scroll.addView(all);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        buildSnipes(p);
        LinearLayout whose = panel(pages[BATTLES], null, 0);
        choose(whose, null, new String[]{"My country and allies", "World"}, new int[]{0, 1}, "battlesAll", 0, new int[]{RED}, null);
        list = column();
        pages[BATTLES].addView(list);
        bountyBox = column(); contractBox = column();
        panel(pages[BOUNTY], "Open bounties", GREEN).addView(bountyBox);
        panel(pages[BOUNTY], "Contracts for units", BLUE).addView(contractBox);
        buildLeague(p);
        buildGear(p);
        buildGrowth();
        buildSell(p);
        buildDiary(p);
        factories = column(); goods = column();
        pages[ECONOMY].addView(factories);
        buildTrainer(p);
        buildBuilder(p);
        buildPriceAlerts(p);
        pages[ECONOMY].addView(goods);
        buildSettings(p);
        setContentView(root);
        drawn = 1;
    }

    private void buildSnipes(final SharedPreferences p) {
        battery = panel(pages[SNIPES], "Battery saving is on", RED);
        note(battery, "Your phone may hold back background loading and alerts. Set this app's battery use to Unrestricted.", TEXT);
        LinearLayout two = across();
        two.addView(button("Open settings", new View.OnClickListener() { public void onClick(View v) { appSettings(); } }), share(1));
        LinearLayout.LayoutParams gap = share(1); gap.leftMargin = dp(8);
        two.addView(button("Not now", new View.OnClickListener() { public void onClick(View v) { p.edit().putBoolean("batteryHidden", true).apply(); render(); } }), gap);
        battery.addView(two, below(8));

        Runnable reread = new Runnable() { public void run() { reread(false); } };
        holding = column();
        pages[SNIPES].addView(holding);
        LinearLayout f = panel(pages[SNIPES], null, 0);
        if (!p.contains("lighter")) p.edit().putBoolean("lighter", true).putInt("filterCloses", 60).apply(); // fewer requests by default
        if (!p.contains("few")) p.edit().putBoolean("few", true).putInt("hits", 3).putInt("filterCloses", 60).apply(); // one or two hits in many battles, and lists read only near the end
        boolean known = false;
        for (int v : CLOSES) known |= v == p.getInt("filterCloses", 60);
        if (!known) p.edit().putInt("filterCloses", 60).apply(); // a choice an older version offered
        choose(f, "Prizes", new String[]{"Any", "Rare+", "Epic+", "Leg+", "Myth"}, new int[]{2, 3, 4, 5, 6}, "filterRarity", 2,
                new int[]{TEXT, BLUE, PURPLE, GOLD, RED}, reread);
        choose(f, "Closes", new String[]{"Any", "5m", "15m", "30m", "1h"}, CLOSES, "filterCloses", 60, new int[]{GOLD}, reread);
        choose(f, "Sort", new String[]{"Value", "Least dmg", "Soonest"}, new int[]{0, 1, 2}, "filterSort", 0, new int[]{GOLD}, null);
        LinearLayout boxes = across();
        LinearLayout.LayoutParams right = share(1); right.leftMargin = dp(8);
        boxes.addView(named("Most damage", field(p.getInt("filterDamage", 0), "No limit", "Most damage needed", 9, new Number() { public void changed(int v) {
            p.edit().putInt("filterDamage", v).apply(); renderSnipes(p, Scanner.player(p));
        } })), share(1));
        boxes.addView(named("Health to spend", field(p.getInt("planHealth", 0), "What I have", "Health to spend", 4, new Number() { public void changed(int v) {
            p.edit().putInt("planHealth", v).apply(); renderSnipes(p, Scanner.player(p));
        } })), right);
        f.addView(boxes, below(8));

        LinearLayout plan = panel(pages[SNIPES], "Best plan for your health", GREEN);
        planBox = column();
        plan.addView(planBox);
        snipes = column();
        pages[SNIPES].addView(snipes);
    }

    private void buildGrowth() {
        tiles = column();
        pages[GROWTH].addView(tiles);
        LinearLayout l = panel(pages[GROWTH], "Snipe profit", GOLD);
        choose(l, null, new String[]{"Today", "24 h", "7 days", "30 days", "All"}, new int[]{-1, 1, 7, 30, 0}, "logDays", 7, new int[]{GOLD}, null);
        choose(l, null, new String[]{"Bars", "Running total"}, new int[]{0, 1}, "logLine", 0, new int[]{TEXT}, null);
        logChart = new Chart(this);
        l.addView(logChart, new LinearLayout.LayoutParams(-1, dp(170)));
        logBox = column();
        l.addView(logBox);
        LinearLayout g = panel(pages[GROWTH], "Growth over time", GREEN);
        choose(g, null, new String[]{"Income", "Worth", "Damage", "XP", "Works"}, new int[]{0, 1, 2, 3, 4}, "graph", 0, GRAPH_COLOR, null);
        choose(g, null, new String[]{"24 h", "7 days", "30 days", "All"}, new int[]{1, 7, 30, 0}, "graphDays", 7, new int[]{TEXT}, null);
        graphStyle = column();
        choose(graphStyle, null, new String[]{"Bars", "Running total"}, new int[]{0, 1}, "graphLine", 0, new int[]{TEXT}, null);
        g.addView(graphStyle);
        chart = new Chart(this);
        g.addView(chart, new LinearLayout.LayoutParams(-1, dp(210)));
        graphNote = text("", 13, DIM);
        g.addView(graphNote, below(6));
    }

    private void buildSettings(final SharedPreferences p) {
        LinearLayout page = pages[SETTINGS], who = panel(page, "Player", BLUE);
        playerName = text("", 16, TEXT);
        who.addView(playerName);
        who.addView(button("Change player", new View.OnClickListener() { public void onClick(View v) { askName(null); } }), below(8));

        LinearLayout tongue = panel(page, "Language", GOLD);
        choose(tongue, null, new String[]{"English", "Portugu\u00eas"}, new int[]{0, 1}, "language", Lang.pt ? 1 : 0, new int[]{GOLD}, new Runnable() { public void run() {
            save();
            Scanner.language(p);
            draw();
            tab(SETTINGS);
            render();
            Widget.update(MainActivity.this);
        } });

        LinearLayout view = panel(page, "Tabs", BLUE);
        choose(view, null, new String[]{"All", "Simple"}, new int[]{0, 1}, "simple", 0, new int[]{BLUE}, new Runnable() { public void run() { tab(SETTINGS); } });
        note(view, "Simple shows only Snipes, Battles, Growth and Settings. Nothing is deleted, and alerts stay as you set them.", DIM);

        LinearLayout open = panel(page, "Update while the app is open", GREEN);
        choose(open, null, new String[]{"5m", "15m", "1h", "Never"}, new int[]{5, 15, 60, 0}, "pace", Worker.usual, new int[]{GREEN}, new Runnable() { public void run() { Worker.paced(); } });
        note(open, "How often battles and prizes are read by themselves. Coming back to the app before that reads only your health. Press Refresh before you snipe, because prizes move. Alerts keep their own checks.", DIM);

        LinearLayout load = panel(page, "Load data while the app is closed", GREEN);
        choose(load, null, new String[]{"Off", "Wi-Fi only", "Wi-Fi and data"}, new int[]{Scanner.LOAD_OFF, Scanner.LOAD_WIFI, Scanner.LOAD_ANY}, "load", Scanner.LOAD_WIFI,
                new int[]{GREEN}, new Runnable() { public void run() { Scanner.planLoads(MainActivity.this); } });
        note(load, "About every 15 minutes the app slowly reads what needs it: prizes, your battles, factories and figures. Android decides the exact times and waits longer while the phone sleeps.", DIM);
        loadState = text("", 13, TEXT);
        load.addView(loadState, below(6));

        LinearLayout set = panel(page, "Alerts", GOLD);
        row(set, "Before battles close", toggle("on", true, "Tell me before battles close"));
        row(set, "When a prize I hold is in danger or lost", toggle("slip", true, "Tell me when a prize I hold is in danger or lost"));
        row(set, "When I may lose, or lose, my league place", toggle("league", true, "Tell me when I may lose or lose my league place"));
        row(set, "When a bar is about to fill", toggle("barsFull", true, "Tell me when health, energy or hunger is about to fill"));
        row(set, "When factory storage fills", toggle("storageFull", true, "Tell me two hours before factory storage is full"));
        row(set, "When a bounty makes your hits pay for themselves", toggle("bounty", true, "Tell me when a bounty makes my hits pay for themselves"));
        row(set, "When steel or another good starts to beat its raw material", toggle("flip", true, "Tell me when a finished good starts or stops beating its raw material"));
        line(set, 6, 2);
        String[] leadNames = new String[LEADS.length];
        int li = 2;
        for (int i = 0; i < LEADS.length; i++) { leadNames[i] = LEADS[i] + " min"; if (LEADS[i] == p.getInt("lead", 20)) li = i; }
        row(set, "How long before closing", spinner(leadNames, li, "lead", LEADS));
        max = field(Scanner.few(p), "3", "Most hits I will spend", 3, null);
        row(set, "Most hits I will spend", max);
        max.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(android.text.Editable s) { if (maxNote != null) limit(p); }
        });
        maxNote = text("", 12, DIM);
        set.addView(maxNote);
        row(set, "Lowest prize", spinner(new String[]{"Uncommon", "Rare", "Epic", "Legendary", "Mythic"}, p.getInt("rarity", 2) - 2, "rarity", new int[]{2, 3, 4, 5, 6}));
        row(set, "Quiet hours", spinner(new String[]{"Off", "23:00 to 07:00", "00:00 to 08:00", "01:00 to 09:00"}, p.getInt("quiet", 0), "quiet", null));
        Button test = button("Send a test alert", null);
        test.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Context c = MainActivity.this;
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                say("Notifications are blocked. Allow them for Loot Alerts in the app settings.");
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
                return;
            }
            String link = "https://app.warera.io";
            try { link = new JSONArray(p.getString("list", "[]")).getJSONObject(0).getString("l"); } catch (org.json.JSONException ignored) { }
            Scanner.show(c, Scanner.CHANNEL, 7, "Test alert", "Tap to open the battle that closes next", "Real alerts name the prize and the damage needed." + (Scanner.player(p) == null ? "" : "\n" + Scanner.usual(p, Scanner.player(p)).spread()), link, 10 * Scanner.MIN);
        } });
        set.addView(test, below(8));

        LinearLayout keys = panel(page, "API key (optional)", PURPLE);
        note(keys, "Reads real gear sales, and your own records of gear won, bought, crafted, sold and scrapped. It may also raise the request limit. It stays on this phone and is sent only to War Era.", DIM);
        final EditText key = new EditText(this);
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        style(key, "Paste your key", "API key");
        key.setSaveEnabled(false);
        keys.addView(key, below(8));
        LinearLayout keyRow = across();
        final Button saveKey = button("Test and save", null), dropKey = button("Remove key", null);
        keyRow.addView(saveKey, share(1));
        LinearLayout.LayoutParams gap = share(1); gap.leftMargin = dp(8);
        keyRow.addView(dropKey, gap);
        keys.addView(keyRow, below(8));
        keyState = text("", 14, TEXT);
        keys.addView(keyState, below(6));
        dropKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            p.edit().remove("apiKey").remove("sales").apply();
            Scanner.useKey(p);
            key.setText("");
            render();
        } });
        saveKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String k = key.getText().toString().trim();
            if (!Core.validKey(k)) { keyState.setText("That does not look like a key. Copy it again from the game."); return; }
            saveKey.setEnabled(false);
            keyState.setText("Testing the key…");
            new Thread(new Runnable() { public void run() {
                String said;
                Core.apiKey = k; Core.keyRefused = false;
                try {
                    new Core(Core.NET).sales("gun", System.currentTimeMillis());
                    if (Core.keyRefused) throw new Core.KeyNeeded();
                    p.edit().putString("apiKey", k).putBoolean("pastWanted", true).apply();
                    said = null;
                } catch (Core.KeyNeeded e) { said = "The game refused this key, so it was not saved."; }
                catch (Exception e) { said = "Could not test the key, so it was not saved. Check your connection and try again."; }
                Scanner.useKey(p);
                final String message = said;
                runOnUiThread(new Runnable() { public void run() {
                    saveKey.setEnabled(true);
                    if (message == null) { key.setText(""); render(); reread(false); } else keyState.setText(message);
                } });
            } }).start();
        } });

        LinearLayout gear = panel(page, "Gear prices, in coins", GOLD);
        note(gear, "Used to sort snipes by value when a piece has no recent sale. Empty follows the market: with an API key, the average of the latest sales. Type a price to use your own.", DIM);
        for (int k = 2; k <= 6; k++) {
            final int rarity = k;
            final EditText e = field(0, "Unknown", Core.RARITY[k] + " price", 9, null);
            e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            if (Scanner.gearPriceSet(p, k)) e.setText(close(Scanner.setPrice(p, k)));
            e.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
                public void onTextChanged(CharSequence s, int x, int y, int z) { }
                public void afterTextChanged(android.text.Editable s) { // empty: follow the market
                    double v = typed(e);
                    SharedPreferences.Editor to = p.edit().remove("gear" + rarity);
                    if (v > 0) to.putFloat("gearPrice" + rarity, (float) v).apply(); else to.remove("gearPrice" + rarity).apply();
                }
            });
            gearPrices[k] = e;
            row(gear, Core.RARITY[k], e);
        }
        gear.addView(button("Open the simulator", new View.OnClickListener() { public void onClick(View v) {
            open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://sim.warera.app/battleintel")));
        } }), below(8));

        LinearLayout copy = panel(page, "Copy to another device", GREEN);
        note(copy, "Save a file here, send it to your computer or phone, and open it there on this same screen. It holds your settings, growth history, battle log, gear you added and this week's league names. Your API key is not in it.", DIM);
        LinearLayout copyRow = across();
        copyRow.addView(button("Save a copy", new View.OnClickListener() { public void onClick(View v) { save(); saveCopy(); } }), share(1));
        LinearLayout.LayoutParams apart = share(1); apart.leftMargin = dp(8);
        copyRow.addView(button("Open a copy", new View.OnClickListener() { public void onClick(View v) { openCopy(); } }), apart);
        copy.addView(copyRow, below(8));

        LinearLayout about = panel(page, "About these numbers", DIM);
        note(about, "Hits are an average of your attack, precision and crits, with no battle bonus counted, so you may need fewer. Closing times are the earliest possible: a round runs longer if the losing side scores. Your growth history is kept only on this phone, and removing the app deletes it.", DIM);
        note(about, "Loot Alerts is unofficial. It uses the game's public data and never signs in.", DIM);
        about.addView(button("Battery and app settings", new View.OnClickListener() { public void onClick(View v) { appSettings(); } }), below(8));

        LinearLayout coffee = panel(page, "Buy the dev a cookie", GOLD);
        note(coffee, "Loot Alerts is free. If it helped you, you can tip its article in the game with your coins. Tips unlock nothing.", DIM);
        coffee.addView(button("Open the tip page", opens("https://capitaobanano.github.io/loot-alerts/tip.html" + (Lang.pt ? "?pt" : ""))), below(8));
    }

    // ---- copies for another device ----
    private static final int SAVE_COPY = 21, OPEN_COPY = 22;
    private void saveCopy() {
        if (Scanner.prefs(this).getString("userId", null) == null) { askName(null); return; }
        ask(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE, copyName()), SAVE_COPY);
    }
    static String copyName() { return "loot-alerts-" + new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(new java.util.Date()) + ".json"; }
    private void openCopy() { ask(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), OPEN_COPY); }
    private void ask(Intent i, int what) {
        try { startActivityForResult(i.addCategory(Intent.CATEGORY_OPENABLE), what); } catch (ActivityNotFoundException e) { say("This phone has no app for choosing files"); }
    }
    private void say(String s) { Toast.makeText(this, Lang.tr(s), Toast.LENGTH_LONG).show(); }

    @Override protected void onActivityResult(int what, int how, Intent got) {
        super.onActivityResult(what, how, got);
        Uri at = how == RESULT_OK && got != null ? got.getData() : null;
        if (at == null) return;
        try {
            if (what == SAVE_COPY) {
                java.io.OutputStream out = getContentResolver().openOutputStream(at, "wt");
                try { out.write(copyText().getBytes("UTF-8")); } finally { out.close(); }
                say("Copy saved. Open it on the other device in Settings.");
            } else if (what == OPEN_COPY) {
                java.io.InputStream in = getContentResolver().openInputStream(at);
                java.io.ByteArrayOutputStream all = new java.io.ByteArrayOutputStream();
                try {
                    byte[] b = new byte[16384];
                    for (int n; (n = in.read(b)) > 0 && all.size() < 5000000; ) all.write(b, 0, n);
                } finally { in.close(); }
                useCopy(all.toString("UTF-8"));
            }
        } catch (Exception e) { say(what == SAVE_COPY ? "The copy could not be saved there. Try another folder." : "That file could not be read."); }
    }
    private String copyText() throws org.json.JSONException { return Copy.make(this, System.currentTimeMillis()).toString(); }

    /** Shows what a copy holds, and takes it over only after a yes. */
    private void useCopy(String text) {
        final JSONObject o;
        try { o = Copy.read(text); } catch (org.json.JSONException e) { say("That is not a copy from Loot Alerts. Its name starts with loot-alerts and ends in .json."); return; }
        JSONArray growth = o.optJSONArray("growth");
        JSONObject fights = o.optJSONObject("fights");
        String mine = Scanner.prefs(this).getString("userId", ""), name = o.optString("name");
        new Ask(this).setTitle("Use this copy?")
                .setMessage("From " + name + ", saved " + new java.text.SimpleDateFormat("d MMM HH:mm", Lang.locale()).format(new java.util.Date(o.optLong("at")))
                        + ", with " + (growth == null ? 0 : growth.length()) + " growth readings and " + (fights == null ? 0 : fights.length()) + " battles.\n\n"
                        + (mine.isEmpty() || mine.equals(o.optString("user")) ? "" : "The app will then follow " + name + " instead of " + Scanner.prefs(this).getString("name", "") + ".\n\n")
                        + "Its settings replace the ones here. Its history is added to what is already here.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Use it", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { takeCopy(o); } }).show();
    }
    private void takeCopy(JSONObject o) {
        try { Copy.use(this, o, System.currentTimeMillis()); } catch (org.json.JSONException e) { say("Part of that copy is damaged, so not all of it was taken."); }
        max.setText(String.valueOf(Scanner.few(Scanner.prefs(this)))); // or leaving the screen would save the old number
        recreate(); // draws every field again with the new values
    }

    private Switch toggle(final String key, boolean start, String about) {
        final SharedPreferences p = Scanner.prefs(this);
        Switch sw = new Switch(this);
        sw.setMinHeight(dp(48));
        sw.setContentDescription(Lang.tr(about));
        sw.setChecked(p.getBoolean(key, start));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton v, boolean on) {
            p.edit().putBoolean(key, on).apply();
            if (Scanner.any(MainActivity.this)) Scanner.start(MainActivity.this); else Scanner.stop(MainActivity.this);
            render();
        } });
        return sw;
    }

    private void appSettings() { open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }

    private void open(Intent i) {
        try { startActivity(i); } catch (ActivityNotFoundException e) { say("No app can open this"); }
    }
    private View.OnClickListener opens(final String link) {
        return new View.OnClickListener() { public void onClick(View v) { open(new Intent(Intent.ACTION_VIEW, Uri.parse(link))); } };
    }

    /** What the hit limit means in damage, for the number typed and the player's build now. */
    private void limit(SharedPreferences p) {
        Core.Player me = Scanner.player(p);
        int n = (int) typed(max);
        if (me == null) { maxNote.setText(""); return; }
        long unit = Math.round(Scanner.unitBonus(p));
        me = Scanner.usual(p, me);
        maxNote.setText("For you about " + Core.need(Math.round((n > 0 ? n : Scanner.few(p)) * me.perHit())) + " damage" + (unit > 0 ? ", with the " + unit + "% of your unit's headquarters. Each battle adds its own bonus to that" : "") + ". " + me.spread());
    }

    private void save() {
        SharedPreferences p = Scanner.prefs(this);
        int m;
        try { m = Math.max(1, Math.min(999, Integer.parseInt(max.getText().toString().trim()))); } catch (NumberFormatException e) { m = 3; }
        if (m != Scanner.few(p)) { p.edit().putInt("hits", m).apply(); settingsChanged(); }
        max.setText(String.valueOf(m));
    }

    /** Asks for the in-game name, then looks it up. */
    private void askName(String problem) {
        final EditText in = new EditText(this);
        in.setSingleLine();
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        in.setText(Scanner.prefs(this).getString("name", ""));
        in.setHint(Lang.tr("Exactly as in the game"));
        in.setSelection(in.length());
        in.setContentDescription(Lang.tr("Your name in the game"));
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(in);
        new Ask(this).setTitle("Your name in the game")
                .setMessage(problem == null ? "The app reads your public stats to work out how much damage and how many hits each prize needs." : problem)
                .setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Find me", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                    String name = in.getText().toString().trim();
                    if (name.length() < 2) askName("Type at least 2 letters."); else find(name);
                } }).show();
    }

    private void find(final String name) {
        status.setText("Looking for " + name + "…");
        new Thread(new Runnable() { public void run() {
            java.util.List<String[]> got = null;
            try {
                Core core = new Core(Core.NET);
                got = core.findPlayers(name);
            } catch (Exception ignored) { }
            final java.util.List<String[]> found = got;
            runOnUiThread(new Runnable() { public void run() {
                if (isFinishing() || isDestroyed()) return;
                render();
                if (found == null) askName("Could not reach the game. Check your connection and try again.");
                else if (found.size() == 1 && found.get(0)[1].equalsIgnoreCase(name)) use(found.get(0));
                else if (found.isEmpty()) askName("No player found called " + name + ".");
                else choose(found);
            } });
        } }).start();
    }

    private void choose(final java.util.List<String[]> found) {
        String[] names = new String[found.size()];
        for (int i = 0; i < names.length; i++) names[i] = found.get(i)[1];
        new Ask(this).setTitle("Which one is you?")
                .setItems(names, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { use(found.get(i)); } })
                .setNegativeButton("Try another name", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { askName(null); } })
                .show();
    }

    private void use(String[] player) {
        Scanner.become(Scanner.prefs(this), player[0], player[1]);
        render();
        reread(false);
    }

    /** Asks the worker for new data. The screen stays usable meanwhile. */
    private void reread(boolean hard) {
        if (Scanner.prefs(this).getString("userId", null) == null) { askName(null); return; }
        Worker.wake(hard);
    }

    /** Called by the worker whenever something new is saved. Draws at most about once a second. */
    public void changed() {
        synchronized (clock) { if (waiting) return; waiting = true; }
        runOnUiThread(new Runnable() { public void run() {
            long since = System.currentTimeMillis() - drawn;
            Runnable now = new Runnable() { public void run() {
                synchronized (clock) { waiting = false; }
                if (!isFinishing() && !isDestroyed()) render();
            } };
            if (since >= 1200) now.run(); else { said(); clock.postDelayed(now, 1200 - since); }
        } });
    }

    @Override protected void onPause() { super.onPause(); if (drawn == 0) return; clock.removeCallbacks(minute); use(); since = 0; save(); Worker.close(this, this); }
    @Override protected void onResume() { super.onResume(); if (drawn == 0) return;
        clock.postDelayed(minute, 30000);
        since = System.currentTimeMillis();
        render();
        Worker.open(this, this);
    }

    // ---- the cookie ----
    private LinearLayout cookieBox;
    private long since; // from when the time in use is still to be counted
    private boolean asking;
    /** Counts the time the app is on screen, until the player was asked. */
    private void use() {
        SharedPreferences p = Scanner.prefs(this);
        long now = System.currentTimeMillis();
        if (since > 0 && !p.contains("cookie")) p.edit().putLong("openFor", Core.used(p.getLong("openFor", 0), since, now)).apply();
        since = now;
    }
    /** Asks once for a tip, after half an hour of use, and never while a good snipe is about to close. */
    private void cookie(final SharedPreferences p, Core.Player me, long now) {
        if (asking) { if ("tipped".equals(p.getString("cookie", ""))) { asking = false; cookieBox.removeAllViews(); } return; }
        if (p.contains("cookie") || me == null || p.getLong("openFor", 0) < Core.COOKIE_AFTER) return;
        String user = p.getString("userId", null);
        java.util.List<Core.Step> steps = Core.plan(Scanner.aims(p, now), me, 0, Scanner.hitCost(p, me)).steps;
        if (!Core.cookie(p.getLong("openFor", 0), false, user, p.contains("apiKey") && !Core.keyRefused && !user.equals(p.getString("tipsRead", "")), steps.isEmpty() ? 0 : steps.get(0).closes, now)) return;
        asking = true;
        cookieBox.removeAllViews();
        LinearLayout l = panel(cookieBox, null, GOLD);
        l.addView(text("Enjoying the app? Buy the dev a cookie! (5 BTC in game currency)", 15, TEXT));
        LinearLayout row = across();
        row.addView(button("Buy a cookie", new View.OnClickListener() { public void onClick(View v) {
            answered(p, "given");
            open(new Intent(Intent.ACTION_VIEW, Uri.parse(Core.ARTICLE)));
        } }), share(1));
        LinearLayout.LayoutParams right = share(1); right.leftMargin = dp(8);
        row.addView(button("No thanks", new View.OnClickListener() { public void onClick(View v) {
            answered(p, "closed");
            TextView bye = text("That's okay! If you change your mind, you can find it in Settings. Happy sniping!", 14, GREEN);
            bye.setPadding(dp(12), dp(8), dp(12), dp(8));
            cookieBox.addView(bye);
            clock.postDelayed(new Runnable() { public void run() { if (!asking) cookieBox.removeAllViews(); } }, 8000);
        } }), right);
        l.addView(row, below(8));
    }
    private void answered(SharedPreferences p, String how) {
        p.edit().putString("cookie", how).remove("openFor").apply();
        asking = false;
        cookieBox.removeAllViews();
    }

    /** The simple view leaves out the tabs for planning and trading. */
    private boolean hidden(int n) { return (n == BOUNTY || n == LEAGUE || n == GEAR || n == ECONOMY || n == STAFF || n == BUILD) && Scanner.prefs(this).getInt("simple", 0) == 1; }
    private void tab(int n) {
        if (hidden(n)) n = SNIPES;
        boolean moved = current != n;
        current = n;
        Worker.leagueFirst = n == LEAGUE;
        for (int i = 0; i < TABS.length; i++) {
            pages[i].setVisibility(i == n ? View.VISIBLE : View.GONE);
            int color = TAB_COLOR[i];
            tabs[i].setVisibility(hidden(i) ? View.GONE : View.VISIBLE);
            tabs[i].setTextColor(i == n ? color : DIM);
            tabs[i].setBackground(i == n ? box((color & 0xFFFFFF) | 0x26000000, color, color) : box(PANEL, LINE, 0));
            tabs[i].setSelected(i == n);
        }
        page();
        if (moved) scroll.scrollTo(0, 0);
        if (n == BOUNTY) readContracts();
    }

    /** Draws only the tab on screen. */
    private void page() {
        SharedPreferences p = Scanner.prefs(this);
        if (current == SNIPES) renderSnipes(p, Scanner.player(p));
        else if (current == BATTLES) renderBattles(p);
        else if (current == BOUNTY) renderBounty(p);
        else if (current == LEAGUE) renderLeague(p);
        else if (current == GEAR) { renderGear(p); renderFloors(p); renderDeal(p); renderFlips(p); renderMissed(p); renderCrafting(p); }
        else if (current == GROWTH) { renderGrowth(p); renderLog(p); }
        else if (current == ECONOMY) { renderSell(p); renderDiary(p); renderFactories(p); renderPriceAlerts(p); renderGoods(p); }
        else if (current == STAFF) { renderStaff(p); renderKeep(p); renderPlaces(p); renderTools(p); renderBoss(p); renderTrainer(p); renderTiers(p); }
        else if (current == BUILD) renderBuild(p);
        else renderSettings(p);
    }

    private void render() {
        if (drawn == 0) return;
        drawn = System.currentTimeMillis();
        SharedPreferences p = Scanner.prefs(this);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        battery.setVisibility(pm.isIgnoringBatteryOptimizations(getPackageName()) || p.getBoolean("batteryHidden", false) ? View.GONE : View.VISIBLE);
        for (Runnable r : choices) r.run();
        Core.Player me = Scanner.player(p);
        long now = System.currentTimeMillis();
        if (p.getString("userId", null) == null) strip.setText("Who are you in the game?");
        else if (me == null) strip.setText(p.getString("name", ""));
        else {
            int n = me.hitsAt(now);
            android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder();
            part(s, Core.exact(me.healthAt(now)) + "/" + Core.most(me.maxHealth) + " HP", GREEN);
            part(s, n + (n == 1 ? " HIT" : " HITS"), GOLD);
            part(s, Core.brief(Math.round(Scanner.usual(p, me).damageAt(now))) + " DMG", RED);
            limit(p);
            if (me.bars[1] != null) part(s, Core.exact(me.barAt(1, now)) + " EN", BLUE);
            strip.setText(s);
        }
        if (!Worker.answer.isEmpty()) { say(Worker.answer); Worker.answer = ""; }
        said();
        cookie(p, me, now);
        page();
    }
    /** The line under your health: what the worker is doing, or how fresh the data is. */
    private void said() {
        SharedPreferences p = Scanner.prefs(this);
        String doing = Worker.doing;
        long last = p.getLong("last", 0), next = p.getLong("next", 0);
        status.setText(!doing.isEmpty() ? doing : last == 0 ? p.getString("status", "") : "Battles read at " + Scanner.time(last) + (!Scanner.any(this) ? ". Alerts are off"
                : next > System.currentTimeMillis() ? ". Next alert check at " + Scanner.time(next) : ""));
    }
    private static void part(android.text.SpannableStringBuilder s, String text, int color) {
        if (s.length() > 0) s.append("   ");
        int from = s.length();
        s.append(Lang.tr(text));
        s.setSpan(new android.text.style.ForegroundColorSpan(color), from, s.length(), 0);
    }

    private static String left(long ms) {
        long m = ms / Scanner.MIN;
        return m < 1 ? "NOW" : m >= 60 ? (m / 60) + "h " + (m % 60) + "m" : m + "m";
    }
    private static String cap(String s) { return s.substring(0, 1).toUpperCase() + s.substring(1); }

    // ---- Snipes ----
    /** Fills the Snipes tab: the prizes you hold, then those your health covers, then the rest. */
    private void renderSnipes(final SharedPreferences p, final Core.Player me) {
        if (current != SNIPES) return;
        snipes.removeAllViews();
        planBox.removeAllViews();
        holding.removeAllViews();
        if (me != null) renderHolds(p, me);
        String problem = p.getString("badSnipes", "");
        if (!problem.isEmpty()) note(snipes, problem, RED);
        if (Core.keyRefused && p.contains("apiKey")) note(holding, "The game no longer accepts your API key. Make a new one in the game and add it in Settings.", RED);
        if (me == null || !p.contains("snipes")) { if (problem.isEmpty()) note(snipes, "Prizes appear here as they load.", TEXT); return; }
        final long now = System.currentTimeMillis();
        int rarity = p.getInt("filterRarity", 2), within = p.getInt("filterCloses", 60), most = p.getInt("filterDamage", 0);
        final int sort = p.getInt("filterSort", 0);
        java.util.List<JSONObject> reach = new java.util.ArrayList<JSONObject>(), far = new java.util.ArrayList<JSONObject>();
        final JSONObject holds = Scanner.json(p, "holds");
        final Bonus.Field field = Scanner.field(p, me);
        JSONObject reads;
        int unread = 0;
        try {
            reads = new JSONObject(p.getString("reads", "{}"));
            JSONArray pools = new JSONArray(p.getString("pools", "[]"));
            for (int i = 0; i < pools.length(); i++) {
                JSONObject o = pools.getJSONObject(i), r = reads.optJSONObject(o.getString("k"));
                long left = o.getLong("c") - now;
                if (left > 0 && (within == 0 || left <= within * Scanner.MIN) && (r == null || r.optInt("depth", 9) > rarity)) unread++;
            }
            JSONArray a = Scanner.prizes(p);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long left = o.getLong("c") - now;
                if (left < -2 * Scanner.MIN || Core.rarity(o.getString("i")) < rarity || (within > 0 && left > within * Scanner.MIN) || !Core.open(o, holds)) continue;
                if (most > 0 && o.getLong("d") > most || o.getLong("d") > Scanner.reach(p, field, o.optString("l"))) continue;
                else if (field.at(o.optString("l")).hitsFor(o.getLong("d")) <= me.hitsAt(o.getLong("c"))) reach.add(o);
                else far.add(o);
            }
        } catch (org.json.JSONException e) { return; }
        java.util.Comparator<JSONObject> order = new java.util.Comparator<JSONObject>() { public int compare(JSONObject x, JSONObject y) {
            if (sort == 2) return Long.compare(x.optLong("c"), y.optLong("c"));
            if (sort == 0) {
                int k = Double.compare(Scanner.gain(p, y, holds) / field.at(y.optString("l")).hitsFor(y.optLong("d")), Scanner.gain(p, x, holds) / field.at(x.optString("l")).hitsFor(x.optLong("d")));
                if (k != 0) return k;
            }
            return Long.compare(x.optLong("d"), y.optLong("d"));
        } };
        java.util.Collections.sort(reach, order); java.util.Collections.sort(far, order);
        java.util.List<JSONObject> open = new java.util.ArrayList<JSONObject>(reach);
        open.addAll(far);
        renderPlan(p, me, open, holds);
        if (unread > 0) note(snipes, unread + (unread == 1 ? " prize list is" : " prize lists are") + " not read yet" + ".", GOLD);
        section(p, "Within your health", GREEN, "No prize within " + Scanner.few(p) + " hits fits your health and filters right now.", reach, me, now, reads, holds);
        section(p, "Needs more health or food", GOLD, null, far, me, now, reads, holds);
        note(snipes, "Only prizes within " + Scanner.few(p) + " hits are read and shown. Change that under Most hits I will spend in Settings. How often they are read is also there.", DIM);
        note(snipes, "Hits count your damage bonus for the side named with it, such as your unit, alliance and orders. One hit can still be about 10% more or less. Prices with ~ come from Settings. The others are recent sales in the game.", DIM);
    }

    static final String[] RISK = {"CHECKING", "SAFE", "WATCH", "DANGER"};
    static final int[] RISK_COLOR = {DIM, GREEN, GOLD, RED};

    /** A small button that reads only this battle again. at is when it was last read, or 0. */
    private void checkNow(LinearLayout parent, final String link, long at) {
        long old = System.currentTimeMillis() - at;
        boolean busy = link.equals(Worker.checking);
        TextView t = label(busy ? "Checking" : at > 0 && old < Scanner.MIN ? "Just checked" : "Check now", 12, busy ? GOLD : BLUE);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(36)); t.setPadding(0, 0, dp(16), 0);
        t.setContentDescription(Lang.tr("Read only this battle again"));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Worker.check(link); } });
        parent.addView(t, new LinearLayout.LayoutParams(-2, -2));
    }

    /** Every prize held in an open battle and those just lost, whatever the filters, closing first. */
    private void renderHolds(SharedPreferences p, final Core.Player me) {
        final long now = System.currentTimeMillis();
        JSONObject holds = Scanner.json(p, "holds");
        JSONArray pools = Scanner.list(p, "pools");
        java.util.List<JSONObject> all = new java.util.ArrayList<JSONObject>();
        for (int i = 0; i < pools.length(); i++) {
            JSONObject h = holds.optJSONObject(pools.optJSONObject(i).optString("k"));
            if (h == null || !h.has("t")) continue;
            try { h.put("c", pools.optJSONObject(i).optLong("c")); } catch (org.json.JSONException e) { continue; }
            if (h.optLong("c") > now - 10 * Scanner.MIN) all.add(h);
        }
        if (all.isEmpty()) return;
        java.util.Collections.sort(all, new java.util.Comparator<JSONObject>() { public int compare(JSONObject x, JSONObject y) { return Long.compare(x.optLong("c"), y.optLong("c")); } });
        // What they are worth together, and how much of it looks safe now.
        double sum = 0, safe = 0, gone = 0;
        int held = 0;
        boolean danger = false;
        for (JSONObject h : all) {
            double v = Scanner.worth(p, h.optString("i"));
            if (h.optBoolean("gone")) { gone += v; continue; }
            held++; sum += v; danger |= h.optInt("risk") == Core.DANGER;
            if (h.optInt("risk") == Core.SAFE) safe += v;
        }
        double[] costs = Core.heldCosts(all, Scanner.json(Scanner.log(this), "fights:" + p.getString("userId", "")));
        double spent = 0;
        for (double c : costs) if (!Double.isNaN(c)) spent += c;
        LinearLayout box = panel(holding, "Prizes you hold (" + held + ")", danger || held < all.size() ? RED : BLUE);
        entry(box, "Total value", much(sum) + " coins", TEXT, GOLD, 16);
        entry(box, "Safe so far", much(safe) + " coins", DIM, GREEN, 14);
        entry(box, "Total cost", much(spent) + " coins", DIM, RED, 14);
        if (gone > 0) entry(box, "Lost, still open to win back", much(gone) + " coins", DIM, RED, 14);
        line(box, 6, 4);
        int n = 0;
        for (JSONObject h : all) {
            if (++n > 20) { note(box, "And " + (all.size() - 20) + " more.", DIM); break; }
            int k = Core.rarity(h.optString("i")), risk = h.optInt("risk"), cushion = h.optInt("cush");
            long closes = h.optLong("c"), lost = h.optLong("lost"), old = (now - h.optLong("at")) / Scanner.MIN;
            boolean out = h.optBoolean("gone"), likely = !out && risk == Core.DANGER && lost > 0 && lost < now; // the time it was to be lost has passed unread
            if (n > 1) line(box, 6, 4);
            LinearLayout r = across();
            LinearLayout name = column();
            name.addView(label(SHORT[k] + " " + Core.itemName(h.optString("i")), 14, out ? DIM : RARITY_COLOR[k]));
            name.addView(text(h.optString("t") + (h.optBoolean("w") ? ", whole battle" : ", this round"), 12, DIM));
            r.addView(name, share(1));
            LinearLayout state = column();
            TextView a = label(out ? "LOST" : likely ? "LIKELY LOST" : RISK[risk], 14, out || likely ? RED : RISK_COLOR[risk]), b = text((closes <= now ? "closing now" : "closes in " + left(closes - now)), 12, DIM);
            a.setGravity(Gravity.RIGHT); b.setGravity(Gravity.RIGHT); b.setSingleLine();
            state.addView(a); state.addView(b);
            r.addView(state, new LinearLayout.LayoutParams(dp(110), -2));
            LinearLayout one = column();
            one.setMinimumHeight(dp(48));
            one.addView(r);
            double scraps = Core.SCRAPS[k] * Scanner.scrapNow(p);
            one.addView(text("Worth " + much(Scanner.worth(p, h.optString("i"))) + " coins" + (scraps > 0 ? ", or " + much(scraps) + " as " + Core.SCRAPS[k] + " scraps" : ""), 13, out ? DIM : GOLD));
            double cost = costs[n - 1], left = Scanner.worth(p, h.optString("i")) - cost;
            one.addView(text(Double.isNaN(cost) ? "Cost not known yet" : "Cost " + much(cost) + " coins" + (out ? ", spent" : ", so " + (left < 0 ? "-" : "+") + much(Math.abs(left)) + " if you keep it"), 13, Double.isNaN(cost) ? DIM : out || left < 0 ? RED : GREEN));
            StringBuilder s = new StringBuilder();
            if (out) {
                s.append("Lost by ").append(Scanner.time(h.optLong("lostAt"))).append(".");
                int hits = Scanner.field(p, me).at(h.optString("l")).hitsFor(h.optLong("back"));
                if (h.optLong("back") <= 0) s.append(" It is out of reach now.");
                else s.append(" To win it back: ").append(Core.need(h.optLong("back"))).append(" damage, ").append(hits).append(hits == 1 ? " hit." : " hits.");
            } else if (likely) s.append("It was to be lost at about ").append(Scanner.time(lost)).append(" and has not been read since.");
            else if (!h.has("cush")) s.append("Not read closely yet.");
            else {
                s.append(cushion == 1 ? "Lost if 1 player passes you." : "Lost if " + cushion + " players pass you.");
                if (h.optLong("gap") > 0) s.append(" The next needs ").append(Core.need(h.optLong("gap"))).append(" damage.");
                if (h.optInt("near") > 0) s.append(" ").append(h.optInt("near")).append(h.optInt("near") == 1 ? " is" : " are").append(" within ").append(Core.need(Math.round(3 * Scanner.field(p, me).at(h.optString("l")).perHit()))).append(" damage of you, about 3 hits.");
                if (risk == Core.CHECKING) s.append(" Their pace shows after the next reading.");
                else if (risk == Core.DANGER) s.append(" At this pace, lost at about ").append(Scanner.time(lost)).append(".");
                else s.append(h.optInt("gain") == 0 ? " Nobody is on pace to pass you before it closes." : " " + h.optInt("gain") + (h.optInt("gain") == 1 ? " is" : " are") + " on pace to pass you before it closes.");
                s.append(" ").append(Scanner.safer(h, me));
            }
            if (old >= 3) s.append(" Read ").append(old).append("m ago.");
            one.addView(text(s.toString(), 13, out || risk == Core.DANGER ? TEXT : DIM));
            if (h.has("was")) { int w = Core.rarity(h.optString("was")); one.addView(text("You lost the " + Core.RARITY[w].toLowerCase(java.util.Locale.ENGLISH) + " " + Core.itemName(h.optString("was")).toLowerCase(java.util.Locale.ENGLISH) + " here by " + Scanner.time(h.optLong("wasAt")) + ".", 13, RED)); }
            checkNow(one, h.optString("l"), h.optLong("at"));
            one.setOnClickListener(opens(h.optString("l")));
            box.addView(one);
        }
        note(box, "Based on how fast players behind you gained in the last minutes. Someone new can still hit hard at the end, so SAFE is not a promise. Rounds can also run past the time shown.", DIM);
        note(box, "Cost is the ammo and gear wear of your hits. A round prize carries its round's hits, and a battle prize the rest. When one battle gives you both, they share that round's cost.", DIM);
        note(box, "Worth is what a new piece sells for, from recent sales if you use an API key, or else the gear prices in Settings. Stats can move it up or down.", DIM);
    }

    /** The best set of prizes for the health to spend, after ammo, gear wear and any prize given up. */
    private void renderPlan(final SharedPreferences p, Core.Player me, java.util.List<JSONObject> open, JSONObject holds) {
        double each = Scanner.hitCost(p, me);
        java.util.List<Core.Aim> aims = Scanner.aims(p, open, holds);
        int health = p.getInt("planHealth", 0);
        Core.Plan plan = Core.plan(aims, me, health, each);
        String cost = "Each hit costs about " + String.format(java.util.Locale.ENGLISH, "%.2f", each) + " coins in ammo and gear wear, or " + String.format(java.util.Locale.ENGLISH, "%.2f", each / Math.max(1, Scanner.usual(p, me).perHit()) * 1000) + " for each 1,000 damage. " + Scanner.usual(p, me).spread();
        if (plan.steps.isEmpty()) {
            note(planBox, aims.isEmpty() ? "No prizes fit your filters yet." : health > 0 ? "No prize is worth it for that much health."
                    : "No prize pays with the health you will have in time. Type a higher number in Health to spend to plan with food.", TEXT);
            note(planBox, cost, DIM);
            return;
        }
        LinearLayout sum = across();
        fact(sum, "Profit", "+" + String.format(java.util.Locale.ENGLISH, "%.1f", plan.net), GREEN);
        long damage = 0;
        for (Core.Step s : plan.steps) damage += s.damage;
        fact(sum, "Damage", Core.brief(damage), TEXT);
        fact(sum, "Hits", String.valueOf(plan.hits), GOLD);
        final long now = System.currentTimeMillis();
        double needs = plan.hits * me.healthPerHit(), got = me.healthAt(now);
        fact(sum, health > 0 ? "To spend" : "Health now", health > 0 ? String.valueOf(health) : Core.exact(got), RED);
        planBox.addView(sum, below(8));
        if (health <= 0) note(planBox, "The whole plan uses " + Core.exact(needs) + " health." + (got >= needs ? " You have enough now." : " You have " + Core.exact(got) + " now and get " + Core.exact(me.regen) + " an hour, so each prize says from when you can go for it."), got >= needs ? DIM : GOLD);
        JSONObject reads = Scanner.json(p, "reads");
        int n = 0, used = 0;
        for (Core.Step s : plan.steps) {
            if (++n > 12) { note(planBox, "And " + (plan.steps.size() - 12) + " more.", DIM); break; }
            line(planBox, 4, 0);
            LinearLayout r = across();
            r.setMinimumHeight(dp(52));
            r.addView(number(String.valueOf(n), 14, DIM), new LinearLayout.LayoutParams(dp(26), -2));
            LinearLayout what = column();
            for (Core.Aim a : s.aims) {
                int k = Core.rarity(a.row.optString("i"));
                what.addView(label(Core.RARITY[k] + " " + Core.itemName(a.row.optString("i")) + (a.whole ? " (battle)" : " (round)"), 14, RARITY_COLOR[k]));
            }
            TextView where = text(s.aims.get(0).row.optString("t"), 12, DIM);
            where.setSingleLine(); where.setEllipsize(TextUtils.TruncateAt.END);
            what.addView(where);
            java.util.Set<String> said = new java.util.HashSet<String>();
            for (Core.Aim a : s.aims) { String have = Core.heldBeside(a.row, holds); if (said.add(have + a.whole)) holdNote(what, have, a.whole); }
            r.addView(what, share(1));
            LinearLayout by = column();
            by.setGravity(Gravity.RIGHT);
            TextView hits = number(s.hits + (s.hits == 1 ? " hit" : " hits"), 14, TEXT);
            hits.setGravity(Gravity.RIGHT);
            by.addView(hits);
            TextView need = text(Core.need(s.damage) + " dmg", 13, GOLD), when = text("by " + Scanner.time(s.closes), 12, DIM);
            need.setGravity(Gravity.RIGHT); when.setGravity(Gravity.RIGHT);
            by.addView(need);
            used += s.hits;
            long ready = health > 0 ? 0 : me.readyAt(used);
            if (ready > now) { TextView from = text("from " + Scanner.time(ready), 12, GOLD); from.setGravity(Gravity.RIGHT); by.addView(from); }
            by.addView(when);
            JSONObject seen = reads.optJSONObject(s.aims.get(0).row.optString("k"));
            checkNow(what, s.aims.get(0).battle, seen == null ? 0 : seen.optLong("at"));
            r.addView(by, new LinearLayout.LayoutParams(-2, -2));
            r.setOnClickListener(opens(s.aims.get(0).battle));
            planBox.addView(r);
        }
        note(planBox, cost + " So watch the damage rather than the hits: stop once you have done it. Other players can still pass you, so hit late and check the battle first.", DIM);
    }
    private void fact(LinearLayout parent, String name, String value, int color) {
        LinearLayout l = column();
        l.addView(label(name, 12, DIM));
        l.addView(number(value, 18, color));
        parent.addView(l, share(1));
    }

    private static final int HITS_W = 74, CLOSES_W = 62, COINS_W = 48;
    private TextView cell(TextView t, LinearLayout r, int width) { t.setGravity(Gravity.RIGHT); r.addView(t, new LinearLayout.LayoutParams(dp(width), -2)); return t; }

    /** Says that a better prize would replace the one held in the same list. */
    private void holdNote(LinearLayout box, String have, boolean whole) {
        if (!have.isEmpty()) box.addView(text("You would win this instead of the " + Core.RARITY[Core.rarity(have)].toLowerCase(java.util.Locale.ENGLISH) + " " + Core.itemName(have).toLowerCase(java.util.Locale.ENGLISH) + (whole ? ": the whole battle gives one prize." : ": each round gives one prize."), 12, BLUE));
    }

    private void section(SharedPreferences p, String title, int color, String empty, java.util.List<JSONObject> rows, Core.Player me, long now, JSONObject reads, JSONObject holds) {
        if (rows.isEmpty() && empty == null) return;
        LinearLayout box = panel(snipes, title + (rows.isEmpty() ? "" : " (" + rows.size() + ")"), color);
        Bonus.Field field = Scanner.field(p, me);
        if (rows.isEmpty()) { note(box, empty, TEXT); return; }
        LinearLayout h = across();
        h.addView(label("Prize", 12, DIM), share(1));
        cell(label("Hits", 12, DIM), h, HITS_W); cell(label("Closes", 12, DIM), h, CLOSES_W); cell(label("Coins", 12, DIM), h, COINS_W);
        box.addView(h);
        for (int i = 0; i < Math.min(30, rows.size()); i++) {
            JSONObject o = rows.get(i), read = reads.optJSONObject(o.optString("k"));
            String code = o.optString("i");
            int k = Core.rarity(code);
            long d = o.optLong("d"), left = o.optLong("c") - now, old = read == null ? 0 : (now - read.optLong("at", now)) / Scanner.MIN;
            line(box, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            View mark = new View(this);
            mark.setBackgroundColor(RARITY_COLOR[k]);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(3), dp(36));
            mp.rightMargin = dp(8);
            r.addView(mark, mp);
            LinearLayout name = column();
            name.addView(label(SHORT[k] + " " + Core.itemName(code), 14, RARITY_COLOR[k]));
            String bonus = field.says(o.optString("l"), o.optString("t"));
            Core.Player here = field.at(o.optString("l"));
            TextView where = text(o.optString("t") + (o.optBoolean("w") ? ", whole battle" : ", this round") + (bonus.isEmpty() ? "" : ", " + bonus) + (old >= 5 ? ", read " + old + "m ago" : ""), 12, DIM);
            where.setMaxLines(3); where.setEllipsize(TextUtils.TruncateAt.END);
            name.addView(where);
            holdNote(name, Core.heldBeside(o, holds), o.optBoolean("w"));
            checkNow(name, o.optString("l"), read == null ? 0 : read.optLong("at"));
            r.addView(name, share(1));
            LinearLayout hits = column();
            TextView a = number(String.valueOf(d <= here.attack * 0.5 ? 1 : here.hitsFor(d)), 15, TEXT), b = text(Core.need(d) + " dmg", 12, DIM);
            a.setGravity(Gravity.RIGHT); b.setGravity(Gravity.RIGHT); b.setSingleLine();
            hits.addView(a); hits.addView(b);
            r.addView(hits, new LinearLayout.LayoutParams(dp(HITS_W), -2));
            LinearLayout time = column();
            TextView in = number(left(left), 13, left <= 15 * Scanner.MIN ? RED : left <= 30 * Scanner.MIN ? GOLD : TEXT), at = text(Scanner.time(o.optLong("c")), 12, DIM);
            in.setGravity(Gravity.RIGHT); at.setGravity(Gravity.RIGHT); at.setSingleLine();
            time.addView(in); time.addView(at);
            r.addView(time, new LinearLayout.LayoutParams(dp(CLOSES_W), -2));
            double sold = Scanner.salePrice(p, code);
            double price = Scanner.gearPrice(p, k);
            cell(number(sold > 0 ? String.format(java.util.Locale.ENGLISH, "%.1f", sold) : price > 0 ? "~" + String.format(java.util.Locale.ENGLISH, "%.1f", price) : "?", 13, GOLD), r, COINS_W);
            r.setOnClickListener(opens(o.optString("l")));
            box.addView(r);
        }
        if (rows.size() > 30) note(box, "And " + (rows.size() - 30) + " more. Use the filters to narrow the list.", DIM);
    }

    // ---- Battles ----
    private void renderBattles(SharedPreferences p) {
        list.removeAllViews();
        Core.Player me = Scanner.player(p);
        LinearLayout box = panel(list, "Open battles, closing first", RED);
        try {
            Bonus.Field field = Scanner.field(p, me);
            JSONArray a = new JSONArray(p.getString("list", "[]")), rows = Scanner.prizes(p);
            JSONObject holds = Scanner.json(p, "holds");
            java.util.Map<String, java.util.List<JSONObject>> prizes = new java.util.HashMap<String, java.util.List<JSONObject>>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject o = rows.getJSONObject(i);
                if (!Core.open(o, holds) || o.optLong("d") > Scanner.reach(p, field, o.optString("l"))) continue;
                if (!prizes.containsKey(o.optString("l"))) prizes.put(o.optString("l"), new java.util.ArrayList<JSONObject>());
                prizes.get(o.optString("l")).add(o);
            }
            long now = System.currentTimeMillis();
            boolean first = true;
            java.util.Set<String> ours = p.getInt("battlesAll", 0) == 1 ? null : Scanner.friends(p);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long left = o.getLong("c") - now;
                if (left < -10 * Scanner.MIN || ours != null && !ours.contains(o.optString("x")) && !ours.contains(o.optString("y"))) continue;
                if (!first) line(box, 3, 3);
                first = false;
                LinearLayout r = across();
                r.setMinimumHeight(dp(52));
                LinearLayout name = column();
                TextView t = label(o.getString("t"), 14, TEXT);
                name.addView(t);
                String bonus = field == null ? "" : field.says(o.optString("l"), o.optString("t"));
                if (!bonus.isEmpty()) name.addView(text("Your damage: " + bonus, 12, DIM));
                java.util.List<JSONObject> got = prizes.get(o.getString("l"));
                if (got != null && me != null) {
                    java.util.Collections.sort(got, new java.util.Comparator<JSONObject>() { public int compare(JSONObject x, JSONObject y) { return Long.compare(x.optLong("d"), y.optLong("d")); } });
                    android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder();
                    java.util.Set<Integer> done = new java.util.HashSet<Integer>();
                    for (JSONObject z : got) {
                        int k = Core.rarity(z.optString("i")), n = field.at(o.optString("l")).hitsFor(z.optLong("d"));
                        if (done.add(k)) part(s, SHORT[k] + " " + n + " (" + Core.brief(z.optLong("d")) + ")", RARITY_COLOR[k]);
                    }
                    TextView v = text("", 12, DIM);
                    v.setText(s);
                    name.addView(v);
                }
                r.addView(name, share(1));
                LinearLayout side = column();
                TextView in = number(left(left), 14, left <= 15 * Scanner.MIN ? RED : left <= 30 * Scanner.MIN ? GOLD : TEXT), score = text(o.getString("s"), 12, DIM);
                in.setGravity(Gravity.RIGHT); score.setGravity(Gravity.RIGHT);
                side.addView(in); side.addView(score);
                r.addView(side, new LinearLayout.LayoutParams(dp(84), -2));
                r.setOnClickListener(opens(o.optString("l")));
                box.addView(r);
            }
            if (first) note(box, a.length() > 0 && ours != null ? "No open battle has your country or an ally in it right now." : "Battles appear here once they are loaded.", DIM);
        } catch (org.json.JSONException ignored) { }
        note(list, "The colored numbers are the hits, and in brackets the damage, needed for the cheapest prize of each rarity, in the round or the whole battle.", DIM);
    }

    // ---- Bounty ----
    private LinearLayout bountyBox, contractBox;
    private String contractsSaid = ""; private boolean readingContracts;
    private void renderBounty(SharedPreferences p) {
        bountyBox.removeAllViews();
        Core.Player me = Scanner.player(p);
        long now = System.currentTimeMillis();
        if (me == null) { note(bountyBox, "Bounties appear here once your player is loaded.", DIM); return; }
        java.util.List<Bounty.Offer> all = Scanner.bounties(p, me, now);
        int good = 0;
        for (Bounty.Offer o : all) if (o.worth()) good++;
        if (all.isEmpty()) note(bountyBox, "No battle pays a bounty right now.", DIM);
        else {
            Bounty.Offer b = all.get(0);
            bountyBox.addView(text(b.against ? "Every open bounty is against your country or its friends." : good == 0 ? "No bounty covers your hits right now." : good == 1 ? "1 bounty covers your hits. Go now." : good + " bounties cover your hits. Go for the first one.", 15, good > 0 ? GREEN : GOLD), below(4));
            note(bountyBox, "A hit costs you " + number4(b.cost) + " and brings " + number4(b.cases) + " in cases. Gear prizes come on top.", DIM);
            four(bountyBox, new String[]{"Per 1K", "Left", "A hit pays", "After costs"}, DIM, -1);
        }
        for (final Bounty.Offer o : all) {
            line(bountyBox, 4, 4);
            LinearLayout c = column(), r = across();
            c.setMinimumHeight(dp(56));
            r.addView(text("For " + o.side, 14, o.against ? RED : TEXT), share(1));
            long left = o.closes - now;
            r.addView(number(left(left), 13, left <= 15 * Scanner.MIN ? RED : left <= 30 * Scanner.MIN ? GOLD : TEXT), new LinearLayout.LayoutParams(-2, -2));
            c.addView(r);
            c.addView(text(o.title + (o.bonus != 0 ? ", your damage " + (o.bonus > 0 ? "+" : "") + Math.round(o.bonus) + "%" : ""), 12, DIM));
            four(c, new String[]{Scanner.number(o.rate), String.format(java.util.Locale.ENGLISH, "%,d", Math.round(o.pool)), number4(o.pays), (o.net() > 0 ? "+" : "") + number4(o.net())}, TEXT, o.net() >= 0 && !o.against ? 3 : -1);
            c.addView(text(o.against ? "Against your country or its friends" : o.now == 0 ? "No health for a hit now. " + o.most() + " hits empty the pool" : "Your " + o.now + (o.now == 1 ? " hit now: about " : " hits now: about ") + two(o.take()) + " coins. " + String.format(java.util.Locale.ENGLISH, "%,d", o.most()) + " hits empty the pool", 12, o.against ? RED : DIM));
            c.setOnClickListener(opens(o.link));
            bountyBox.addView(c);
        }
        if (!all.isEmpty()) note(bountyBox, "Everyone on that side takes from the same pool, so a small one can be gone before you arrive. Tap a bounty to open the battle.", DIM);
        contractBox.removeAllViews();
        if (!contractsSaid.isEmpty()) note(contractBox, contractsSaid, GOLD);
        JSONArray a = Scanner.list(p, "contracts"), list = Scanner.list(p, "list");
        boolean any = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i), at = null;
            if (o.optLong("e") < now) continue;
            for (int j = 0; j < list.length(); j++) if (list.optJSONObject(j).optString("b").equals(o.optString("b"))) at = list.optJSONObject(j);
            String t = at == null ? "" : at.optString("t");
            int vs = t.indexOf(" vs ");
            if (any) line(contractBox, 4, 4);
            any = true;
            LinearLayout r = across();
            r.addView(text(vs < 0 ? "Battle" : "For " + (o.optBoolean("a") ? t.substring(0, vs) : t.substring(vs + 4)), 14, TEXT), share(1));
            r.addView(number(left(o.optLong("e") - now), 13, RED), new LinearLayout.LayoutParams(-2, -2));
            contractBox.addView(r);
            double d = o.optDouble("d");
            contractBox.addView(text(Core.brief(Math.round(d)) + " damage for " + Math.round(d / 1000 * o.optDouble("k")) + " coins, " + Scanner.number(o.optDouble("k")) + " per 1K" + (o.optBoolean("p") ? ". Only for units with a good reputation" : ""), 12, DIM));
            r.setOnClickListener(opens(Core.LINK + o.optString("b")));
        }
        if (!any && contractsSaid.isEmpty()) note(contractBox, "No contract is up for auction right now.", DIM);
        note(contractBox, "Countries auction these to units for 5 to 25 minutes, and the unit must do all of the damage. Bids are made in the game.", DIM);
    }
    private static String number4(double v) { return String.format(java.util.Locale.ENGLISH, Math.abs(v) < 0.1 ? "%.3f" : "%.2f", v); }
    /** Reads the auctions when the tab is opened, at most once a minute. */
    private void readContracts() {
        final SharedPreferences p = Scanner.prefs(this);
        if (readingContracts || System.currentTimeMillis() - p.getLong("contractsAt", 0) < 60000) return;
        readingContracts = true;
        new Thread(new Runnable() { public void run() {
            String bad = "";
            long now = System.currentTimeMillis();
            try { p.edit().putString("contracts", Bounty.contracts((JSONObject) new Core(Core.NET).call("mercenaryContractAuction.getPaginatedAuctions", new JSONObject().put("limit", 50)), now).toString()).putLong("contractsAt", now).apply(); }
            catch (Exception e) { bad = "Could not load the contracts."; }
            final String said = bad;
            runOnUiThread(new Runnable() { public void run() { readingContracts = false; contractsSaid = said; if (!isFinishing() && !isDestroyed() && current == BOUNTY) page(); } });
        } }).start();
    }

    // ---- League ----
    private void buildLeague(final SharedPreferences p) {
        leagueBox = column();
        pages[LEAGUE].addView(leagueBox);
        LinearLayout box = panel(pages[LEAGUE], "Your group this week", BLUE);
        leagueNote = column();
        box.addView(leagueNote);
        rivals = new EditText(this);
        rivals.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        style(rivals, "Names, separated by commas", "Names of the other players in your league group");
        rivals.setSingleLine(false);
        rivals.setMinLines(3);
        rivals.setGravity(Gravity.TOP);
        rivals.setPadding(dp(10), dp(8), dp(10), dp(8));
        JSONArray known = Scanner.league(this).optJSONArray("rivals");
        StringBuilder s = new StringBuilder();
        for (int i = 0; known != null && i < known.length(); i++) s.append(i == 0 ? "" : ", ").append(known.optJSONObject(i).optString("name"));
        rivals.setText(s.toString());
        box.addView(rivals, below(8));
        box.addView(button("Paste league", new View.OnClickListener() { public void onClick(View v) { pasteLeague(); } }), below(8));
        box.addView(button("Save names", new View.OnClickListener() { public void onClick(View v) {
            pastedNote = "";
            Scanner.leagueNames(MainActivity.this, Core.names(rivals.getText().toString()));
            if (Scanner.any(MainActivity.this)) Scanner.start(MainActivity.this);
            render();
            reread(false);
        } }), below(8));
        LinearLayout pay = panel(pages[LEAGUE], "Group rewards", GOLD);
        note(pay, "The whole group shares one multiplier, set by the group's level. Type the level the game shows beside the countdown. Fill in the coins only if they differ from the app's.", DIM);
        LinearLayout r = new LinearLayout(this);
        leagueLevel = field(groupLevel(p, "leagueLevel"), "Automatic", "Level of your league group", 3, new Number() { public void changed(int v) { groupLevel(p, "leagueLevel", v); } });
        r.addView(named("Group level", leagueLevel), share(1));
        LinearLayout.LayoutParams lp = share(1);
        lp.leftMargin = dp(8);
        r.addView(named("1st place coins", field(groupLevel(p, "leagueFirst"), "Automatic", "Coins the game shows for first place", 5, new Number() { public void changed(int v) { groupLevel(p, "leagueFirst", v); } })), lp);
        pay.addView(r, below(8));
    }
    /** Takes the names and the level from copied text. The clipboard is read only when the button is tapped. */
    private void pasteLeague() {
        android.content.ClipboardManager board = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        android.content.ClipData clip = board == null ? null : board.getPrimaryClip();
        CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).coerceToText(this);
        fillLeague(text == null ? "" : text.toString());
    }
    private void fillLeague(String text) {
        SharedPreferences p = Scanner.prefs(this);
        java.util.List<String> names = Core.pasted(text, p.getString("name", ""));
        int level = Core.pastedLevel(text);
        if (names.isEmpty()) pastedNote = "No names found in what you copied. Copy the names, or the text of the League page, first.";
        else {
            StringBuilder s = new StringBuilder();
            for (String n : names) s.append(s.length() == 0 ? "" : ", ").append(n);
            rivals.setText(s.toString());
            if (level > 0) leagueLevel.setText(String.valueOf(level));
            pastedNote = "Found " + names.size() + (names.size() == 1 ? " name" : " names") + (level > 0 ? " and level " + level : "") + ". Check them, then tap Save names."
                    + (names.size() < 9 ? " A full group has 9 rivals. Names made only of digits may be missing." : names.size() > 9 ? " A group has 9 rivals at most, so remove what is not a name." : "");
        }
        renderLeague(p);
    }

    /** What was typed about this week's group. It is forgotten when a new league starts. */
    private static int groupLevel(SharedPreferences p, String key) { return p.getLong(key + "At", 0) == Core.weekStart(System.currentTimeMillis()) ? p.getInt(key, 0) : 0; }
    private void groupLevel(SharedPreferences p, String key, int v) {
        p.edit().putInt(key, v).putLong(key + "At", Core.weekStart(System.currentTimeMillis())).apply();
        if (current == LEAGUE) renderLeague(p);
    }

    private static String nth(int n) { return n + (n == 1 ? "st" : n == 2 ? "nd" : n == 3 ? "rd" : "th"); }

    private void renderLeague(final SharedPreferences p) {
        leagueBox.removeAllViews(); leagueNote.removeAllViews();
        long now = System.currentTimeMillis(), end = Core.weekStart(now) + 7 * Core.DAY;
        Core.Player me = Scanner.player(p);
        JSONObject o = Scanner.league(this);
        JSONArray lost = o.optJSONArray("lost"), ask = o.optJSONArray("ask");
        java.util.List<Core.Rival> all = me == null ? new java.util.ArrayList<Core.Rival>() : Scanner.group(this, me, now);
        note(leagueNote, "War Era's public data does not say who is in your group, so type the names once a week, from the League tab on your profile in the game. Groups change every Monday at 00:00 UTC, and the list then starts empty.", DIM);
        note(leagueNote, "Quicker: copy the names, or the text of that page, and tap Paste league.", DIM);
        if (!pastedNote.isEmpty()) note(leagueNote, pastedNote, GOLD);
        if (ask != null && ask.length() > 0) note(leagueNote, "Looking up " + ask.length() + (ask.length() == 1 ? " name…" : " names…"), GOLD);
        for (int i = 0; lost != null && i < lost.length(); i++) note(leagueNote, "No player is called \"" + lost.optString(i) + "\". Check the spelling: 0 and O, or I and l, are easy to mix up.", RED);
        if (all.size() < 2) {
            LinearLayout box = panel(leagueBox, "Weekly league", BLUE);
            note(box, me == null ? "Your league appears here once your stats are loaded." : "Add the players in your group below. The app then follows their damage, build and gear, and works out what each place takes.", TEXT);
            return;
        }
        Core.Rival mine = null;
        for (Core.Rival r : all) if (r.me) mine = r;
        final int place = Core.place(all);
        double each = Scanner.hitCost(p, me);
        int myHits = Core.hitsUntil(me, now, end);
        double myMost = myHits * me.perHit();

        LinearLayout box = panel(leagueBox, "Weekly league", BLUE);
        LinearLayout sum = across();
        fact(sum, "Your place", nth(place) + " of " + all.size(), place <= 3 ? GOLD : TEXT);
        fact(sum, "Damage", Core.brief(Math.round(mine.week)), TEXT);
        fact(sum, "Ends in", (end - now >= Core.DAY ? (end - now) / Core.DAY + "d " + (end - now) % Core.DAY / Core.HOUR + "h" : left(end - now)), TEXT);
        box.addView(sum, below(8));
        if (all.size() < 10) note(box, "You entered " + (all.size() - 1) + " of 9 rivals. Places can be wrong until all are in.", GOLD);
        long keep = Core.forPlace(all, place, Core.AT_PACE, now, end), sure = Core.forPlace(all, place, Core.AT_MOST, now, end);
        note(box, "To still be " + nth(place) + " at the end: " + (keep == 0 ? "nothing more, if everyone keeps their pace." : me.needText(keep) + " more, if everyone keeps their pace."), keep == 0 ? GREEN : TEXT);
        note(box, sure == 0 ? "Nobody behind you can catch up any more, even with all their health and food." : "To be out of everyone's reach: " + me.needText(sure) + " more." + (sure > myMost ? " That is more than your health and food allow." : ""), sure == 0 ? GREEN : TEXT);
        for (int k = place - 1; k >= 1; k = k > 1 ? 1 : 0) {
            long d = Core.forPlace(all, k, Core.NOW, now, end), by = Core.enoughAt(me, d, now, end);
            note(box, "To pass " + nth(k) + " now: " + me.needText(d) + ". " + (by == 0 ? "Your health and food do not allow that before the end." : by == now ? "You have the health and food for it now." : "Your health and food allow that from " + Scanner.day(by) + "."), TEXT);
        }
        note(box, "Until the end you can do about " + Core.need(Math.round(myMost)) + " more damage (" + myHits + " hits) with all your health and food. Your pace is " + Core.brief(Math.round(mine.pace * Core.DAY)) + " a day.", DIM);

        LinearLayout t = panel(leagueBox, "What each place takes", GOLD);
        int typed = groupLevel(p, "leagueLevel"), level = typed > 0 ? typed : Core.groupLevel(all);
        final double times = Core.times(level, groupLevel(p, "leagueFirst"));
        note(t, "Level " + level + " group: rewards x" + String.format(java.util.Locale.ENGLISH, "%.2f", times) + "." + (typed > 0 ? "" : " The level is a guess from the players' average. Type the real one below."), typed > 0 ? TEXT : GOLD);
        LinearLayout h = across();
        h.addView(label("Place", 12, DIM), share(1));
        cell(label("Pays", 12, DIM), h, 62); cell(label("Take now", 12, DIM), h, 82); cell(label("Hold to end", 12, DIM), h, 88);
        t.addView(h);
        double c1 = Scanner.price(p, "case1"), c2 = Scanner.price(p, "case2"), best = 0;
        int bestPlace = 0;
        for (int k = 8; k >= 1; k--) {
            double pays = pays(times, k, c1, c2);
            long hold = Core.forPlace(all, k, Core.AT_PACE, now, end);
            double net = pays - me.hitsFor(hold) * each * (hold == 0 ? 0 : 1);
            if (hold <= myMost && net > best) { best = net; bestPlace = k; }
        }
        for (int k = 1; k <= 8; k++) {
            long take = Core.forPlace(all, k, Core.NOW, now, end), hold = Core.forPlace(all, k, Core.AT_PACE, now, end);
            boolean far = hold > myMost;
            line(t, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            LinearLayout name = column();
            name.addView(label(nth(k), 14, k == place ? GREEN : k <= 3 ? GOLD : TEXT));
            if (k == place) name.addView(text("you", 12, GREEN));
            else if (far) name.addView(text("too far", 12, RED));
            else if (k == bestPlace) name.addView(text("best value", 12, GOLD));
            r.addView(name, share(1));
            int cases = Core.prize(Core.CASES1 * times, Core.LEAGUE_CASES, k), elite = Core.prize(Core.ELITE1 * times, Core.LEAGUE_ELITE, k);
            two(r, amount(pays(times, k, c1, c2)), cases + elite == 0 ? "" : cases + (elite > 0 ? "+" + elite : "") + " cases", 62, TEXT);
            two(r, take == 0 ? "0" : Core.need(take), take == 0 ? "" : Core.need(me.hitsFor(take)) + (me.hitsFor(take) == 1 ? " hit" : " hits"), 82, take == 0 ? GREEN : TEXT);
            two(r, hold == 0 ? "0" : Core.need(hold), hold == 0 ? "" : Core.need(me.hitsFor(hold)) + (me.hitsFor(hold) == 1 ? " hit" : " hits"), 88, hold == 0 ? GREEN : far ? RED : TEXT);
            t.addView(r);
        }
        if (bestPlace > 0) note(t, "Best value: " + nth(bestPlace) + ", worth about " + amount(best) + " coins after ammo and gear wear.", GOLD);
        note(t, "Pays is in coins, with cases at today's price. Take now is the damage to be there this moment. Hold to end also covers what the others will add at their pace. Hits are averages, so watch the damage.", DIM);

        LinearLayout g = panel(leagueBox, "Your rivals", RED);
        int n = 0;
        for (Core.Rival r : all) {
            n++;
            if (n > 1) line(g, 5, 4);
            rival(g, r, mine, n, me, now, end);
        }
        note(g, "Tap a player for their build and gear. DANGER: passes you before the end at both paces. WATCH: could, by spending all health and food. SAFE: cannot. The most a player can do assumes cooked fish, their gear now and no battle bonus, so it is an estimate.", DIM);
    }

    /** Coins and cases of a place at today's prices. */
    private static double pays(double times, int k, double case1, double case2) {
        return Core.prize(Core.COINS1 * times, Core.LEAGUE_COINS, k) + Core.prize(Core.CASES1 * times, Core.LEAGUE_CASES, k) * case1 + Core.prize(Core.ELITE1 * times, Core.LEAGUE_ELITE, k) * case2;
    }
    private void two(LinearLayout r, String top, String under, int width, int color) {
        LinearLayout l = column();
        TextView a = number(top, 13, color);
        a.setGravity(Gravity.RIGHT);
        l.addView(a);
        if (!under.isEmpty()) { TextView b = text(under, 12, DIM); b.setGravity(Gravity.RIGHT); l.addView(b); }
        r.addView(l, new LinearLayout.LayoutParams(dp(width), -2));
    }

    private void rival(LinearLayout g, final Core.Rival r, Core.Rival mine, int n, Core.Player me, long now, long end) {
        final String key = "league " + r.id;
        LinearLayout top = across();
        top.setMinimumHeight(dp(48));
        LinearLayout name = column();
        name.addView(text(n + ". " + r.name, 14, r.me ? GREEN : TEXT));
        long gap = Math.round(r.week - mine.week);
        String lv = r.p == null || r.p.level == 0 ? "" : "Level " + r.p.level + ", ";
        name.addView(text(r.me ? lv + "you" : lv + (gap >= 0 ? Core.need(gap) + " ahead" : Core.need(-gap) + " behind"), 12, DIM));
        top.addView(name, share(1));
        int risk = r.me ? 0 : Core.threat(mine, r, now, end);
        two(top, Core.brief(Math.round(r.week)), Core.brief(Math.round(r.pace * Core.DAY)) + "/day", 74, TEXT);
        cell(label(r.me ? "" : r.week > mine.week ? "AHEAD" : RISK[risk], 13, r.week > mine.week ? BLUE : RISK_COLOR[risk]), top, 66);
        g.addView(top);
        if (r.me) return;
        long meets = r.week > mine.week ? Core.meet(r, mine, now, end) : Core.meet(mine, r, now, end);
        if (meets > 0) note(g, (r.week > mine.week ? "At both paces you pass them " : "At both paces they pass you ") + Scanner.day(meets) + ".", r.week > mine.week ? GREEN : RED);
        final LinearLayout more = column();
        if (r.p == null) note(more, "Not read yet.", DIM);
        else {
            int hits = Core.hitsUntil(r.p, now, end);
            note(more, "Level " + r.p.level + (r.p.level > 50 ? " (" + (r.p.level - 50) + " mastery points, league rating " + Core.rating(r.p.level) + ")" : "") + ". " + Math.round(r.p.attack) + " attack, " + Math.round(100 * r.p.precision) + "% precision, " + Math.round(100 * r.p.crit) + "% crit, " + Math.round(100 * r.p.critDamage) + "% crit damage, "
                    + Math.round(100 * r.p.armor) + "% armor, " + Math.round(100 * r.p.dodge) + "% dodge.", TEXT);
            note(more, "About " + Core.need(Math.round(r.p.perHit())) + " a hit, against your " + Core.need(Math.round(me.perHit())) + ". Health now: " + Core.exact(r.p.healthAt(now)) + " of " + Core.most(r.p.maxHealth) + ", " + r.p.hitsAt(now) + (r.p.hitsAt(now) == 1 ? " hit." : " hits."), TEXT);
            double most = hits * r.p.perHit();
            note(more, "The most they can add until the end: about " + Core.need(Math.round(most)) + " damage (" + hits + " hits)." + (r.week > mine.week ? "" : r.week + most > mine.week ? " Enough to pass you, unless you add " + me.needText(Math.round(r.week + most - mine.week) + 1) + "." : " Not enough to pass you."), TEXT);
            StringBuilder s = new StringBuilder();
            for (String slot : new String[]{"weapon", "helmet", "chest", "gloves", "pants", "boots"}) {
                JSONObject i = r.gear == null ? null : r.gear.optJSONObject(slot);
                if (i == null || !Core.isGear(i.optString("code"))) continue;
                String c = i.optString("code"), st = Core.statsText(c, Core.stats(i));
                s.append(s.length() == 0 ? "" : "\n").append(Core.RARITY[Core.rarity(c)]).append(" ").append(Core.itemName(c)).append(st.isEmpty() ? "" : ": " + st).append(", ").append(Core.condition(i)).append("% left");
            }
            String ammo = r.gear == null ? "" : r.gear.optString("ammo", "");
            note(more, s.length() == 0 ? "No gear worn." : s + (ammo.isEmpty() || ammo.equals("null") ? "\nNo ammo" : "\n" + Core.goodName(ammo)), DIM);
            note(more, "Read at " + Scanner.time(r.at) + ".", DIM);
        }
        more.setVisibility(opened.contains(key) ? View.VISIBLE : View.GONE);
        g.addView(more);
        top.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            boolean show = opened.add(key);
            if (!show) opened.remove(key);
            more.setVisibility(show ? View.VISIBLE : View.GONE);
        } });
    }

    // ---- Gear ----
    private void buildGear(final SharedPreferences p) {
        LinearLayout mine = panel(pages[GEAR], "Scrap or sell", PURPLE);
        choose(mine, null, new String[]{"All", "Com", "Unc", "Rare", "Epic", "Leg+"}, new int[]{0, 1, 2, 3, 4, 5}, "gearRarity", 0, new int[]{TEXT, TEXT, RARITY_COLOR[2], BLUE, PURPLE, GOLD}, null);
        choose(mine, null, new String[]{"All", "Sell", "Scrap"}, new int[]{0, Core.SELL, Core.SCRAP}, "gearDo", 0, new int[]{TEXT, GREEN, GOLD}, null);
        gearList = column();
        mine.addView(gearList);
        LinearLayout add = panel(pages[GEAR], "Add a spare piece", BLUE);
        choose(add, null, new String[]{"Com", "Unc", "Rare", "Epic", "Leg", "Myth"}, new int[]{1, 2, 3, 4, 5, 6}, "addRarity", 3, new int[]{TEXT, RARITY_COLOR[2], BLUE, PURPLE, GOLD, RED}, null);
        choose(add, null, new String[]{"Weapon", "Helmet", "Chest"}, new int[]{0, 1, 2}, "addPiece", 0, new int[]{TEXT}, null);
        choose(add, null, new String[]{"Gloves", "Pants", "Boots"}, new int[]{3, 4, 5}, "addPiece", 0, new int[]{TEXT}, null);
        LinearLayout st = across();
        addStat = new EditText(this); addCrit = new EditText(this);
        for (EditText e : new EditText[]{addStat, addCrit}) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        style(addStat, "Armor", "Main stat of the piece");
        style(addCrit, "Crit %", "Critical chance of the weapon");
        st.addView(addStat, share(1));
        LinearLayout.LayoutParams gap = share(1); gap.leftMargin = dp(8);
        st.addView(addCrit, gap);
        gap = share(1); gap.leftMargin = dp(8);
        st.addView(button("Add", new View.OnClickListener() { public void onClick(View v) {
            int slot = p.getInt("addPiece", 0);
            JSONArray stats = new JSONArray();
            try {
                stats.put(Integer.parseInt(addStat.getText().toString().trim()));
                if (slot == 0) stats.put(Integer.parseInt(addCrit.getText().toString().trim()));
            } catch (NumberFormatException e) { say(slot == 0 ? "Type its attack and crit first" : "Type its stat first"); return; }
            Scanner.addGear(MainActivity.this, Core.pieces(p.getInt("addRarity", 3))[slot], 100, stats);
            addStat.setText(""); addCrit.setText("");
            render();
        } }), gap);
        add.addView(st, below(8));
        buildFlips(p);
        crafting = column();
        pages[GEAR].addView(crafting);
    }

    private static String amount(double v) { return String.format(java.util.Locale.ENGLISH, v < 100 ? "%.1f" : "%.0f", v); }
    /** Three decimals, as in the game's market. */
    private static String close(double v) { return String.format(java.util.Locale.ENGLISH, "%.3f", v); }
    static final String[] STAT_NAME = {"Attack", "Crit dmg %", "Armor", "Precision %", "Armor", "Dodge %"};
    static final String[] VERDICT = {"?", "SELL", "SCRAP", "EITHER"};
    static final int[] VERDICT_COLOR = {DIM, GREEN, GOLD, BLUE};

    /** A column title of the scrap calculator. Taps go: highest first, lowest first, unsorted. */
    private TextView sorter(final SharedPreferences p, String name, final int by) {
        final int now = p.getInt("gearSort", 0);
        TextView t = label(name + (now == by ? " \u25BC" : now == -by ? " \u25B2" : ""), 12, Math.abs(now) == by ? PURPLE : DIM);
        t.setMinHeight(dp(48));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setContentDescription(Lang.tr("Sort by " + name));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            p.edit().putInt("gearSort", now == by ? -by : now == -by ? 0 : by).apply();
            render();
        } });
        return t;
    }
    private void sortCell(TextView t, LinearLayout r, int width) { t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL); r.addView(t, new LinearLayout.LayoutParams(dp(width), -2)); }

    /** Whether each piece is worth more on the market or as scraps. */
    private void renderGear(final SharedPreferences p) {
        gearList.removeAllViews();
        addStat.setHint(Lang.tr(STAT_NAME[p.getInt("addPiece", 0)]));
        addCrit.setVisibility(p.getInt("addPiece", 0) == 0 ? View.VISIBLE : View.GONE);
        LinearLayout box = gearList;
        double scrap = Scanner.scrapNow(p);
        java.util.List<Core.Piece> all = new java.util.ArrayList<Core.Piece>();
        int skipped = 0;
        for (JSONObject o : Scanner.gear(this)) {
            if (!Core.comparable(o)) { skipped++; continue; }
            Core.Piece q = new Core.Piece();
            q.item = o;
            q.rarity = Core.rarity(o.optString("i"));
            q.scraps = Core.scrapsAt(q.rarity, o.optInt("s"));
            q.scrapped = q.scraps * scrap;
            q.market = Scanner.market(p, o);
            if (q.market != null) { q.sold = q.market.price; q.real = q.market.exact; }
            else q.sold = Scanner.usedPrice(p, o.optString("i"), o.optInt("s"), scrap)[0]; // all stats mixed, so an estimate
            q.does = Core.sellOrScrap(q.scrapped, q.sold);
            all.add(q);
        }
        if (!(scrap > 0) || all.isEmpty()) note(box, scrap > 0 && skipped > 0 ? "No spare pieces at full durability." : "Your spare gear appears here once it is loaded.", DIM);
        else {
            java.util.List<Core.Piece> rows = Core.sift(all, p.getInt("gearRarity", 0), p.getInt("gearDo", 0), p.getInt("gearSort", 0));
            LinearLayout h = across();
            h.addView(sorter(p, "Piece", Core.BY_RARITY), share(1));
            sortCell(sorter(p, "Scraps", Core.BY_SCRAPS), h, 60); sortCell(sorter(p, "Market", Core.BY_MARKET), h, 70); sortCell(sorter(p, "Do", Core.BY_DO), h, 54);
            box.addView(h);
            if (rows.isEmpty()) note(box, "None of your " + all.size() + (all.size() == 1 ? " piece fits" : " pieces fit") + " these filters.", TEXT);
            boolean guessed = false;
            int shown = 0;
            for (Core.Piece q : rows) {
                if (++shown > 60) { note(box, "And " + (rows.size() - 60) + " more. Use the filters to narrow the list.", DIM); break; }
                final JSONObject o = q.item;
                String code = o.optString("i"), from = o.optString("from");
                final String key = o.optString("k");
                int k = q.rarity, v = q.does;
                double n = q.scraps, scrapped = q.scrapped, sold[] = {q.sold, q.real ? 1 : 0};
                guessed |= !q.real && q.sold > 0;
                line(box, 3, 3);
                LinearLayout r = across();
                r.setMinimumHeight(dp(48));
                LinearLayout name = column();
                name.addView(label(SHORT[k] + " " + Core.itemName(code), 14, RARITY_COLOR[k]));
                String st = Core.statsText(code, o.optJSONArray("st"));
                name.addView(text(st.isEmpty() ? "stats unknown" : st, 12, TEXT));
                name.addView(text(from.equals("loot") ? "won" : from.equals("past") ? "in your bag" : "added", 12, DIM));
                r.addView(name, share(1));
                cell(number(close(scrapped), 12, TEXT), r, 60);
                cell(number(sold[0] <= 0 ? "?" : (sold[1] == 0 ? "~" : "") + close(sold[0]), 12, TEXT), r, 70);
                cell(label(VERDICT[v], 14, VERDICT_COLOR[v]), r, 54);
                box.addView(r);
                final LinearLayout more = column();
                more.addView(text("Scraps now: " + Math.round(n) + ", worth " + close(scrapped) + " coins. Sell it only above " + close(scrapped) + "."
                        + (q.market != null ? sales(code, q.market) : sold[0] > 0 ? " Too few recent sales have " + (st.isEmpty() ? "known stats to compare" : "stats like these") + ", so the market price is an average or the one set in Settings. Check it in the game first." : " No price is known for this piece."), 12, DIM));
                more.addView(button("Take off the list", new View.OnClickListener() { public void onClick(View x) { Scanner.dropGear(MainActivity.this, o); render(); } }), below(6));
                more.setVisibility(opened.contains(key) ? View.VISIBLE : View.GONE);
                box.addView(more);
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                    boolean show = opened.add(key);
                    if (!show) opened.remove(key);
                    more.setVisibility(show ? View.VISIBLE : View.GONE);
                } });
            }
            note(box, "In coins. Market is what new pieces with the same stats last sold for. Tap a piece to see those sales, or to take it off the list. Tap a column to sort by it." + (guessed ? " Prices with ~ are estimates, so check those in the game when the two numbers are close." : "") + " Market tax is not counted.", DIM);
        }
        JSONObject past = Scanner.json(Scanner.log(this), "past:" + p.getString("userId", ""));
        note(box, "Only spare pieces at 100% durability." + (skipped == 0 ? "" : " " + skipped + (skipped == 1 ? " worn or equipped piece is" : " worn or equipped pieces are") + " left out."), DIM);
        if (!p.contains("apiKey")) note(box, "Without an API key the app only sees the prizes you win from now on. Take off what you sell, scrap or use, and add the rest below.", DIM);
        else {
            if (past.has("bad")) note(box, past.optString("bad"), RED);
            if (past.has("items")) note(box, "From " + past.optInt("n") + " of your records, read at " + Scanner.time(past.optLong("at")) + "."
                    + (past.optBoolean("cut") ? " There are more records than the app reads, so old pieces may be missing." : "")
                    + (past.optInt("bare") > 0 ? " " + past.optInt("bare") + " did not say which piece they were about." : "")
                    + " Check the list against your bag: the records do not show if you have used a spare piece since, so take those off.", DIM);
            box.addView(button("Read my records again", new View.OnClickListener() { public void onClick(View v) { p.edit().putBoolean("pastWanted", true).apply(); reread(false); } }), below(8));
        }
    }

    /** The sales a market price comes from, so that it can be checked. */
    private static String sales(String code, Core.Market m) {
        StringBuilder s = new StringBuilder(m.exact ? " Last sales with the same stats: " : m.sales.size() == 1 ? " Only one recent sale has the same stats: " : " No recent sale has exactly these stats. The closest: ");
        for (int i = 0; i < m.sales.size(); i++) {
            double[] d = m.sales.get(i);
            s.append(i == 0 ? "" : m.exact ? ", " : "; ").append(close(d[0]));
            if (!m.exact && m.sales.size() > 1) s.append(" (").append(Core.statsText(code, new JSONArray().put((int) d[1]).put((int) d[2]))).append(")");
        }
        return s.append(m.sales.size() == 1 ? "." : ". Market is the middle one.").toString();
    }

    // ---- Flipping ----
    private void buildFlips(final SharedPreferences p) {
        LinearLayout box = panel(pages[GEAR], "Flip: deal checker", GREEN);
        note(box, "War Era's public data does not list gear that is for sale. Find a piece in the game's market, then check its price here.", DIM);
        final Runnable chosen = new Runnable() { public void run() {
            p.edit().putString("dealCode", dealCode(p)).putLong("dealAt", System.currentTimeMillis()).apply();
            Worker.wake(false);
        } };
        choose(box, null, new String[]{"Com", "Unc", "Rare", "Epic", "Leg", "Myth"}, new int[]{1, 2, 3, 4, 5, 6}, "dealRarity", 3, new int[]{TEXT, RARITY_COLOR[2], BLUE, PURPLE, GOLD, RED}, chosen);
        choose(box, null, new String[]{"Weapon", "Helmet", "Chest"}, new int[]{0, 1, 2}, "dealPiece", 4, new int[]{TEXT}, chosen);
        choose(box, null, new String[]{"Gloves", "Pants", "Boots"}, new int[]{3, 4, 5}, "dealPiece", 4, new int[]{TEXT}, chosen);
        LinearLayout st = across();
        dealStat = new EditText(this); dealCrit = new EditText(this); dealAsk = new EditText(this);
        style(dealStat, "Armor", "Main stat of the piece for sale");
        style(dealCrit, "Crit %", "Critical chance of the weapon for sale");
        style(dealAsk, "Price", "Asking price");
        dealStat.setInputType(InputType.TYPE_CLASS_NUMBER); dealCrit.setInputType(InputType.TYPE_CLASS_NUMBER);
        dealAsk.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        android.text.TextWatcher typed = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) { if (current == GEAR) renderDeal(p); }
        };
        for (EditText e : new EditText[]{dealStat, dealCrit, dealAsk}) {
            LinearLayout.LayoutParams lp = share(1);
            if (e != dealStat) lp.leftMargin = dp(8);
            st.addView(e, lp);
            e.addTextChangedListener(typed);
        }
        box.addView(st, below(8));
        dealBox = column();
        box.addView(dealBox);
        box.addView(button("Open this piece in the market", new View.OnClickListener() { public void onClick(View v) {
            chosen.run();
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://app.warera.io/market/equipments?item=" + dealCode(p)))); }
            catch (android.content.ActivityNotFoundException e) { say("No app can open the game's site"); }
        } }), below(8));
        floorBox = column(); missedBox = column();
        LinearLayout track = panel(pages[GEAR], "Flip: bought and scrapped", GREEN);
        choose(track, null, new String[]{"24 h", "7 days", "All"}, new int[]{1, 7, 0}, "flipDays", 7, new int[]{TEXT}, new Runnable() { public void run() { renderFlips(p); } });
        flipBox = column();
        track.addView(flipBox);
        panel(pages[GEAR], "Flip: buy below", GOLD).addView(floorBox);
        LinearLayout missing = panel(pages[GEAR], "Flip: missed bargains", RED);
        choose(missing, null, new String[]{"All", "Com", "Unc", "Rare", "Epic"}, new int[]{0, 1, 2, 3, 4}, "missedRarity", 0, new int[]{GOLD, RARITY_COLOR[1], RARITY_COLOR[2], RARITY_COLOR[3], RARITY_COLOR[4]}, null);
        missing.addView(missedBox);
    }
    private static String dealCode(SharedPreferences p) { return Core.pieces(p.getInt("dealRarity", 3))[p.getInt("dealPiece", 4)]; }
    private static double typed(EditText e) { try { return Double.parseDouble(e.getText().toString().trim().replace(',', '.')); } catch (NumberFormatException x) { return 0; } }

    private void renderDeal(SharedPreferences p) {
        dealBox.removeAllViews();
        int slot = p.getInt("dealPiece", 4), rarity = p.getInt("dealRarity", 3);
        dealStat.setHint(Lang.tr(STAT_NAME[slot]));
        dealCrit.setVisibility(slot == 0 ? View.VISIBLE : View.GONE);
        double scrap = Scanner.scrapNow(p), ask = typed(dealAsk);
        if (scrap <= 0) { note(dealBox, "Prices are still loading.", DIM); return; }
        String code = dealCode(p);
        JSONObject sold = Scanner.sale(p, code);
        JSONArray stats = new JSONArray().put((int) typed(dealStat));
        if (slot == 0) stats.put((int) typed(dealCrit));
        boolean full = typed(dealStat) > 0 && (slot != 0 || typed(dealCrit) > 0);
        Core.Market m = sold == null || !full ? null : Core.market(sold.optJSONArray("p"), stats);
        Core.Deal d = Core.deal(rarity, scrap, m, ask);
        String name = Core.RARITY[rarity] + " " + Core.itemName(code);
        if (ask > 0) {
            boolean sure = d.does == Core.Deal.BUY && ask < d.scrapped;
            LinearLayout r = across();
            r.addView(label(d.does == Core.Deal.BUY ? "BUY" : d.does == Core.Deal.MAYBE ? "MAYBE" : "SKIP", 22, d.does == Core.Deal.BUY ? GREEN : d.does == Core.Deal.MAYBE ? GOLD : RED), share(1));
            r.addView(number((d.profit(ask) > 0 ? "+" : "") + close(d.profit(ask)), 18, d.profit(ask) > 0 ? GREEN : RED));
            dealBox.addView(r, below(8));
            note(dealBox, d.does == Core.Deal.SKIP ? "It costs as much as it is worth, or more."
                    : sure ? "Even as scraps it brings " + close(d.scrapped) + ", so " + close(d.scrapped - ask) + " more than you pay." + (d.asScraps() ? "" : " Selling it on may bring " + close(d.sold) + ".")
                    : d.does == Core.Deal.BUY ? "You earn this only by selling it on. As scraps it brings " + close(d.scrapped) + "." : "The market price is an estimate, so look at the sales below first. As scraps it brings " + close(d.scrapped) + ".", TEXT);
        }
        note(dealBox, name + (full ? ", " + Core.statsText(code, stats) : "") + ": buy below " + close(d.value) + " (" + (d.asScraps() ? "its scraps" : "what it sells for") + "). Scraps: " + close(d.scrapped) + ".", ask > 0 ? DIM : TEXT);
        if (m != null) note(dealBox, sales(code, m).trim(), DIM);
        else if (!p.contains("apiKey")) note(dealBox, "Without an API key only the scrap value is known. Add one in Settings to compare with sales.", GOLD);
        else if (sold == null || sold.optInt("ver") < 3) note(dealBox, "Reading its sales…", GOLD);
        else if (!full) note(dealBox, "Type its stats to compare with sales.", DIM);
        else note(dealBox, "Too few recent sales are close to these stats, so only the scraps count.", DIM);
        if (sold != null && sold.optDouble("d") > 0) note(dealBox, "About " + Math.round(sold.optDouble("d")) + " are sold a day, with any stats.", DIM);
    }

    /** Gear that was bought, scrapped and sold as scraps, from the player's own records. */
    private void renderFlips(final SharedPreferences p) {
        flipBox.removeAllViews();
        if (!p.contains("apiKey")) { note(flipBox, "This needs an API key, which you can add in Settings.", DIM); return; }
        String user = p.getString("userId", "");
        JSONObject o = Scanner.json(Scanner.log(this), "flips:" + user), past = Scanner.json(Scanner.log(this), "past:" + user);
        if (past.has("bad")) note(flipBox, past.optString("bad"), RED);
        JSONArray done = o.optJSONArray("done");
        if (done == null) { if (!past.has("bad")) note(flipBox, "Reading your gear records", GOLD); return; }
        int days = p.getInt("flipDays", 7);
        long since = days == 0 ? 0 : System.currentTimeMillis() - days * Core.DAY;
        double scrap = Scanner.scrapNow(p);
        Core.Flips all = Core.sum(done, 0, since);
        if (all.n == 0) note(flipBox, "No piece you bought was scrapped in this time.", TEXT);
        else {
            LinearLayout sum = across();
            fact(sum, "Profit so far", (all.profit() > 0 ? "+" : "") + close(all.profit()), all.profit() >= 0 ? GREEN : RED);
            fact(sum, "Paid", close(all.paid), TEXT);
            fact(sum, "Sold for", close(all.got), GOLD);
            flipBox.addView(sum, below(8));
            LinearLayout h = across();
            h.addView(label("Pieces", 12, DIM), share(1));
            cell(label("Scraps", 12, DIM), h, 64); cell(label("Paid", 12, DIM), h, 64); cell(label("Profit", 12, DIM), h, 72);
            flipBox.addView(h);
            for (int k = 1; k <= 6; k++) {
                Core.Flips f = Core.sum(done, k, since);
                if (f.n == 0) continue;
                line(flipBox, 3, 3);
                LinearLayout r = across();
                r.setMinimumHeight(dp(36));
                r.addView(label(f.n + " " + Core.RARITY[k], 14, RARITY_COLOR[k]), share(1));
                cell(number(Core.need(Math.round(f.scraps)), 14, TEXT), r, 64);
                cell(number(close(f.paid), 14, DIM), r, 64);
                cell(f.sold > 0 ? number((f.profit() > 0 ? "+" : "") + close(f.profit()), 14, f.profit() >= 0 ? GREEN : RED) : number("-", 14, DIM), r, 72);
                flipBox.addView(r);
            }
            line(flipBox, 3, 3);
            note(flipBox, Core.need(Math.round(all.sold)) + " of " + Core.need(Math.round(all.scraps)) + " scraps sold" + (all.sold > 0 ? ", at " + String.format(java.util.Locale.ENGLISH, "%.3f", all.got / all.sold) + " each. The pieces they came from cost " + close(all.cost) : "") + ".", TEXT);
            if (Math.round(all.left()) > 0 && scrap > 0) {
                double more = all.left() * scrap - (all.paid - all.cost);
                note(flipBox, Core.need(Math.round(all.left())) + " scraps are not sold yet. Now they would bring " + close(all.left() * scrap) + ", a profit of " + (more > 0 ? "+" : "") + close(more) + ".", GOLD);
            }
        }
        int open = o.optInt("open");
        if (open > 0) note(flipBox, open + (open == 1 ? " piece you bought is" : " pieces you bought are") + " neither scrapped nor resold. Paid: " + close(o.optDouble("openPaid")) + ".", DIM);
        Core.Flips worn = Core.sum(o.optJSONArray("worn"), 0, since);
        if (worn.n > 0) note(flipBox, worn.n + (worn.n == 1 ? " piece you bought was" : " pieces you bought were") + " worn when scrapped, so left out. Paid: " + close(worn.paid) + ". Scraps: about " + Core.need(Math.round(worn.scraps)) + ".", DIM);
        int other = o.optInt("other"), bare = o.optInt("bare");
        if (other > 0) note(flipBox, other + (other == 1 ? " other scrapped piece was" : " other scrapped pieces were") + " not found among your purchases, so left out.", DIM);
        if (bare > 0) note(flipBox, bare + (bare == 1 ? " scrapping record did" : " scrapping records did") + " not say which piece it was about.", GOLD);
        note(flipBox, "Only counts pieces you bought, then scrapped at 100% durability, then sold as scraps. When you sell scraps, the ones from bought pieces count as sold first, never more than you had. Scraps you used for crafting still show as not sold.", DIM);
        note(flipBox, "Read at " + Scanner.time(o.optLong("at")) + "." + (o.optBoolean("cut") ? " There are more records than the app reads, so old flips may be missing." : ""), DIM);
        flipBox.addView(button("Read my records again", new View.OnClickListener() { public void onClick(View v) { p.edit().putBoolean("pastWanted", true).apply(); reread(false); } }), below(8));
    }

    private void renderFloors(SharedPreferences p) {
        floorBox.removeAllViews();
        double scrap = Scanner.scrapNow(p);
        if (scrap <= 0) { note(floorBox, "Prices are still loading.", DIM); return; }
        LinearLayout h = across();
        h.addView(label("Any piece", 12, DIM), share(1));
        cell(label("Scraps", 12, DIM), h, 70); cell(label("Buy below", 12, DIM), h, 96);
        floorBox.addView(h);
        for (int k = 1; k <= 6; k++) {
            line(floorBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(36));
            r.addView(label(Core.RARITY[k], 14, RARITY_COLOR[k]), share(1));
            cell(number(String.valueOf(Core.SCRAPS[k]), 14, DIM), r, 70);
            cell(number(close(Core.SCRAPS[k] * scrap), 14, GREEN), r, 96);
            floorBox.addView(r);
        }
        note(floorBox, "At 100% durability, any piece cheaper than this earns by scrapping it. Scraps at " + close(scrap) + ", the best offer from buyers. The game shows prices with your country's market tax in them, so compare with the price you see.", DIM);
    }

    /** When during the day bargains are missed, and which rarities they are. */
    private void renderHours(SharedPreferences p) {
        JSONObject all = Scanner.json(p, "hours");
        int pick = p.getInt("missedRarity", 0), seen = 0;
        missedBox.addView(label("Best hours to trade", 14, GOLD), below(4));
        double[] v = Core.missedByHour(all, pick, false), coins = Core.missedByHour(all, pick, true);
        String[] l = new String[24];
        java.util.List<Integer> best = new java.util.ArrayList<Integer>();
        for (int h = 0; h < 24; h++) { l[h] = (h < 10 ? "0" : "") + h + ":00"; if (!Double.isNaN(v[h])) { seen++; if (v[h] > 0) best.add(h); } }
        if (seen == 0) { note(missedBox, "Sales are read once an hour from now on. The hours fill in while the app is open or loads in the background.", DIM); return; }
        final double[] by = v;
        java.util.Collections.sort(best, new java.util.Comparator<Integer>() { public int compare(Integer a, Integer b) { return Double.compare(by[b], by[a]); } });
        Chart c = new Chart(this);
        c.show(v, l, true, pick == 0 ? GOLD : RARITY_COLOR[pick]);
        missedBox.addView(c, new LinearLayout.LayoutParams(-1, dp(150)));
        note(missedBox, "Missed bargains an hour, by your time of day. Tap a bar to read it.", DIM);
        for (int i = 0; i < Math.min(3, best.size()); i++) {
            int h = best.get(i);
            LinearLayout r = across();
            r.setMinimumHeight(dp(34));
            r.addView(label(l[h] + " to " + ((h + 1) % 24 < 10 ? "0" : "") + (h + 1) % 24 + ":00", 14, i == 0 ? GREEN : TEXT), share(1));
            two(r, amount(v[h]) + " an hour", "worth " + amount(coins[h]) + " coins", 130, i == 0 ? GREEN : TEXT);
            missedBox.addView(r);
        }
        double sum = 0;
        double[] part = new double[Core.HOURLY + 1];
        for (int r = 1; r <= Core.HOURLY; r++) { for (double x : Core.missedByHour(all, r, false)) if (!Double.isNaN(x)) part[r] += x; sum += part[r]; }
        if (sum > 0) {
            line(missedBox, 4, 4);
            for (int r = 1; r <= Core.HOURLY; r++) {
                LinearLayout x = across();
                x.setMinimumHeight(dp(28));
                x.addView(label(Core.RARITY[r], 13, RARITY_COLOR[r]), share(1));
                x.addView(number(String.format(java.util.Locale.ENGLISH, "%.0f%% of them", 100 * part[r] / sum), 13, TEXT));
                missedBox.addView(x);
            }
        }
        note(missedBox, (seen < 24 ? "Seen " + seen + " of 24 hours so far. " : "") + "It gets better with every day. Hours with no bar had no bargain or are not seen yet.", seen < 24 ? GOLD : DIM);
        line(missedBox, 6, 4);
    }

    private void renderMissed(SharedPreferences p) {
        missedBox.removeAllViews();
        if (!p.contains("apiKey")) { note(missedBox, "This needs an API key, which you can add in Settings.", DIM); return; }
        if (Core.keyRefused) note(missedBox, "The game no longer accepts your API key. Make a new one in the game and add it in Settings.", RED);
        renderHours(p);
        JSONObject all = Scanner.sales(p);
        final java.util.List<Object[]> rows = new java.util.ArrayList<Object[]>(); // {code, bargains, profit a day}
        int read = 0;
        java.util.Iterator<String> it = all.keys();
        while (it.hasNext()) {
            String code = it.next();
            JSONObject one = Scanner.sale(p, code), b = one == null ? null : one.optJSONObject("b");
            if (b == null || !Core.isGear(code) || Core.rarity(code) > Core.HOURLY) continue;
            read++;
            if (b.optInt("n") > 0) rows.add(new Object[]{code, b, b.optDouble("sum") / Math.max(1, b.optDouble("hours")) * 24});
        }
        java.util.Collections.sort(rows, new java.util.Comparator<Object[]>() { public int compare(Object[] a, Object[] b) { return Double.compare((Double) b[2], (Double) a[2]); } });
        if (read < 6 * Core.HOURLY) note(missedBox, "Sales read for " + read + " of " + 6 * Core.HOURLY + " pieces so far.", GOLD);
        if (rows.isEmpty()) { if (read > 0) note(missedBox, "No recent sale was below what the piece was worth.", TEXT); return; }
        note(missedBox, "Pieces that sold for less than they were worth. Watch the top ones in the market.", DIM);
        for (int i = 0; i < Math.min(opened.contains("all missed") ? 36 : 8, rows.size()); i++) {
            final String code = (String) rows.get(i)[0], key = "missed " + code;
            JSONObject b = (JSONObject) rows.get(i)[1];
            line(missedBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            LinearLayout l = column();
            l.addView(label(Core.RARITY[Core.rarity(code)] + " " + Core.itemName(code), 14, RARITY_COLOR[Core.rarity(code)]));
            double hours = b.optDouble("hours");
            l.addView(text(b.optInt("n") + " of " + b.optInt("of") + " sales in " + (hours < 48 ? amount(hours) + " h" : Math.round(hours / 24) + " days"), 12, DIM));
            r.addView(l, share(1));
            two(r, "+" + close(b.optDouble("sum") / b.optInt("n")), "each, average", 104, GREEN);
            missedBox.addView(r);
            final LinearLayout more = column();
            JSONArray best = b.optJSONArray("best");
            for (int j = 0; best != null && j < best.length(); j++) {
                JSONArray q = best.optJSONArray(j), st = new JSONArray();
                for (int k = 4; k < q.length(); k++) st.put(q.opt(k));
                String stats = Core.statsText(code, st);
                note(more, (stats.isEmpty() ? "" : stats + ": ") + "sold for " + close(q.optDouble(0)) + ", worth " + close(q.optDouble(1)) + (q.optInt(2) == 1 ? " as scraps" : " on the market") + (q.optLong(3) > 0 ? ", " + Scanner.day(q.optLong(3)) : "") + ".", DIM);
            }
            more.setVisibility(opened.contains(key) ? View.VISIBLE : View.GONE);
            missedBox.addView(more);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                boolean show = opened.add(key);
                if (!show) opened.remove(key);
                more.setVisibility(show ? View.VISIBLE : View.GONE);
            } });
        }
        if (rows.size() > 8) missedBox.addView(button(opened.contains("all missed") ? "Show fewer" : "Show all " + rows.size(), new View.OnClickListener() { public void onClick(View v) { if (!opened.remove("all missed")) opened.add("all missed"); renderMissed(Scanner.prefs(MainActivity.this)); } }), below(8));
        note(missedBox, "Worth is the scraps at the price when read, or the middle price of at least three other sales with the same stats. Tap a piece for its best ones. These are already sold, and other players look for them too.", DIM);
    }
    // ---- Snipe profit ----
    /** Start of the chosen time. Today, -1, starts at midnight on this phone. */
    private static long since(int days) {
        if (days == 0) return 0;
        if (days > 0) return System.currentTimeMillis() - days * Core.DAY;
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 0); c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
    private void renderLog(SharedPreferences p) {
        logBox.removeAllViews();
        int days = p.getInt("logDays", 7);
        JSONObject fights = Scanner.json(Scanner.log(this), "fights:" + p.getString("userId", ""));
        Core.Log l = Core.log(fights, since(days), Scanner.priced(p), Scanner.price(p, "case1"), Scanner.price(p, "case2"));
        logChart.setVisibility(l.battles == 0 ? View.GONE : View.VISIBLE);
        if (l.battles == 0 && days == -1 && fights.length() > 0) { note(logBox, "No battles yet today.", TEXT); return; }
        if (l.battles == 0) { note(logBox, "Battles you fight in are logged here from now on. Prizes are added when a round or battle ends.", TEXT); return; }
        LinearLayout sum = across();
        fact(sum, "Profit", String.format(java.util.Locale.ENGLISH, "%+.1f", l.net()), l.net() >= 0 ? GREEN : RED);
        fact(sum, "Won", amount(l.earned()), TEXT);
        fact(sum, "Spent", amount(l.spent), TEXT);
        logBox.addView(sum, below(8));
        note(logBox, l.battles + (l.battles == 1 ? " battle, " : " battles, ") + l.hits + (l.hits == 1 ? " hit, " : " hits, ") + Core.need(Math.round(l.damage)) + " damage, " + Core.exact(l.health) + " health. " + (l.hits == 0 ? "" : String.format(java.util.Locale.ENGLISH, "%+.2f", l.net() / l.hits) + " coins a hit" + (l.damage < 1 ? "." : String.format(java.util.Locale.ENGLISH, ", %+.2f", l.net() / l.damage * 1000) + " for each 1,000 damage.")), TEXT);
        drawLog(p, fights, days);
        renderRecord(Core.record(fights, since(days)));
        for (int k = 6; k >= 1; k--) if (l.won[k] > 0) fromTo(l.won[k] + " " + Core.RARITY[k].toLowerCase(), l.coins[k], RARITY_COLOR[k]);
        if (l.caseCount > 0) fromTo(l.caseCount + (l.caseCount == 1 ? " case" : " cases"), l.cases, TEXT);
        if (l.money > 0.005) fromTo("Bounty and contract money", l.money, TEXT);
        if (l.empty > 0) fromTo(l.empty + (l.empty == 1 ? " battle" : " battles") + " with nothing won", -l.emptySpent, RED);
        java.util.List<JSONObject> last = new java.util.ArrayList<JSONObject>();
        java.util.Iterator<String> it = fights.keys();
        while (it.hasNext()) { String id = it.next(); JSONObject o = fights.optJSONObject(id); if (o != null) last.add(o); }
        java.util.Collections.sort(last, new java.util.Comparator<JSONObject>() { public int compare(JSONObject x, JSONObject y) { return Long.compare(y.optLong("at"), x.optLong("at")); } });
        for (int i = 0; i < Math.min(8, last.size()); i++) {
            JSONObject o = last.get(i), one = new JSONObject();
            try { one.put("x", o); } catch (org.json.JSONException e) { continue; }
            Core.Log b = Core.log(one, 0, Scanner.priced(p), Scanner.price(p, "case1"), Scanner.price(p, "case2"));
            line(logBox, 3, 3);
            LinearLayout r = across();
            LinearLayout name = column();
            name.addView(label(o.optString("t").isEmpty() ? "Battle" : o.optString("t"), 13, TEXT));
            StringBuilder got = new StringBuilder(o.optInt("hits") + (o.optInt("hits") == 1 ? " hit, " : " hits, ") + Core.need(Math.round(o.optDouble("dmg", 0))) + " damage");
            JSONArray loot = o.optJSONArray("loot");
            for (int j = 0; loot != null && j < loot.length(); j++) { String code = loot.optJSONObject(j).optString("i"); got.append(", ").append(Core.RARITY[Core.rarity(code)].toLowerCase()).append(" ").append(Core.itemName(code)); }
            if (b.caseCount > 0) got.append(", ").append(b.caseCount).append(b.caseCount == 1 ? " case" : " cases");
            if (o.optInt("ph") > 0) got.append(", predicted ").append(Core.need(Math.round(o.optDouble("pd", 0)))).append(o.optInt("ph") == o.optInt("hits") ? "" : " for " + o.optInt("ph") + (o.optInt("ph") == 1 ? " of them" : " of the hits"));
            if (!o.has("ended")) got.append(", still open");
            name.addView(text(got.toString(), 12, DIM));
            r.addView(name, share(1));
            cell(number(String.format(java.util.Locale.ENGLISH, "%+.1f", b.net()), 13, b.net() >= 0 ? GREEN : RED), r, 70);
            logBox.addView(r);
        }
        note(logBox, "Spent is ammo and gear wear when you hit. Won is at today's prices. Health is not priced, because it refills.", DIM);
    }
    private void drawLog(SharedPreferences p, JSONObject fights, int days) {
        long now = System.currentTimeMillis(), first = now;
        java.util.Iterator<String> it = fights.keys();
        while (it.hasNext()) { JSONObject o = fights.optJSONObject(it.next()); if (o != null && o.optLong("at") > 0) first = Math.min(first, o.optLong("at")); }
        long[] edges = borders(days, first, now);
        edges[0] = Math.min(edges[0], days == 0 ? first : since(days)); // the same battles as in the sums above
        double[] v;
        try { v = Core.profits(fights, edges, Scanner.priced(p), Scanner.price(p, "case1"), Scanner.price(p, "case2")); } catch (org.json.JSONException e) { return; }
        boolean total = p.getInt("logLine", 0) == 1;
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(days == 1 || days == -1 ? "HH:mm" : "d MMM", Lang.locale());
        String[] names = new String[v.length];
        for (int i = 0; i < v.length; i++) { names[i] = f.format(new java.util.Date(edges[i])); if (total && i > 0) v[i] += v[i - 1]; }
        logChart.show(v, names, !total, GOLD);
        logChart.setContentDescription(Lang.tr(total ? "Snipe profit, added up" : "Snipe profit over time"));
    }

    /** How the app's predictions turned out. */
    private void renderRecord(Core.Record r) {
        line(logBox, 8, 6);
        logBox.addView(label("Predicted and real", 14, GOLD));
        int prizes = r.shown[1] + r.shown[2] + r.shown[3];
        if (r.hits == 0 && prizes == 0) { note(logBox, "This fills in from your next fights: the damage the app expected beside what you did, and which prizes you held really came.", DIM); line(logBox, 8, 4); return; }
        if (r.hits > 0) {
            double off = (r.did / r.said - 1) * 100;
            note(logBox, "A hit was predicted at " + Core.need(Math.round(r.said / r.hits)) + " damage and did " + Core.need(Math.round(r.did / r.hits)) + ", " + (Math.abs(off) < 0.5 ? "the same" : String.format(java.util.Locale.ENGLISH, "%.0f", Math.abs(off)) + (off > 0 ? "% more" : "% less")) + ", over " + r.hits + (r.hits == 1 ? " hit." : " hits.") + (r.hits < 50 ? " Crits and misses make this jump until about 50 hits." : ""), TEXT);
        }
        for (int k = 1; k <= 3; k++) if (r.shown[k] > 0) {
            LinearLayout row = across();
            row.addView(label("Prizes last shown as " + RISK[k], 13, RISK_COLOR[k]), share(1));
            cell(number(r.came[k] + " of " + r.shown[k] + " came", 13, TEXT), row, 110);
            logBox.addView(row, below(4));
        }
        line(logBox, 8, 4);
    }
    private void fromTo(String name, double coins, int color) {
        LinearLayout r = across();
        r.addView(label(name, 13, color), share(1));
        cell(number(String.format(java.util.Locale.ENGLISH, "%+.1f", coins), 13, TEXT), r, 80);
        logBox.addView(r, below(4));
    }

    // ---- Sell now or wait ----
    private EditText sellAmount;
    private long asked; // when the market was last asked for by itself
    private static String sellCode(SharedPreferences p) { return p.getString("bookCode", "scraps"); }

    /** The goods with a price, by name. */
    private java.util.List<String> goodCodes(SharedPreferences p) {
        final java.util.List<String> codes = new java.util.ArrayList<String>();
        java.util.Iterator<String> it = Scanner.json(p, "goods").keys();
        while (it.hasNext()) codes.add(it.next());
        if (codes.isEmpty()) codes.addAll(java.util.Arrays.asList("iron", "steel", "limestone", "concrete", "lead", "lightAmmo", "scraps", "case1", "case2")); // before the first prices
        java.util.Collections.sort(codes, new java.util.Comparator<String>() { public int compare(String x, String y) { return Core.goodName(x).compareTo(Core.goodName(y)); } });
        return codes;
    }

    private void buildSell(final SharedPreferences p) {
        LinearLayout box = panel(pages[ECONOMY], "Sell now or wait", GREEN);
        final java.util.List<String> codes = goodCodes(p);
        if (!codes.contains(sellCode(p))) codes.add(sellCode(p));
        String[] names = new String[codes.size()];
        for (int i = 0; i < names.length; i++) names[i] = Core.goodName(codes.get(i));
        LinearLayout r = across();
        Spinner good = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, Lang.all(names));
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        good.setAdapter(a);
        good.setSelection(codes.indexOf(sellCode(p)));
        good.setMinimumHeight(dp(48));
        good.setContentDescription(Lang.tr("Good to sell"));
        good.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> q, View v, int pos, long id) {
                if (codes.get(pos).equals(sellCode(p))) return;
                p.edit().putString("bookCode", codes.get(pos)).apply();
                market(p);
            }
            public void onNothingSelected(AdapterView<?> q) { }
        });
        r.addView(good, share(1));
        sellAmount = new EditText(this);
        sellAmount.setInputType(InputType.TYPE_CLASS_NUMBER);
        style(sellAmount, "How many", "How many you want to sell");
        sellAmount.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) { }
            public void onTextChanged(CharSequence s, int x, int y, int z) { }
            public void afterTextChanged(android.text.Editable s) {
                if (current != ECONOMY) return;
                long now = System.currentTimeMillis();
                Core.Book b = Core.Book.load(Scanner.json(p, "book"));
                if (typed(sellAmount) > 0 && (!b.code.equals(sellCode(p)) || now - b.at > 60000) && now - asked > 15000) { asked = now; market(p); }
                else renderSell(p);
            }
        });
        LinearLayout.LayoutParams right = share(1); right.leftMargin = dp(8);
        r.addView(sellAmount, right);
        box.addView(r, below(8));
        sellBox = column();
        box.addView(sellBox);
        box.addView(button("Read the market now", new View.OnClickListener() { public void onClick(View v) { market(p); } }), below(8));
    }
    private void market(SharedPreferences p) {
        Worker.book(this, sellCode(p));
        renderSell(p);
    }

    private void renderSell(SharedPreferences p) {
        sellBox.removeAllViews();
        Core.Book b = Core.Book.load(Scanner.json(p, "book"));
        double n = typed(sellAmount);
        if (Worker.booking) note(sellBox, "Reading the market…", GOLD);
        else if (!Worker.badBook.isEmpty()) note(sellBox, Worker.badBook, RED);
        if (!b.code.equals(sellCode(p))) { if (!Worker.booking) note(sellBox, "Type how many you have. The app then reads who is buying now, and tells you whether a sell order is worth the wait.", DIM); return; }
        if (n > 0) {
            Core.Sale s = Core.sellNow(b, n);
            if (s.sold <= 0) note(sellBox, "Nobody is buying this now, so only a sell order can work.", TEXT);
            else {
                LinearLayout top = across();
                top.addView(label(s.does == Core.AT_ONCE ? "SELL NOW" : "PLACE AN ORDER", 20, s.does == Core.AT_ONCE ? GREEN : GOLD), share(1));
                sellBox.addView(top, below(8));
                LinearLayout sum = across();
                fact(sum, "Now", much(s.now), s.does == Core.AT_ONCE ? GREEN : TEXT);
                fact(sum, "With an order", s.price > 0 ? much(s.order) : "?", s.does == Core.ORDER ? GOLD : TEXT);
                fact(sum, "Difference", s.price > 0 ? (s.gain() > 0 ? "+" : "") + much(s.gain()) : "?", DIM);
                sellBox.addView(sum, below(8));
                if (s.sold < n) note(sellBox, "Buyers want only " + Core.need((long) s.sold) + " of your " + Core.need((long) n) + " now" + (b.moreBuy ? ", in the 100 best orders the game lists" : "") + ". Both totals are for that many.", GOLD);
                note(sellBox, s.last < b.bid() - Core.TICK / 2 ? "Now: from " + close(b.bid()) + " down to " + close(s.last) + ", on average " + close(s.now / s.sold) + " each." : "Now: " + close(b.bid()) + " each.", TEXT);
            }
            if (s.price > 0) {
                note(sellBox, s.first ? "Order: " + close(s.price) + " each. That would be the cheapest offer, so it sells first until someone goes lower."
                        : "Order: " + close(s.price) + " each, beside " + (b.sell.size() == 1 && b.moreSell ? "at least " : "") + Core.need((long) s.ahead) + " already offered at that price.", TEXT);
                if (s.days > 0) note(sellBox, "At the latest pace, that takes at least " + lasting(s.days) + ".", TEXT);
                if (s.sold > 0) note(sellBox, s.does == Core.AT_ONCE ? "Waiting would bring only " + percent(s.part()) + " more, and the price can fall meanwhile." : "Waiting would bring " + percent(s.part()) + " more, if the price holds.", DIM);
            }
            line(sellBox, 8, 4);
        }
        LinearLayout h = across();
        h.addView(label("Buyers", 12, GREEN), share(1)); h.addView(label("Sellers", 12, RED), share(1));
        sellBox.addView(h, below(8));
        if (b.buy.isEmpty() && b.sell.isEmpty()) note(sellBox, "There are no orders for this good now.", DIM);
        for (int i = 0; i < 4 && (i < b.buy.size() || i < b.sell.size()); i++) {
            LinearLayout r = across();
            r.addView(number(i < b.buy.size() ? close(b.buy.get(i)[0]) + "  x " + Core.need((long) b.buy.get(i)[1]) : "", 13, TEXT), share(1));
            r.addView(number(i < b.sell.size() ? close(b.sell.get(i)[0]) + "  x " + Core.need((long) b.sell.get(i)[1]) : "", 13, TEXT), share(1));
            sellBox.addView(r, below(3));
        }
        if (b.perDay > 0) note(sellBox, "All players trade about " + Core.need(Math.round(b.perDay)) + " a day, judged from the last " + lasting(b.over / 24) + ".", DIM);
        else if (!p.contains("apiKey")) note(sellBox, "With an API key the app can also say how long an order may take.", DIM);
        note(sellBox, "Read at " + Scanner.time(b.at) + ". Orders change all the time, so check the price in the game before you sell. Market tax is not counted.", System.currentTimeMillis() - b.at > 5 * Scanner.MIN ? GOLD : DIM);
    }
    /** Coins, without decimals from 10,000 on. */
    private static String much(double v) { return Math.abs(v) < 10000 ? String.format(java.util.Locale.ENGLISH, "%,.2f", v) : String.format(java.util.Locale.ENGLISH, "%,.0f", v); }
    private static String percent(double v) { return String.format(java.util.Locale.ENGLISH, "%.1f%%", v * 100); }
    private static String lasting(double days) {
        long min = Math.max(1, Math.round(days * 1440)), hours = Math.round(days * 24);
        return min < 90 ? min + (min == 1 ? " minute" : " minutes") : hours < 48 ? hours + " hours" : Math.round(days) + " days";
    }

    // ---- Money diary ----
    private static final int PROFIT = 0, CAPITAL = 1, LEDGER = 2, COINS = 3;
    private void buildDiary(final SharedPreferences p) {
        LinearLayout box = panel(pages[ECONOMY], "My accounts", GOLD);
        choose(box, null, new String[]{"Profit", "Capital", "Ledger", "Coins"}, new int[]{PROFIT, CAPITAL, LEDGER, COINS}, "booksView", PROFIT, new int[]{GREEN, BLUE, PURPLE, GOLD}, null);
        choose(box, null, new String[]{"Today", "Yesterday", "7 days", "30 days"}, new int[]{0, 1, 7, 30}, "diaryDays", 0, new int[]{TEXT}, null);
        diaryBox = column();
        box.addView(diaryBox);
    }
    static final String[][] ACCOUNTS = {
            {Books.CASH, "Coins"}, {Books.STOCK, "Goods"}, {Books.GEAR, "Gear"}, {Books.FACTORIES, "Factories"},
            {Books.MADE, "Goods made and sold"}, {Books.PRIZES, "Prizes sold"}, {Books.TRADE, "Flips and resales"}, {Books.CASES, "Cases opened"}, {Books.PAY, "Tips and wages"},
            {Books.USED, "Food, ammo and pills"}, {Books.WEAR, "Gear worn out"}, {Books.GIFTS, "Gifts"}, {Books.FEES, "Wages and fees paid"}};
    private static String account(String code) { for (String[] a : ACCOUNTS) if (a[0].equals(code)) return a[1]; return code; }

    /** One line: a name and an amount. */
    private void entry(String name, String value, int nameColor, int color, int size) { entry(diaryBox, name, value, nameColor, color, size); }
    private void entry(LinearLayout box, String name, String value, int nameColor, int color, int size) {
        LinearLayout r = across();
        r.setMinimumHeight(dp(28));
        r.addView(label(name, size, nameColor), share(1));
        r.addView(number(value, size, color));
        box.addView(r);
    }

    /** Income, expenses, and what was only turned into something else the player owns. */
    private void renderProfit(java.util.Map<String, double[]> a) {
        double in = Books.income(a), out = Books.expenses(a), profit = in - out;
        LinearLayout sum = across();
        fact(sum, "Income", much(in), GREEN); fact(sum, "Expenses", much(out), RED); fact(sum, "Profit", signed(profit), profit >= 0 ? GREEN : RED);
        diaryBox.addView(sum, below(8));
        line(diaryBox, 8, 4);
        for (String k : Books.INCOME) { double v = -Books.net(a, k); if (v != 0) entry(account(k), signed(v), TEXT, v >= 0 ? GREEN : RED, 14); }
        for (String k : Books.EXPENSE) { double v = -Books.net(a, k); if (v != 0) entry(account(k), signed(v), TEXT, v >= 0 ? GREEN : RED, 14); }
        if (in == 0 && out == 0) note(diaryBox, "No income or expenses in this time.", DIM);
        diaryBox.addView(label("Turned into things you own", 12, BLUE), below(12));
        line(diaryBox, 4, 4);
        double steel = Books.net(a, Books.STEEL), concrete = Books.net(a, Books.CONCRETE);
        entry("Factories", signed(Books.net(a, Books.FACTORIES)), TEXT, BLUE, 14);
        if (steel > 0 || concrete > 0) diaryBox.addView(text("Put in: " + (steel > 0 ? Core.need(Math.round(steel)) + " steel" : "") + (steel > 0 && concrete > 0 ? " + " : "") + (concrete > 0 ? Core.need(Math.round(concrete)) + " concrete" : ""), 12, DIM));
        entry("Goods", signed(Books.net(a, Books.STOCK)), TEXT, BLUE, 14);
        entry("Gear", signed(Books.net(a, Books.GEAR)), TEXT, BLUE, 14);
        entry("Coins", signed(Books.net(a, Books.CASH)), TEXT, BLUE, 14);
        line(diaryBox, 4, 4);
        entry("Together, your profit", signed(profit), TEXT, profit >= 0 ? GREEN : RED, 14);
        note(diaryBox, "Steel and concrete put into a factory are an investment, not an expense. Gear and goods count at what you paid, and become a gain or a loss when you sell, scrap or wear them out. What your factories make and battles give counts as income when sold.", DIM);
    }

    /** What the player owns now, whose it is, and why it changed. */
    private void renderCapital(SharedPreferences p, java.util.Map<String, double[]> a, long start, long end, boolean less, long now) {
        Core.Player me = Scanner.player(p);
        if (me == null || me.grown[Core.WORTH] <= 0) { note(diaryBox, "Your figures appear here once they are loaded.", DIM); return; }
        double[] g = me.grown;
        diaryBox.addView(label("What you own now", 12, BLUE), below(10));
        line(diaryBox, 4, 4);
        entry("Factories", much(g[Core.COMPANIES]), TEXT, TEXT, 14);
        entry("Gear", much(g[Core.GEAR]), TEXT, TEXT, 14);
        entry("Coins", much(g[Core.MONEY]), TEXT, TEXT, 14);
        entry("Goods", much(g[Core.ITEMS]), TEXT, TEXT, 14);
        line(diaryBox, 4, 4);
        entry("Own capital", much(g[Core.WORTH]), TEXT, GREEN, 16);
        entry("Debts", much(0), DIM, DIM, 14);
        diaryBox.addView(label("Why it changed", 12, BLUE), below(12));
        line(diaryBox, 4, 4);
        JSONArray h = Scanner.history(this), first = Books.readingAt(h, start), last = end >= now ? null : Books.readingAt(h, end);
        if (first == null || end < now && last == null) note(diaryBox, "The app has no reading of your wealth from the start of this time, so it cannot compare yet.", DIM);
        else {
            double from = first.optDouble(1), to = last == null ? g[Core.WORTH] : last.optDouble(1), profit = Books.income(a) - Books.expenses(a), rest = to - from - profit;
            entry("Own capital at the start", much(from), TEXT, TEXT, 14);
            entry("Profit in the books", signed(profit), TEXT, profit >= 0 ? GREEN : RED, 14);
            entry("Not in the books", signed(rest), TEXT, rest >= 0 ? GREEN : RED, 14);
            line(diaryBox, 4, 4);
            entry("Own capital at the end", much(to), TEXT, GREEN, 14);
            if (less) note(diaryBox, "Compared since " + new java.text.SimpleDateFormat("d MMMM", Lang.locale()).format(new java.util.Date(start)) + ", the first day with a reading of your wealth.", GOLD);
        }
        note(diaryBox, "The game has no loans, so all you own is your own capital. The game values it at today's prices. Not in the books: coins from missions, battles and level-ups, changes in prices, prizes and goods not sold on the day you got them, and wear on gear you still use.", DIM);
    }

    /** Every account with both its sides. */
    private void renderLedger(java.util.Map<String, double[]> a) {
        LinearLayout h = across();
        h.addView(label("Account", 12, DIM), share(1));
        cell(label("Debit", 12, DIM), h, 74); cell(label("Credit", 12, DIM), h, 74);
        diaryBox.addView(h, below(10));
        double debit = 0, credit = 0;
        for (String[] k : ACCOUNTS) {
            double[] v = a.get(k[0]);
            if (v == null) continue;
            debit += v[0]; credit += v[1];
            line(diaryBox, 2, 2);
            LinearLayout r = across();
            r.setMinimumHeight(dp(32));
            r.addView(label(k[1], 13, TEXT), share(1));
            cell(number(v[0] > 0 ? much(v[0]) : "-", 13, v[0] > 0 ? TEXT : DIM), r, 74);
            cell(number(v[1] > 0 ? much(v[1]) : "-", 13, v[1] > 0 ? TEXT : DIM), r, 74);
            diaryBox.addView(r);
        }
        line(diaryBox, 4, 4);
        LinearLayout r = across();
        r.addView(label("Total", 14, TEXT), share(1));
        cell(number(much(debit), 13, GREEN), r, 74); cell(number(much(credit), 13, GREEN), r, 74);
        diaryBox.addView(r);
        note(diaryBox, "Debit is where value went, credit is where it came from. Every entry has both, so the totals are always equal. Buying steel is a debit to goods and a credit to coins. Upgrading a factory with it is a debit to factories and a credit to goods.", DIM);
    }
    private static String flowName(String kind) {
        return kind.equals("gear") ? "Gear" : kind.equals("wage") ? "Wages" : kind.equals("donation") ? "Donations" : kind.equals("articleTip") ? "Article tips"
                : kind.equals("applicationFee") ? "Application fees" : kind.equals("other") ? "Other" : Core.goodName(kind);
    }
    private static String signed(double v) { return (v > 0 ? "+" : "") + much(v); }

    private void renderDiary(final SharedPreferences p) {
        diaryBox.removeAllViews();
        if (!p.contains("apiKey")) { note(diaryBox, "Coins in and out, day by day, from your own records. This needs an API key, which you can add in Settings.", DIM); return; }
        JSONObject o = Scanner.json(Scanner.log(this), "diary:" + p.getString("userId", ""));
        if (o.has("bad")) note(diaryBox, o.optString("bad"), RED);
        if (!o.has("days")) { if (!o.has("bad")) note(diaryBox, Core.keyRefused ? "The game refuses your API key. Add it again in Settings." : "Reading your money records", GOLD); return; }
        int pick = p.getInt("diaryDays", 0), skip = pick == 1 ? 1 : 0, days = Math.max(1, pick);
        java.util.Calendar noon = java.util.Calendar.getInstance();
        noon.set(java.util.Calendar.HOUR_OF_DAY, 12); noon.set(java.util.Calendar.MINUTE, 0); noon.set(java.util.Calendar.SECOND, 0); // so that a change of clocks skips no day
        int view = p.getInt("booksView", PROFIT);
        long from = o.optLong("from"), start = noon.getTimeInMillis() - (skip + days - 1) * Core.DAY - 12 * Core.HOUR;
        start -= start % 60000;
        if (view != COINS) {
            JSONObject books = o.optJSONObject("books");
            if (books == null) { note(diaryBox, "Reading your money records", GOLD); return; }
            java.util.Map<String, double[]> a = Books.sum(books, skip, days, noon.getTimeInMillis());
            if (view == PROFIT) renderProfit(a);
            else if (view == CAPITAL) {
                long end = start + days * Core.DAY;
                int back = days; // the readings may not go back that far
                while (back > 1 && Books.readingAt(Scanner.history(this), end - back * Core.DAY) == null) back--;
                renderCapital(p, Books.sum(books, skip, back, noon.getTimeInMillis()), end - back * Core.DAY, end, back < days, System.currentTimeMillis());
            }
            else renderLedger(a);
            if (view == PROFIT) note(diaryBox, "The game does not say when you upgraded, so steel counts as put in when you bought it, up to what your factories hold.", DIM);
            readAgain(p, o, from, start);
            return;
        }
        java.util.List<Core.Flow> rows = Core.flows(o, skip, days, noon.getTimeInMillis());
        double in = 0, out = 0;
        for (Core.Flow f : rows) { in += f.in; out += f.out; }
        LinearLayout sum = across();
        fact(sum, "In", much(in), GREEN); fact(sum, "Out", much(out), RED); fact(sum, "Left", signed(in - out), in >= out ? GREEN : RED);
        diaryBox.addView(sum, below(8));
        if (rows.isEmpty()) note(diaryBox, "No coins came in or went out in this time.", TEXT);
        else {
            line(diaryBox, 8, 6);
            LinearLayout h = across();
            h.addView(label("From", 12, DIM), share(1));
            cell(label("In", 12, DIM), h, 72); cell(label("Out", 12, DIM), h, 72); cell(label("Left", 12, DIM), h, 78);
            diaryBox.addView(h);
        }
        for (final Core.Flow f : rows) {
            line(diaryBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(40));
            r.addView(label(flowName(f.kind), 14, TEXT), share(1));
            cell(number(f.in > 0 ? much(f.in) : "-", 13, f.in > 0 ? TEXT : DIM), r, 72);
            cell(number(f.out > 0 ? much(f.out) : "-", 13, f.out > 0 ? TEXT : DIM), r, 72);
            cell(number(signed(f.net()), 13, f.net() >= 0 ? GREEN : RED), r, 78);
            diaryBox.addView(r);
            if (f.kind.matches("wage|donation|articleTip|applicationFee|other")) continue;
            final String key = "diary " + f.kind;
            final LinearLayout more = column();
            if (f.sold > 0) more.addView(text("Sold " + Core.need(Math.round(f.sold)) + ", on average for " + close(f.in / f.sold) + " each", 12, DIM));
            if (f.bought > 0) more.addView(text("Bought " + Core.need(Math.round(f.bought)) + ", on average for " + close(f.out / f.bought) + " each", 12, DIM));
            more.setVisibility(opened.contains(key) ? View.VISIBLE : View.GONE);
            diaryBox.addView(more);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                boolean show = opened.add(key);
                if (!show) opened.remove(key);
                more.setVisibility(show ? View.VISIBLE : View.GONE);
            } });
        }
        if (o.optInt("odd") > 0) note(diaryBox, o.optInt("odd") + (o.optInt("odd") == 1 ? " record could not be read and is left out." : " records could not be read and are left out."), GOLD);
        note(diaryBox, "Only coins that moved, whatever they were for. Tap a good to see how many you sold and bought, and the average price. Coins from missions, battles and level-ups are not in these records.", DIM);
        readAgain(p, o, from, start);
    }
    private void readAgain(final SharedPreferences p, JSONObject o, long from, long start) {
        if (from > start) note(diaryBox, "The app has your records only since " + new java.text.SimpleDateFormat("d MMMM", Lang.locale()).format(new java.util.Date(from)) + ", so earlier coins are missing here.", GOLD);
        note(diaryBox, "Read at " + Scanner.time(o.optLong("at")) + ".", DIM);
        diaryBox.addView(button("Read my money records again", new View.OnClickListener() { public void onClick(View v) { p.edit().putBoolean("moneyWanted", true).apply(); reread(false); } }), below(8));
    }

    // ---- Price alerts ----
    private void buildPriceAlerts(final SharedPreferences p) {
        LinearLayout box = panel(pages[ECONOMY], "Price alerts", RED);
        priceList = column();
        box.addView(priceList);
        final java.util.List<String> codes = goodCodes(p);
        String[] names = new String[codes.size()];
        int at = 0;
        for (int i = 0; i < names.length; i++) { names[i] = Core.goodName(codes.get(i)); if (codes.get(i).equals("steel")) at = i; }
        final Spinner good = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, names);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        good.setAdapter(a);
        good.setSelection(at);
        good.setMinimumHeight(dp(48));
        good.setContentDescription(Lang.tr("Good to watch"));
        box.addView(good, below(8));
        choose(box, null, new String[]{"Goes above", "Goes below"}, new int[]{1, 0}, "alertUp", 1, new int[]{GREEN, RED}, null);
        LinearLayout r = across();
        alertPrice = new EditText(this);
        alertPrice.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        style(alertPrice, "Price", "Price to be told at");
        r.addView(alertPrice, share(1));
        LinearLayout.LayoutParams right = share(1); right.leftMargin = dp(8);
        r.addView(button("Add alert", new View.OnClickListener() { public void onClick(View v) {
            double d;
            try { d = Double.parseDouble(alertPrice.getText().toString().trim().replace(',', '.')); } catch (NumberFormatException e) { d = 0; }
            if (!(d > 0)) { say("Type a price first"); return; }
            synchronized (Scanner.ALERTS) { try {
                p.edit().putString("priceAlerts", Scanner.list(p, "priceAlerts").put(new JSONObject().put("i", codes.get(good.getSelectedItemPosition())).put("up", p.getInt("alertUp", 1) == 1).put("v", d)).toString()).apply();
            } catch (org.json.JSONException ignored) { } }
            alertPrice.setText("");
            Scanner.start(MainActivity.this);
            render();
        } }), right);
        box.addView(r, below(8));
    }

    private void renderPriceAlerts(final SharedPreferences p) {
        priceList.removeAllViews();
        JSONArray a = Scanner.list(p, "priceAlerts");
        if (a.length() == 0) note(priceList, "Pick a good and a price, and the app tells you when the market gets there.", DIM);
        for (int i = 0; i < a.length(); i++) {
            final String it = a.optJSONObject(i).optString("i");
            final double v = a.optJSONObject(i).optDouble("v");
            final boolean up = a.optJSONObject(i).optBoolean("up");
            LinearLayout r = across();
            LinearLayout name = column();
            name.addView(label(Core.goodName(it) + (up ? " above " : " below ") + Scanner.number(v), 14, up ? GREEN : RED));
            name.addView(text("Now " + coins(Scanner.price(p, it)) + (a.optJSONObject(i).optBoolean("armed", true) ? "" : ". Told you, waiting for it to move back"), 12, DIM));
            r.addView(name, share(1));
            r.addView(button("Remove", new View.OnClickListener() { public void onClick(View x) {
                synchronized (Scanner.ALERTS) {
                    JSONArray now = Scanner.list(p, "priceAlerts"), left = new JSONArray();
                    boolean gone = false;
                    for (int j = 0; j < now.length(); j++) {
                        JSONObject o = now.optJSONObject(j);
                        if (!gone && o.optString("i").equals(it) && o.optDouble("v") == v && o.optBoolean("up") == up) gone = true; else left.put(o);
                    }
                    p.edit().putString("priceAlerts", left.toString()).apply();
                }
                render();
            } }), new LinearLayout.LayoutParams(-2, -2));
            priceList.addView(r, below(6));
        }
    }

    // ---- Growth ----
    static final int[] GRAPH_COLOR = {GREEN, GOLD, RED, PURPLE, BLUE};
    private static final int[] GRAPH_OF = {Core.WORTH, Core.WORTH, Core.DAMAGE, Core.XP, Core.WORKS};

    private void renderGrowth(SharedPreferences p) {
        tiles.removeAllViews();
        Core.Player me = Scanner.player(p);
        JSONArray h = Scanner.history(this);
        long now = System.currentTimeMillis();
        LinearLayout box = panel(tiles, me == null ? "Player" : me.name + ", level " + me.level, GREEN);
        if (me == null || me.grown[Core.WORTH] <= 0) { note(box, "Your figures appear here once they are loaded.", DIM); }
        else {
            double[] g = me.grown;
            String[][] cells = {
                    {"Net worth", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.WORTH]), delta(h, Core.WORTH, now)}, {"Money", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.MONEY]), delta(h, Core.MONEY, now)},
                    {"Damage", Chart.number(g[Core.DAMAGE]), delta(h, Core.DAMAGE, now)}, {"XP", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.XP]), delta(h, Core.XP, now)},
                    {"Factories", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.COMPANIES]), delta(h, Core.COMPANIES, now)}, {"Goods and gear", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.ITEMS] + g[Core.GEAR]), null},
                    {"Works", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.WORKS]), delta(h, Core.WORKS, now)}, {"Cases opened", String.format(java.util.Locale.ENGLISH, "%,.0f", g[Core.CASES]), delta(h, Core.CASES, now)}};
            for (int i = 0; i < cells.length; i += 2) {
                LinearLayout r = new LinearLayout(this);
                for (int j = i; j < i + 2; j++) {
                    LinearLayout t = column();
                    t.setBackground(box(RAISED, LINE, 0));
                    t.setPadding(dp(10), dp(6), dp(10), dp(6));
                    t.addView(label(cells[j][0], 12, DIM));
                    t.addView(number(cells[j][1], 18, TEXT));
                    String s = cells[j][2] == null ? "" : cells[j][2];
                    t.addView(text(s, 12, s.startsWith("+") ? GREEN : s.startsWith("-") ? RED : DIM));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
                    if (j > i) lp.leftMargin = dp(6);
                    r.addView(t, lp);
                }
                box.addView(r, below(6));
            }
            String ranks = "";
            for (int k : new int[]{Core.RANK_WORTH, Core.RANK_DAMAGE, Core.RANK_LEVEL}) if (g[k] > 0) ranks += (ranks.isEmpty() ? "" : "   ") + Core.GROWN[k] + " " + String.format(java.util.Locale.ENGLISH, "%,.0f", g[k]);
            if (!ranks.isEmpty()) note(box, ranks, TEXT);
            double days = me.created > 0 ? (now - me.created) / (double) Core.DAY : 0;
            if (days >= 1) note(box, "Since you joined " + (int) days + (days < 2 ? " day" : " days") + " ago, on average " + Chart.number(g[Core.WORTH] / days) + " coins of worth, "
                    + Chart.number(g[Core.DAMAGE] / days) + " damage and " + Chart.number(g[Core.XP] / days) + " XP a day.", DIM);

            LinearLayout bars = panel(tiles, "Bars", BLUE);
            int[] colors = {GREEN, BLUE, GOLD};
            for (int i = 0; i < Core.BARS.length; i++) {
                if (me.bars[i] == null) continue;
                double v = me.barAt(i, now), most = me.bars[i][1];
                boolean full = v >= most - 1e-6;
                LinearLayout r = across();
                r.addView(label(Core.BARS[i][1], 13, TEXT), new LinearLayout.LayoutParams(dp(64), -2));
                for (int c = 0; c < 10; c++) {
                    View seg = new View(this);
                    seg.setBackgroundColor(v / most * 10 >= c + 0.5 ? colors[i] : LINE);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(10), 1);
                    lp.rightMargin = dp(2);
                    r.addView(seg, lp);
                }
                cell(number(Core.exact(v) + "/" + Core.most(most), 13, TEXT), r, 88);
                bars.addView(r, below(8));
                bars.addView(text(full ? "Full, losing " + Core.exact(me.bars[i][2]) + " an hour" : "Full " + when(me.fullAt(i), now), 12, full ? RED : DIM));
            }
        }
        renderGraph(p, h, now);
    }

    /** The change over the last day, or over as much of it as the history covers. */
    private static String delta(JSONArray h, int figure, long now) {
        double v = Core.change(h, figure, now - Core.DAY, now);
        if (Double.isNaN(v)) return "";
        long from = Math.max(now - Core.DAY, h.optJSONArray(0).optLong(0)), to = h.optJSONArray(h.length() - 1).optLong(0), min = Math.max(1, (to - from) / Scanner.MIN);
        String over = min < 60 ? min + " min" : Math.round(min / 60.0) + " h";
        return (v > 0.04 ? "+" : "") + (Math.abs(v) < 0.05 ? "No change" : Chart.number(v)) + " in " + over;
    }

    /** The borders between the bars of a graph: hours for today and a day, days or weeks for longer. */
    private static long[] borders(int days, long first, long now) {
        if (days == 1) {
            long[] edges = new long[13];
            for (int i = 0; i <= 12; i++) edges[i] = now - (12 - i) * 2 * Core.HOUR;
            return edges;
        }
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(now);
        if (days != -1) c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);
        int step = 1, n = days == -1 ? c.get(java.util.Calendar.HOUR_OF_DAY) + 1 : days;
        if (days == 0) {
            n = (int) Math.max(7, (now - first) / Core.DAY + 2);
            if (n > 60) { step = 7; n = Math.min(104, n / 7 + 1); }
        }
        long[] edges = new long[n + 1];
        edges[n] = now;
        for (int i = n - 1; i >= 0; i--) { edges[i] = c.getTimeInMillis(); if (days == -1) c.add(java.util.Calendar.HOUR_OF_DAY, -1); else c.add(java.util.Calendar.DAY_OF_MONTH, -step); }
        return edges;
    }

    private void renderGraph(SharedPreferences p, JSONArray h, long now) {
        int which = p.getInt("graph", 0), days = p.getInt("graphDays", 7), figure = GRAPH_OF[which];
        long first = h.length() == 0 ? now : h.optJSONArray(0).optLong(0);
        boolean total = which != 1 && p.getInt("graphLine", 0) == 1, line = which == 1 || total; // worth is a line already, and its bars are Income
        graphStyle.setVisibility(which == 1 ? View.GONE : View.VISIBLE);
        if (h.length() < 2) {
            chart.setVisibility(View.GONE);
            graphNote.setText("The graph starts with your first reading today and fills in from here, because the game does not give past figures. It needs a second reading to draw anything.");
            return;
        }
        chart.setVisibility(View.VISIBLE);
        long[] edges; // the borders between bars, or the moments along the line
        String format;
        if (which == 1) {
            edges = new long[]{days == 0 ? first : now - days * Core.DAY};
            format = "d MMM";
        } else {
            edges = borders(days, first, now);
            format = days == 1 ? "HH:mm" : "d MMM";
        }
        if (line) { // from where the bars would start, to the last reading
            long end = Math.min(now, h.optJSONArray(h.length() - 1).optLong(0)), from = Math.min(end, Math.max(first, edges[0]));
            edges = new long[61];
            for (int i = 0; i <= 60; i++) edges[i] = from + (end - from) * i / 60;
            format = end - from < 2 * Core.DAY ? "EEE HH:mm" : end - from < 9 * Core.DAY ? "d MMM HH:mm" : "d MMM";
        }
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(format, Lang.locale());
        int n = line ? edges.length : edges.length - 1;
        double[] v = new double[n];
        String[] l = new String[n];
        for (int i = 0; i < n; i++) {
            v[i] = line ? Core.figureAt(h, figure, edges[i]) - (total ? Core.figureAt(h, figure, edges[0]) : 0) : Core.change(h, figure, edges[i], edges[i + 1]);
            l[i] = f.format(new java.util.Date(edges[i]));
        }
        chart.show(v, l, !line, GRAPH_COLOR[which]);
        long from = Math.max(first, edges[0]), to = Math.min(now, h.optJSONArray(h.length() - 1).optLong(0));
        double all = Core.change(h, figure, from, to), span = (to - from) / (double) Core.DAY;
        String unit = new String[]{" coins", " coins", " damage", " XP", " works"}[which];
        String s = Double.isNaN(all) ? "No readings in this range yet." : (all > 0 ? "+" : "") + Chart.number(all) + unit + " in this range" + (span >= 1 ? ", about " + Chart.number(all / span) + " a day" : "") + ".";
        if (which <= 1) s += " Net worth counts money, factories, goods and gear, so spending on food or ammo and price changes move it too.";
        if (total) s += " The line adds everything up from the start of the range.";
        graphNote.setText(s + " Tap the graph to read a value.");
        chart.setContentDescription(Lang.tr(new String[]{"Income", "Net worth", "Damage", "XP", "Works"}[which] + " graph. " + s));
    }

    // ---- Economy ----
    private static String coins(double v) { return String.format(java.util.Locale.ENGLISH, v < 1 ? "%.4f" : v < 10 ? "%.3f" : "%.2f", v); }

    private static java.util.List<Core.Good> allGoods(SharedPreferences p) {
        try { return Core.goods(new JSONObject(p.getString("recipes", "{}")), new JSONObject(p.getString("goods", "{}"))); }
        catch (org.json.JSONException e) { return new java.util.ArrayList<Core.Good>(); }
    }

    /** What each factory's engine earns, whether another good would pay, and when storage fills. */
    // ---- Trainer ----
    /** A number with decimals, saved under key. */
    private EditText decimal(final SharedPreferences p, final String key, float start, String about) {
        EditText e = field(0, "0", about, 6, null);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        float v = p.getFloat(key, start);
        e.setText(v == Math.round(v) ? String.valueOf(Math.round(v)) : String.valueOf(v));
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) {
                float v = 0;
                try { v = Float.parseFloat(s.toString().trim().replace(',', '.')); } catch (NumberFormatException ignored) { }
                p.edit().putFloat(key, v).apply();
                if (current == STAFF) renderTrainer(p);
            }
        });
        return e;
    }
    private void four(LinearLayout box, SharedPreferences p, String[] names, String[] keys, float[] start) {
        LinearLayout r = new LinearLayout(this);
        for (int i = 0; i < names.length; i++) {
            LinearLayout.LayoutParams lp = share(1);
            if (i > 0) lp.leftMargin = dp(6);
            r.addView(named(names[i], decimal(p, keys[i], start[i], names[i])), lp);
        }
        box.addView(r, below(8));
    }

    // ---- employees ----
    private LinearLayout staffBox;
    private JSONArray staff(SharedPreferences p) { return Scanner.list(Scanner.log(this), "staff:" + p.getString("userId", "")); }
    private void keep(SharedPreferences p, JSONArray a) { Scanner.log(this).edit().putString("staff:" + p.getString("userId", ""), a.toString()).apply(); render(); }
    /** The player's own list of employees: what each earns now and who gains most from a session. */
    private void renderStaff(final SharedPreferences p) {
        staffBox.removeAllViews();
        final JSONArray a = staff(p), mine = Scanner.list(p, "factories");
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        final java.util.Map<String, Integer> where = new java.util.HashMap<String, Integer>(), count = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < mine.length(); i++) where.put(mine.optJSONObject(i).optString("name"), i);
        for (int i = 0; i < a.length(); i++) { String f = a.optJSONObject(i).optString("f"); count.put(f, (count.containsKey(f) ? count.get(f) : 0) + 1); }
        Core.Player me = Scanner.player(p);
        double market = market(by.values());
        final java.util.List<Object[]> rows = new java.util.ArrayList<Object[]>(); // {employee, profit, worth of a session, sessions, place in the list}
        double sum = 0; int left = 0, lost = 0;
        Trainer.Man[] men = new Trainer.Man[a.length()];
        for (int i = 0; i < men.length; i++) {
            JSONObject e = a.optJSONObject(i);
            Integer at = where.get(e.optString("f"));
            Core.Factory f = at == null ? null : Core.Factory.parse(mine.optJSONObject(at), 0);
            if (f != null && by.containsKey(f.item)) men[i] = fit(Trainer.man(e, f, by.get(f.item), count.get(e.optString("f")) - 1), me, market);
        }
        meet(men, a);
        for (int i = 0; i < a.length(); i++) {
            JSONObject e = a.optJSONObject(i);
            Integer at = where.get(e.optString("f"));
            Core.Factory f = at == null ? null : Core.Factory.parse(mine.optJSONObject(at), 0);
            Core.Good g = f == null ? null : by.get(f.item);
            if (g == null) { rows.add(new Object[]{e, Double.NaN, 0.0, e.optInt("s"), i}); left += e.optInt("s"); lost++; continue; }
            Trainer.Man m = men[i];
            double one = m.left > 0 ? Trainer.session(m, 0) : 0;
            sum += m.profit(); left += m.left;
            rows.add(new Object[]{e, m.profit(), one, m.left, i});
        }
        java.util.Collections.sort(rows, new java.util.Comparator<Object[]>() { public int compare(Object[] x, Object[] y) { return Double.compare((Double) y[2], (Double) x[2]); } });
        if (a.length() == 0) { note(staffBox, "Paste your employees here to see what each earns and who to train first. You can also fill in the Trainer below and tap Save as employee.", DIM); return; }
        LinearLayout top = across();
        fact(top, "Employees", String.valueOf(a.length()), TEXT);
        fact(top, "Profit a day", two(sum), sum >= 0 ? GREEN : RED);
        fact(top, "Sessions left", String.valueOf(left), GOLD);
        staffBox.addView(top, below(6));
        for (Object[] x : rows) {
            final JSONObject e = (JSONObject) x[0];
            line(staffBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            LinearLayout l = column();
            l.addView(label(e.optString("n"), 14, e.optString("n").equals(p.getString("trWho", "")) ? GOLD : TEXT));
            boolean known = !Double.isNaN((Double) x[1]);
            l.addView(text(e.optString("f") + (known ? ", " + two((Double) x[1]) + " a day" : ""), 12, DIM));
            r.addView(l, share(1));
            two(r, (Integer) x[3] == 0 ? "Trained" : known ? plus((Double) x[2]) : "?", (Integer) x[3] == 0 ? "" : "a session, " + x[3] + " left", 116, (Integer) x[3] == 0 ? DIM : GREEN);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { load(p, e, where); } });
            staffBox.addView(r);
        }
        if (lost > 0) note(staffBox, lost + (lost == 1 ? " employee works" : " employees work") + " in a factory the app does not know, or its prices are still loading.", GOLD);
        note(staffBox, "Those who gain most from a session come first. Tap one to open them in the Trainer. The app cannot read employees from the game, so paste them again after a training.", DIM);
    }
    /** What a unit of work is paid on average: about what the middle raw good earns. The game's own figure is not public. */
    private static double market(java.util.Collection<Core.Good> goods) {
        java.util.List<Double> raw = new java.util.ArrayList<Double>();
        for (Core.Good g : goods) if (g.raw && g.perWork() > 0) raw.add(g.perWork());
        java.util.Collections.sort(raw);
        return raw.isEmpty() ? 0 : raw.get(raw.size() / 2);
    }
    private static Trainer.Man fit(Trainer.Man m, Core.Player me, double market) { m.market = market; m.manage = me == null ? 0 : me.manage; return m; }
    /** Tells each of these employees who works beside them. men and a are in the same order, and some may be null. */
    private static void meet(Trainer.Man[] men, JSONArray a) {
        for (int i = 0; i < men.length; i++) {
            if (men[i] == null) continue;
            java.util.List<Trainer.Man> crew = new java.util.ArrayList<Trainer.Man>();
            for (int j = 0; j < men.length; j++) if (j != i && men[j] != null && a.optJSONObject(j).optString("f").equals(a.optJSONObject(i).optString("f"))) crew.add(men[j]);
            men[i].crew = crew;
        }
    }
    /** Percent that Management adds to everybody's output. */
    private static double company(Core.Player me) { return 2 * (me == null ? 1 : me.boss); }

    private static final java.util.Map<String, double[]> RECRUITS = new java.util.HashMap<String, double[]>();
    /** Whether each employee brings more from now on than the best of three recruits would over a career. */
    private void renderKeep(final SharedPreferences p) {
        keepBox.removeAllViews();
        JSONArray a = staff(p), mine = Scanner.list(p, "factories");
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        Core.Player me = Scanner.player(p);
        if (a.length() == 0 || mine.length() == 0 || by.isEmpty() || me == null) { note(keepBox, a.length() == 0 ? "Paste your employees first." : "This needs your factories and prices, which are still loading.", DIM); return; }
        final java.util.Map<String, Integer> where = new java.util.HashMap<String, Integer>();
        java.util.Map<String, Integer> count = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < mine.length(); i++) where.put(mine.optJSONObject(i).optString("name"), i);
        for (int i = 0; i < a.length(); i++) { String f = a.optJSONObject(i).optString("f"); count.put(f, (count.containsKey(f) ? count.get(f) : 0) + 1); }
        double market = market(by.values()), best = 0;
        for (int i = 0; i < mine.length(); i++) { Core.Good g = by.get(mine.optJSONObject(i).optString("itemCode")); if (g != null) best = Math.max(best, g.perWork()); }
        double energy = me.work * best / 10; // coins that 10 energy of one's own work would bring, for each energy
        java.util.List<Object[]> rows = new java.util.ArrayList<Object[]>(); // {name, factory, from now on, a recruit, share of hands that are better}
        if (RECRUITS.size() > 60) RECRUITS.clear();
        Trainer.Man[] men = new Trainer.Man[a.length()];
        for (int i = 0; i < men.length; i++) {
            JSONObject e = a.optJSONObject(i);
            Integer at = where.get(e.optString("f"));
            Core.Factory f = at == null ? null : Core.Factory.parse(mine.optJSONObject(at), 0);
            if (f != null && by.containsKey(f.item)) men[i] = fit(Trainer.man(e, f, by.get(f.item), count.get(e.optString("f")) - 1), me, market);
        }
        meet(men, a);
        for (int i = 0; i < a.length(); i++) {
            JSONObject e = a.optJSONObject(i);
            if (men[i] == null) continue;
            Core.Factory f = Core.Factory.parse(mine.optJSONObject(where.get(e.optString("f"))), 0);
            Core.Good g = by.get(f.item);
            java.util.List<Trainer.Man> crew = new java.util.ArrayList<Trainer.Man>();
            double cheer = 0, extra = 0;
            boolean comic = false;
            for (int j = 0; j < men.length; j++) if (j != i && men[j] != null && a.optJSONObject(j).optString("f").equals(e.optString("f"))) {
                crew.add(men[j]);
                if (men[j].has.contains("Foreman")) cheer += 9;
                if (men[j].has.contains("Bully")) cheer -= 10;
                if (men[j].has.contains("Mentor")) extra += 2;
                comic |= men[j].has.contains("Comic");
            }
            if (comic) cheer += 10;
            int beside = count.get(e.optString("f")) - 1;
            Trainer.Man m = men[i], shape = fit(new Trainer.Man(), me, market);
            shape.price = g.perWork(); shape.raw = g.raw; shape.engine = f.engine; shape.storage = f.storage; shape.coworkers = beside;
            String key = f.item + "/" + Math.round(shape.price * 2000) + "/" + Math.round(market * 2000) + "/" + me.manage + "/" + Math.round(energy * 50) + "/" + beside + "/" + f.engine + "/" + f.storage + "/" + e.optInt("g") + "/" + cheer + "/" + extra + "/" + e.optDouble("k", 0) + "/" + me.boss;
            double[] hands = RECRUITS.get(key);
            if (hands == null) { hands = Trainer.recruits(shape, company(me) + e.optDouble("k", 0), e.optInt("g"), cheer, extra, energy, 200); RECRUITS.put(key, hands); }
            double others = Trainer.others(m, crew), now = Trainer.future(m, energy) + others, sum = 0;
            int better = 0;
            for (double v : hands) { sum += v; if (v > now) better++; }
            rows.add(new Object[]{e.optString("n"), e.optString("f"), now, sum / hands.length, better / (double) hands.length, others, m, e});
        }
        java.util.Collections.sort(rows, new java.util.Comparator<Object[]>() { public int compare(Object[] x, Object[] y) { int k = Double.compare((Double) y[4], (Double) x[4]); return k != 0 ? k : Double.compare((Double) x[2] - (Double) x[3], (Double) y[2] - (Double) y[3]); } });
        int out = 0, low = 0;
        for (Object[] x : rows) { if ((Double) x[4] >= 0.9) out++; else if ((Double) x[4] > 0.5) low++; }
        LinearLayout top = across();
        fact(top, "Replace", String.valueOf(out), out > 0 ? RED : GREEN);
        fact(top, "Below average", String.valueOf(low), low > 0 ? GOLD : GREEN);
        fact(top, "Keep", String.valueOf(rows.size() - out - low), GREEN);
        keepBox.addView(top, below(6));
        for (Object[] x : rows) {
            line(keepBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            LinearLayout l = column();
            l.addView(label((String) x[0], 14, TEXT));
            l.addView(text(x[1] + ". Brings " + two((Double) x[2]) + " a day from now on, a recruit " + two((Double) x[3]), 12, DIM));
            Trainer.Man m = (Trainer.Man) x[6];
            final JSONObject e = (JSONObject) x[7];
            if (Math.abs((Double) x[5]) >= 0.005) l.addView(text("Of that, " + plus((Double) x[5]) + " through coworkers", 12, (Double) x[5] > 0 ? GREEN : RED));
            java.util.List<String> more = Trainer.unpriced(m);
            if (!more.isEmpty()) { StringBuilder names = new StringBuilder(); for (String t : more) names.append(names.length() == 0 ? "" : ", ").append(Lang.tr(t)); l.addView(text("Not in the figure: " + names, 12, BLUE)); }
            if (m.has.contains("Diamond in the Rough") && m.gem == 0) l.addView(text("Tap, and set in the Trainer which stat Diamond in the Rough gives", 12, GOLD));
            r.addView(l, share(1));
            final java.util.Map<String, Integer> places = where;
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { load(p, e, places); } });
            double s = (Double) x[4];
            two(r, s >= 0.9 ? "Replace" : s > 0.5 ? "Below average" : "Keep", Math.round(s * 100) + "% of hands better", 124, s >= 0.9 ? RED : s > 0.5 ? GOLD : GREEN);
            keepBox.addView(r);
        }
        note(keepBox, "Replace: at least 9 in 10 hands of three hold somebody who brings more over a whole career. Below average: more than half do, so replace only for a candidate you really like.", DIM);
        note(keepBox, "Counted for both: every training session left, the energy it costs at what your own work earns, traits that change with age or days here, what coworkers gain or lose, and the 20% for one good that grows over 20 days. A recruit takes over the same tool. Recruits are dealt as the game does with your Management, and hiring is counted like one session.", DIM);
        note(keepBox, "Firing is for good. Hiring is free, and a new hand of three costs 10 energy. Not counted: coworkers are unhappy for a while after somebody is fired. Estimates, so look at the candidates before you let anyone go.", DIM);
    }
    private LinearLayout keepBox;

    private void load(SharedPreferences p, JSONObject e, java.util.Map<String, Integer> where) {
        SharedPreferences.Editor d = p.edit().putString("trWho", e.optString("n"));
        String[][] k = {{"trProd", "p"}, {"trBonus", "b"}, {"trPay", "w"}, {"trHappy", "h"}, {"trLuck", "l"}, {"trAge", "a"}, {"trLeft", "s"}, {"trFree", "x"}};
        d.putFloat("trAge", Trainer.age(e, System.currentTimeMillis()));
        for (String[] s : k) if (s[1].equals("a")) continue; else if (e.has(s[1])) d.putFloat(s[0], (float) e.optDouble(s[1])); else if (s[0].equals("trFree")) d.putFloat(s[0], 0);
        d.putFloat("trDays", Trainer.hereNow(e, System.currentTimeMillis()));
        d.putFloat("trSpec", e.has("q") ? Trainer.specNow(e, System.currentTimeMillis()) : 0);
        if (e.has("q")) d.putFloat("trBonus", (float) e.optDouble("b") + Trainer.specNow(e, System.currentTimeMillis()) - e.optInt("q"));
        int with = -1;
        JSONArray a = staff(p);
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optString("f").equals(e.optString("f"))) with++;
        d.putFloat("trWith", Math.max(0, with));
        if (where.containsKey(e.optString("f"))) d.putInt("trFactory", where.get(e.optString("f")));
        d.apply();
        picked.clear();
        draw(); tab(STAFF); // the number boxes are filled when they are made
        render();
        scroll.post(new Runnable() { public void run() { scroll.smoothScrollTo(0, trainPanel.getTop()); } });
    }
    private LinearLayout trainPanel;
    private void saveEmployee(final SharedPreferences p) {
        final EditText in = new EditText(this);
        in.setSingleLine();
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        in.setText(p.getString("trWho", ""));
        in.setHint(Lang.tr("Their name"));
        in.setSelection(in.length());
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(in);
        new Ask(this).setTitle("Save as employee").setMessage("An employee with the same name is replaced.").setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                    String n = in.getText().toString().trim();
                    JSONArray mine = Scanner.list(p, "factories"), a = staff(p), out = new JSONArray();
                    if (n.isEmpty() || mine.length() == 0) { say("Type their name first"); return; }
                    try {
                        JSONObject e = new JSONObject().put("n", n).put("f", mine.optJSONObject(Math.min(p.getInt("trFactory", 0), mine.length() - 1)).optString("name"));
                        String[][] k = {{"trProd", "p"}, {"trBonus", "b"}, {"trPay", "w"}, {"trHappy", "h"}, {"trLuck", "l"}, {"trAge", "a"}, {"trLeft", "s"}, {"trFree", "x"}};
                        float[] usual = {4, 0, 1, 50, 1, 30, 4, 0};
                        for (int i = 0; i < k.length; i++) e.put(k[i][1], Math.round(p.getFloat(k[i][0], usual[i]) * 1000) / 1000.0);
                        e.put("u", System.currentTimeMillis()).put("c", Math.round(p.getFloat("trDays", 0)));
                        for (int i = 0; i < a.length(); i++) if ((a.getJSONObject(i).optString("n").equals(n) || a.getJSONObject(i).optString("n").equals(p.getString("trWho", ""))) && a.getJSONObject(i).has("m")) { int most = a.getJSONObject(i).optInt("m"); e.put("m", most).put("o", Math.max(0, most - e.optInt("s"))); if (a.getJSONObject(i).has("j")) e.put("j", a.getJSONObject(i).optInt("j")); if (a.getJSONObject(i).has("g")) e.put("g", a.getJSONObject(i).optInt("g")); for (String c : new String[]{"y", "z"}) if (a.getJSONObject(i).has(c)) e.put(c, a.getJSONObject(i).optInt(c)); }
                        int spec = Math.round(p.getFloat("trSpec", 0));
                        e.put("q", spec);
                        java.util.Set<String> has = new java.util.HashSet<String>();
                        int beside = 0;
                        for (int i = 0; i < a.length(); i++) {
                            JSONObject o = a.getJSONObject(i);
                            if (!o.optString("n").equals(n) && !o.optString("n").equals(p.getString("trWho", ""))) { if (o.optString("f").equals(e.optString("f"))) beside++; continue; }
                            JSONArray t = o.optJSONArray("t");
                            for (int q = 0; t != null && q < t.length(); q++) has.add(t.optString(q));
                        }
                        double place = Trainer.place(e.getDouble("b"), e.getDouble("h"), e.optInt("g"), has, beside, company(Scanner.player(p)), spec);
                        if (spec > 0 && Math.abs(place) < 40) { // the same for everybody in that factory
                            e.put("k", place);
                            for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optString("f").equals(e.optString("f"))) a.getJSONObject(i).put("k", place);
                        }
                        boolean there = false;
                        for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optString("n").equals(n) || a.getJSONObject(i).optString("n").startsWith("New at ") && a.getJSONObject(i).optString("n").equals(p.getString("trWho", ""))) { out.put(Trainer.clean(e.put("t", a.getJSONObject(i).optJSONArray("t")))); there = true; } else out.put(a.get(i));
                        if (!there) out.put(Trainer.clean(e));
                        p.edit().putString("trWho", n).apply();
                        keep(p, out);
                    } catch (org.json.JSONException e) { say("Could not save that"); }
                } }).show();
    }
    /** Takes the employees from the simulator's Workforce page, as copied by the player. Nothing is asked of that site. */
    private void pasteStaff() {
        android.content.ClipboardManager board = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        android.content.ClipData clip = board == null ? null : board.getPrimaryClip();
        CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).coerceToText(this);
        fillStaff(text == null ? "" : text.toString());
    }
    private void fillStaff(String text) {
        final SharedPreferences p = Scanner.prefs(this);
        JSONArray mine = Scanner.list(p, "factories");
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        if (mine.length() == 0 || by.isEmpty()) { say("Your factories and prices are still loading. Try again in a moment"); return; }
        java.util.List<String> firms = new java.util.ArrayList<String>();
        java.util.Map<String, Double> prices = new java.util.HashMap<String, Double>();
        java.util.Set<String> raw = new java.util.HashSet<String>();
        for (int i = 0; i < mine.length(); i++) {
            Core.Factory f = Core.Factory.parse(mine.optJSONObject(i), 0);
            Core.Good g = by.get(f.item);
            firms.add(f.name);
            if (g != null) { prices.put(f.name, g.perWork()); if (g.raw) raw.add(f.name); }
        }
        try {
            java.util.List<JSONObject> read = Trainer.pasted(text, firms);
            if (read.isEmpty()) { new Ask(this).setTitle("No employees found").setMessage("Open the simulator, load your name, and go to Economy, Workforce. Then select all the text on that page, copy it, and come back here.").setPositiveButton("OK", null).show(); return; }
            final JSONObject got = Trainer.merged(staff(p), read, prices, raw, market(by.values()), company(Scanner.player(p)), System.currentTimeMillis());
            StringBuilder s = new StringBuilder("Found " + read.size() + (read.size() == 1 ? " employee. " : " employees. "));
            s.append(got.optInt("kept")).append(" recognised from your list.");
            JSONArray added = got.getJSONArray("added"), gone = got.getJSONArray("gone");
            if (added.length() > 0) s.append("\n\nNew: ").append(names(added)).append(".\nThe copy has no names, ages or luck, so tap each new one and fill those in.");
            if (gone.length() > 0) s.append("\n\nNo longer there: ").append(names(gone)).append(".");
            new Ask(this).setTitle("Save these employees?").setMessage(s.toString()).setNegativeButton("Cancel", null)
                    .setPositiveButton("Save", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { keep(p, got.optJSONArray("list")); } }).show();
        } catch (org.json.JSONException e) { say("Could not read that text"); }
        catch (NumberFormatException e) { say("Could not read that text"); }
    }
    private static String names(JSONArray a) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < a.length(); i++) s.append(i == 0 ? "" : ", ").append(a.optString(i));
        return s.toString();
    }

    private void removeEmployee(final SharedPreferences p) {
        final String n = p.getString("trWho", "");
        JSONArray a = staff(p), out = new JSONArray();
        for (int i = 0; i < a.length(); i++) if (!a.optJSONObject(i).optString("n").equals(n)) out.put(a.optJSONObject(i));
        if (out.length() == a.length()) { say("Tap an employee in the list first"); return; }
        p.edit().remove("trWho").apply();
        keep(p, out);
        say(n + " is off your list");
    }

    private void buildTrainer(final SharedPreferences p) {
        staffBox = column();
        LinearLayout people = panel(pages[STAFF], "My employees", GREEN), two = across();
        two.addView(button("Open the simulator", opens("https://sim.warera.app/economy/workforce")), share(1));
        LinearLayout.LayoutParams beside = share(1); beside.leftMargin = dp(8);
        two.addView(button("Paste employees", new View.OnClickListener() { public void onClick(View v) { pasteStaff(); } }), beside);
        people.addView(two, below(6));
        note(people, "Load your name there and open Economy, Workforce. Select all the text, copy it, and tap Paste employees here.", DIM);
        people.addView(staffBox);
        keepBox = column();
        panel(pages[STAFF], "Keep or replace", RED).addView(keepBox);
        LinearLayout move = panel(pages[STAFF], "Who works where", GREEN);
        move.addView(button("Find the best places", new View.OnClickListener() { public void onClick(View v) { findPlaces(p); } }));
        placeBox = column(); move.addView(placeBox);
        toolBox = column();
        panel(pages[STAFF], "Who holds which tool", GOLD).addView(toolBox);
        LinearLayout boss = panel(pages[STAFF], "Is a manager worth it?", BLUE);
        four(boss, p, new String[]{"Management points", "Wage a day"}, new String[]{"mgPoints", "mgWage"}, new float[]{11, 5.1f});
        bossBox = column(); boss.addView(bossBox);
        LinearLayout box = panel(pages[STAFF], "Trainer", PURPLE);
        trainPanel = box;
        note(box, "Which training card is worth most. The game's public data does not show employees, so copy the numbers from the Train screen.", DIM);
        four(box, p, new String[]{"Production", "Bonus %", "Pay x", "Happy"}, new String[]{"trProd", "trBonus", "trPay", "trHappy"}, new float[]{4, 0, 1, 50});
        four(box, p, new String[]{"Luck", "Age", "Coworkers", "Sessions"}, new String[]{"trLuck", "trAge", "trWith", "trLeft"}, new float[]{1, 30, 0, 4});
        four(box, p, new String[]{"From traits", "Days here", "Specialized %"}, new String[]{"trFree", "trDays", "trSpec"}, new float[]{0, 0, 0});
        choose(box, null, new String[]{"Com", "Unc", "Rare", "Epic", "Leg"}, new int[]{0, 1, 2, 3, 4}, "trTier", 0, new int[]{DIM, GREEN, BLUE, PURPLE, GOLD}, null);
        LinearLayout keep = across();
        keep.addView(button("Save as employee", new View.OnClickListener() { public void onClick(View v) { saveEmployee(p); } }), share(1));
        LinearLayout.LayoutParams gap = share(1); gap.leftMargin = dp(8);
        keep.addView(button("Remove employee", new View.OnClickListener() { public void onClick(View v) { removeEmployee(p); } }), gap);
        box.addView(keep, below(8));
        trainBox = column();
        box.addView(trainBox);
        LinearLayout tiers = panel(pages[STAFF], "Card tier list", RED);
        choose(tiers, null, new String[]{"The one in the Trainer", "Everyone in training"}, new int[]{0, 1}, "trAll", 1, new int[]{RED}, null);
        tierBox = column(); tiers.addView(tierBox);
    }

    private LinearLayout placeBox, toolBox, bossBox, tierBox;
    private java.util.List<Crew.One> team; private java.util.List<Crew.Room> rooms; private String teamKey = ""; private int[] placed; private String placeSaid = "";
    private Trainer.Man inTrainer;
    /** Loads the saved employees and factories for the optimizers, again only when something changed. */
    private boolean team(SharedPreferences p) {
        JSONArray a = staff(p), mine = Scanner.list(p, "factories");
        String key = a.toString().hashCode() + "/" + mine.toString().hashCode() + "/" + p.getLong("goodsAt", 0) + "/" + System.currentTimeMillis() / Core.DAY;
        if (key.equals(teamKey)) return !team.isEmpty();
        teamKey = key; placed = null; team = new java.util.ArrayList<Crew.One>(); rooms = new java.util.ArrayList<Crew.Room>();
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        for (int i = 0; i < mine.length(); i++) {
            Core.Factory f = Core.Factory.parse(mine.optJSONObject(i), 0);
            Core.Good g = by.get(f.item);
            if (g == null) continue;
            Crew.Room r = new Crew.Room();
            r.name = f.name; r.item = f.item; r.price = g.perWork(); r.raw = g.raw; r.engine = f.engine; r.storage = f.storage;
            for (int j = 0; j < a.length(); j++) if (a.optJSONObject(j).optString("f").equals(f.name) && a.optJSONObject(j).has("k")) r.place = a.optJSONObject(j).optDouble("k");
            rooms.add(r);
        }
        Trainer.Man[] men = crew(p, a, by);
        for (int i = 0; i < men.length; i++) if (men[i] != null) {
            Crew.One o = new Crew.One();
            o.m = men[i]; o.name = a.optJSONObject(i).optString("n"); o.tool = a.optJSONObject(i).optDouble("g", 0); o.at = -1;
            for (int r = 0; r < rooms.size(); r++) if (rooms.get(r).name.equals(a.optJSONObject(i).optString("f"))) o.at = r;
            if (o.at >= 0) team.add(o);
        }
        Crew.learn(team, rooms);
        return !team.isEmpty();
    }
    private void findPlaces(final SharedPreferences p) {
        if (!team(p)) { placeSaid = "Paste your employees first."; page(); return; }
        placeSaid = "Trying places…"; placed = null; page();
        final java.util.List<Crew.One> all = team; final java.util.List<Crew.Room> at = rooms;
        new Thread(new Runnable() { public void run() {
            try { Thread.sleep(50); } catch (InterruptedException ignored) { }
            final int[] best = Crew.places(all, at);
            runOnUiThread(new Runnable() { public void run() { if (isFinishing() || isDestroyed()) return; placeSaid = ""; if (all == team) placed = best; page(); } });
        } }).start();
    }
    private void renderPlaces(SharedPreferences p) {
        placeBox.removeAllViews();
        boolean known = team(p);
        if (!placeSaid.isEmpty()) note(placeBox, placeSaid, GOLD);
        if (placed == null) { if (placeSaid.isEmpty()) note(placeBox, known ? "Tries every swap of your employees between your factories, with what each trait does to the people beside them." : "Paste your employees first.", DIM); return; }
        int[] now = Crew.now(team);
        int moved = 0;
        for (int i = 0; i < now.length; i++) if (now[i] != placed[i]) moved++;
        double gain = Crew.total(team, rooms, placed, true) - Crew.total(team, rooms, now, true);
        if (moved == 0 || gain < 0.3) { placeBox.addView(text("Everybody is where they should be.", 15, GREEN), below(8)); placed = now; moved = 0; }
        else {
            placeBox.addView(text("Move " + moved + (moved == 1 ? " person" : " people") + " for about " + plus(gain) + " a day.", 15, GREEN), below(8));
            double[] was = new double[now.length], will = new double[now.length];
            for (int r = 0; r < rooms.size(); r++) for (int k = 0; k < 2; k++) {
                int[] w = k == 0 ? now : placed;
                java.util.List<Crew.One> here = new java.util.ArrayList<Crew.One>();
                for (int i = 0; i < w.length; i++) if (w[i] == r) here.add(team.get(i));
                double[] v = Crew.earn(here, rooms.get(r), r, true);
                for (int i = 0, n = 0; i < w.length; i++) if (w[i] == r) (k == 0 ? was : will)[i] = v[n++];
            }
            for (int i = 0; i < now.length; i++) if (now[i] != placed[i]) {
                line(placeBox, 3, 3);
                LinearLayout r = across(), c = column();
                c.addView(label(team.get(i).name, 14, TEXT));
                c.addView(text(rooms.get(now[i]).name + " → " + rooms.get(placed[i]).name, 12, GOLD));
                c.addView(text(why(i, now, placed), 12, DIM));
                r.addView(c, share(1));
                cell(number(plus(will[i] - was[i]), 14, will[i] >= was[i] ? GREEN : RED), r, 72);
                placeBox.addView(r);
            }
        }
        StringBuilder ask = new StringBuilder();
        for (Crew.One o : team) if (o.m.home == 0 && (o.m.has.contains("Cosmopolitan") || o.m.has.contains("Xenophobe") || o.m.has.contains("Nationalist"))) ask.append(ask.length() == 0 ? "" : ", ").append(o.name);
        if (ask.length() > 0) note(placeBox, "These depend on nationality, which is not filled in: " + ask + ". Open each employee in the Trainer and set Works in, also for those beside them.", GOLD);
        placeBox.addView(label("Who works well together", 14, GOLD), below(12));
        for (int r = 0; r < rooms.size(); r++) {
            StringBuilder who = new StringBuilder();
            for (int i = 0; i < placed.length; i++) if (placed[i] == r) who.append(who.length() == 0 ? "" : ", ").append(team.get(i).name);
            line(placeBox, 3, 3);
            placeBox.addView(label(rooms.get(r).name, 14, TEXT));
            placeBox.addView(text(who.length() == 0 ? "Nobody" : who.toString(), 12, DIM));
            java.util.List<Object[]> ties = Crew.ties(team, rooms, placed, r);
            if (ties.isEmpty()) placeBox.addView(text("No trait here depends on the others.", 12, DIM));
            for (Object[] t : ties) placeBox.addView(text(Lang.tr((String) t[1]) + " (" + t[0] + "): " + plus((Double) t[2]), 12, (Double) t[2] > 0.005 ? GREEN : (Double) t[2] < -0.005 ? RED : DIM));
        }
        note(placeBox, "Coins a day, on average over the next 30 days. A move sets the up to 20% for one good back to zero, and that is counted. Everyone abroad counts as from a different country, because the app does not know which.", DIM);
    }
    /** Why this move pays, in a few words. */
    private String why(int i, int[] now, int[] then) {
        Crew.One o = team.get(i);
        Crew.Room a = rooms.get(now[i]), b = rooms.get(then[i]);
        StringBuilder s = new StringBuilder();
        java.util.Map<String, Double> was = new java.util.HashMap<String, Double>();
        for (Object[] t : Crew.ties(team, rooms, now, now[i])) if (t[0].equals(o.name)) was.put((String) t[1], (Double) t[2]);
        for (Object[] t : Crew.ties(team, rooms, then, then[i])) if (t[0].equals(o.name)) {
            double d = (Double) t[2] - (was.containsKey(t[1]) ? was.get(t[1]) : 0);
            if (d > 0.2) s.append(Lang.tr(t[1] + " pays more here")).append(" (").append(plus(d)).append("). ");
        }
        if (b.price > a.price * 1.02) s.append(Lang.tr("Its good sells better.")).append(" ");
        if (b.place > a.place + 1) s.append(Lang.tr("The factory adds " + two(b.place - a.place) + "% more.")).append(" ");
        if (s.length() == 0) {
            StringBuilder in = new StringBuilder();
            for (int j = 0; j < now.length; j++) if (then[j] == now[i] && now[j] != now[i]) in.append(in.length() == 0 ? "" : ", ").append(team.get(j).name);
            s.append(in.length() == 0 ? Lang.tr("Works better beside the people there.") : Lang.tr("Makes room for " + in + "."));
        }
        return s.toString().trim();
    }
    private void renderTools(SharedPreferences p) {
        toolBox.removeAllViews();
        if (!team(p)) { note(toolBox, "Paste your employees first.", DIM); return; }
        boolean seen = false;
        JSONArray saved = staff(p);
        for (int i = 0; i < saved.length(); i++) seen |= saved.optJSONObject(i).has("g");
        if (!seen) { note(toolBox, "Your saved employees are from before the app could see tools. Copy them again from the simulator and tap Paste employees.", GOLD); return; }
        final double[] best = Crew.tools(team);
        double gain = 0;
        java.util.List<Integer> order = new java.util.ArrayList<Integer>();
        for (int i = 0; i < best.length; i++) { order.add(i); gain += Crew.percent(team.get(i)) * (team.get(i).tool(best[i]) - team.get(i).tool(team.get(i).tool)); }
        java.util.Collections.sort(order, new java.util.Comparator<Integer>() { public int compare(Integer a, Integer b) { int k = Double.compare(best[b], best[a]); return k != 0 ? k : Double.compare(Crew.percent(team.get(b)), Crew.percent(team.get(a))); } });
        toolBox.addView(text(gain < 0.05 ? "The tools are with the right people." : "Swapping tools brings about " + plus(gain) + " a day.", 15, gain < 0.05 ? GREEN : GOLD), below(4));
        Crew.One next = null; double most = 0;
        for (int i : order) {
            Crew.One o = team.get(i);
            double one = Crew.percent(o);
            if (best[i] <= 0) { double v = one * (o.tool(10.7) - o.tool(0)); if (v > most) { most = v; next = o; } }
            boolean change = Math.abs(best[i] - o.tool) > 0.01;
            line(toolBox, 3, 3);
            LinearLayout r = across(), c = column();
            c.addView(label(o.name, 14, change ? GOLD : TEXT));
            c.addView(text(Lang.tr(o.m.has.contains("Handy") ? "Handy adds 40% with any tool." : o.m.has.contains("Improviser") ? "Improviser makes 25% more without a tool." : "Each 1% brings " + number4(one) + " a day."), 12, DIM));
            r.addView(c, share(1));
            two(r, best[i] > 0 ? "+" + Math.round(best[i]) + "%" : "None", change ? (o.tool > 0 ? "now +" + Math.round(o.tool) + "%" : "now none") : "", 90, change ? GREEN : TEXT);
            toolBox.addView(r);
        }
        if (next != null) toolBox.addView(text("The next tool goes to " + next.name + ": about " + plus(most) + " a day for a common find.", 14, GREEN), below(8));
        note(toolBox, "A tool pays most with those who make the most work at the best price. It lasts 500 working hours, about 21 days, whoever holds it.", DIM);
        double one = next == null ? 0 : Crew.percent(next), steel = Scanner.price(p, "steel");
        if (one > 0) {
            toolBox.addView(label("Craft one for them", 14, GOLD), below(10));
            four(toolBox, new String[]{"Rarity", "Tool scraps", "Brings", "Per scrap"}, DIM, -1);
            for (int k = 1; k <= 6; k++) {
                double v = one * (next.tool(Crew.BOOST[k]) - next.tool(0)) * Math.min(Crew.TOOL_DAYS, next.m.days()) - Core.STEEL[k] * steel;
                four(toolBox, new String[]{SHORT[k], String.valueOf(Core.SCRAPS[k]), whole(v), two(v / Core.SCRAPS[k])}, TEXT, k == 1 ? 3 : -1);
            }
            note(toolBox, "Coins over its life, after the steel. Common ones give the most for each scrap, until everybody has a tool.", DIM);
        }
    }
    private void renderBoss(SharedPreferences p) {
        bossBox.removeAllViews();
        if (!team(p)) { note(bossBox, "Paste your employees first.", DIM); return; }
        double points = p.getFloat("mgPoints", 11), wage = p.getFloat("mgWage", 5.1f), top = -1e9;
        int at = -1;
        for (int r = 0; r < rooms.size(); r++) { double v = Crew.manager(team, r, points) - wage; if (v > top) { top = v; at = r; } }
        if (at < 0) return;
        bossBox.addView(text(top <= 0 ? "No. This manager costs more than they add in every factory." : top < wage * 0.1 ? "Hardly. The best place is " + rooms.get(at).name + ", for only " + plus(top) + " a day." : "Yes, in " + rooms.get(at).name + ": about " + plus(top) + " a day.", 15, top <= 0 ? RED : top < wage * 0.1 ? GOLD : GREEN), below(8));
        four(bossBox, new String[]{"Factory", "Adds", "After wage"}, DIM, -1);
        for (int r = 0; r < rooms.size(); r++) {
            double v = Crew.manager(team, r, points);
            LinearLayout x = across();
            x.addView(text(rooms.get(r).name, 13, v > wage ? GREEN : TEXT), share(1));
            for (String t : new String[]{two(v), plus(v - wage)}) { TextView n = number(t, 13, v > wage ? GREEN : TEXT); n.setGravity(Gravity.END); x.addView(n, share(1)); }
            bossBox.addView(x, below(6));
        }
        note(bossBox, "The most a manager is worth is what they add. That is 2% of what the employees of one factory make before bonuses, for each Management point. The engine gets nothing. So a manager pays more the better your staff is trained.", DIM);
        note(bossBox, "In January 2027 a manager cost about 0.46 a day for each point. Put in the wage you are asked.", DIM);
    }
    private static final int[] RANK_COLOR = {GOLD, PURPLE, BLUE, GREEN, DIM, RED};
    private void renderTiers(SharedPreferences p) {
        tierBox.removeAllViews();
        java.util.List<Trainer.Man> men = new java.util.ArrayList<Trainer.Man>();
        boolean all = p.getInt("trAll", 1) == 1;
        if (all && team(p)) for (Crew.One o : team) if (o.m.left > 0) men.add(o.m);
        if (men.isEmpty() && inTrainer != null) { men.add(inTrainer); all = false; }
        if (men.isEmpty()) { note(tierBox, "This needs your factories and prices, which are still loading.", DIM); return; }
        int days = 0;
        for (Trainer.Man m : men) days += m.days();
        note(tierBox, all ? "Average for the " + men.size() + " employees with trainings left, over about " + days / men.size() + " more days of work." : "For the employee in the Trainer, over " + days + " more days of work.", DIM);
        java.util.List<Object[]> list = Trainer.ranked(men);
        for (int k = 0; k < Trainer.RANKS.length; k++) {
            android.text.SpannableStringBuilder s = new android.text.SpannableStringBuilder();
            for (Object[] x : list) if (Trainer.rank((Double) x[1], (Boolean) x[2]) == k) {
                int tier = (Integer) x[3];
                if (s.length() > 0) part(s, " · ", DIM);
                part(s, Lang.tr((String) x[0]) + " ", tier < 0 ? (Boolean) x[2] ? RED : TEXT : tier == 0 ? DIM : RARITY_COLOR[tier + 1]);
                part(s, String.valueOf(Math.round((Double) x[1])), k == 5 ? RED : GREEN);
            }
            if (s.length() == 0) continue;
            line(tierBox, 4, 4);
            LinearLayout r = across();
            r.setGravity(Gravity.TOP);
            TextView t = label(Trainer.RANKS[k], 18, RANK_COLOR[k]), v = text("", 13, TEXT);
            v.setText(s);
            r.addView(t, new LinearLayout.LayoutParams(dp(40), -2));
            r.addView(v, share(1));
            tierBox.addView(r);
        }
        note(tierBox, "Coins over the rest of their career, compared with taking nothing. S: 50 or more with no drawback. A: 25 or more, also with a drawback. B: 10 or more. C: 5 or more. D: less. NO: nothing or a loss.", DIM);
        note(tierBox, "Cards have the color of their rarity, traits are white, and red ones have a drawback. Traits with a condition count as if it holds. Talks to Machines and Loner only pay for somebody who works alone.", DIM);
    }

    private void renderTrainer(final SharedPreferences p) {
        trainBox.removeAllViews();
        final JSONArray mine = Scanner.list(p, "factories");
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        if (mine.length() == 0 || by.isEmpty()) { note(trainBox, "This needs your factories and prices, which are still loading.", DIM); return; }
        final int at = Math.min(p.getInt("trFactory", 0), mine.length() - 1);
        Core.Factory f = Core.Factory.parse(mine.optJSONObject(at), 0);
        Core.Good g = by.get(f.item);
        final String[] names = new String[mine.length()];
        for (int i = 0; i < names.length; i++) { Core.Factory o = Core.Factory.parse(mine.optJSONObject(i), 0); names[i] = o.name + " (" + Core.goodName(o.item) + ", engine " + o.engine + ")"; names[i] = Lang.tr(names[i]); }
        trainBox.addView(button(f.name, new View.OnClickListener() { public void onClick(View v) {
            new Ask(MainActivity.this).setTitle("Where they will work").setItems(names, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { p.edit().putInt("trFactory", i).apply(); renderTrainer(p); } }).show();
        } }), below(8));
        note(trainBox, Core.goodName(f.item) + ", engine " + f.engine + ", storage " + f.storage + ". Tap to change the factory.", DIM);
        if (g == null) { note(trainBox, "There is no price for this good yet.", RED); return; }
        Trainer.Man m = new Trainer.Man();
        m.production = p.getFloat("trProd", 4); m.bonus = 1 + p.getFloat("trBonus", 0) / 100; m.pay = p.getFloat("trPay", 1); m.happy = p.getFloat("trHappy", 50);
        m.luck = (int) p.getFloat("trLuck", 1); m.age = (int) p.getFloat("trAge", 30); m.coworkers = (int) p.getFloat("trWith", 0); m.left = (int) p.getFloat("trLeft", 4);
        m.extra = p.getFloat("trFree", 0); m.price = g.perWork(); m.raw = g.raw; m.engine = f.engine; m.storage = f.storage;
        fit(m, Scanner.player(p), market(by.values()));
        inTrainer = m;
        JSONArray known = staff(p);
        for (int i = 0; i < known.length(); i++) if (known.optJSONObject(i).optString("n").equals(p.getString("trWho", ""))) { JSONArray t = known.optJSONObject(i).optJSONArray("t"); for (int j = 0; t != null && j < t.length(); j++) m.has.add(t.optString(j)); m.gem = known.optJSONObject(i).optInt("j"); if (known.optJSONObject(i).has("q")) m.spec = Trainer.specNow(known.optJSONObject(i), System.currentTimeMillis()); }
        m.here = (int) p.getFloat("trDays", 0);
        if (m.has.contains("Diamond in the Rough")) {
            final String[] stats = {"Not known yet", "Production", "Luck", "Happiness"};
            trainBox.addView(button("Diamond in the Rough gives: " + stats[m.gem], new View.OnClickListener() { public void onClick(View v) {
                new Ask(MainActivity.this).setTitle("Which stat does it add to?").setItems(Lang.all(stats), new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { mark(p, "j", i); } }).show();
            } }), below(8));
        }
        JSONObject who = null;
        for (int i = 0; i < known.length(); i++) if (known.optJSONObject(i).optString("n").equals(p.getString("trWho", ""))) who = known.optJSONObject(i);
        if (who != null) {
            final String[] sexes = {"Not known yet", "Woman", "Man"}, homes = {"Not known yet", "Their own country", "Abroad"};
            LinearLayout r = across();
            r.addView(button("Sex: " + sexes[who.optInt("y")], new View.OnClickListener() { public void onClick(View v) { ask(p, "Sex", "y", sexes); } }), share(1));
            LinearLayout.LayoutParams gap = share(1); gap.leftMargin = dp(8);
            r.addView(button("Works in: " + homes[who.optInt("z")], new View.OnClickListener() { public void onClick(View v) { ask(p, "Where do they work?", "z", homes); } }), gap);
            trainBox.addView(r, below(8));
            note(trainBox, "Some traits of coworkers depend on these two.", DIM);
        }
        // The people beside them, if as many are saved there as the box says.
        java.util.List<Trainer.Man> crew = new java.util.ArrayList<Trainer.Man>();
        StringBuilder beside = new StringBuilder();
        for (int i = 0; i < known.length(); i++) {
            JSONObject e = known.optJSONObject(i);
            if (e == who || !e.optString("f").equals(f.name)) continue;
            crew.add(fit(Trainer.man(e, f, g, m.coworkers), Scanner.player(p), m.market));
            beside.append(beside.length() == 0 ? "" : ", ").append(e.optString("n"));
        }
        if (!crew.isEmpty() && crew.size() == m.coworkers) { m.crew = crew; note(trainBox, "Coworkers counted: " + beside + ".", DIM); }
        else if (m.coworkers > 0) note(trainBox, "Coworkers are not counted, because this factory does not have that many saved employees.", GOLD);
        note(trainBox, "Earns " + two(m.earns()) + " and costs " + two(m.wage()) + ", so " + two(m.profit()) + " a day for you.", m.profit() < 0 ? RED : TEXT);

        java.util.List<Trainer.Trait> traits = Trainer.traits(m);
        double good = 0, bad = 0; int goods = 0, bads = 0;
        for (Trainer.Trait t : traits) if (picked.contains(t.name)) { if (t.kind == Trainer.BAD) { bad += t.worth; bads++; } else { good += t.worth; goods++; } }
        int tier = p.getInt("trTier", 0);
        trainBox.addView(label(Trainer.TIERS[tier] + " cards, best first", 14, GOLD), below(10));
        for (Trainer.Card c : Trainer.cards(m, tier, good, goods, bad, bads)) {
            line(trainBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(44));
            LinearLayout l = column();
            l.addView(label(c.name, 14, TEXT));
            l.addView(text(c.note + ".", 12, DIM));
            if (Math.abs(c.crew) >= 0.005) l.addView(text("Of that, " + plus(c.crew) + " through coworkers", 12, c.crew > 0 ? GREEN : RED));
            r.addView(l, share(1));
            cell(number(c.needs ? "?" : plus(c.worth), 14, c.needs ? DIM : c.worth > 0.005 ? GREEN : c.worth < -0.005 ? RED : DIM), r, 72);
            trainBox.addView(r);
        }
        note(trainBox, "Coins a day, compared with no card. Pick the highest one in your hand.", DIM);

        trainBox.addView(label("Traits, best first", 14, GOLD), below(12));
        note(trainBox, "Tap the traits named on your cards." + (m.has.isEmpty() ? "" : " Traits that cannot go with theirs are left out."), DIM);
        boolean all = opened.contains("all traits");
        int n = 0;
        for (final Trainer.Trait t : traits) {
            boolean on = picked.contains(t.name);
            if (!all && !on && n >= 8) continue;
            n++;
            line(trainBox, 3, 3);
            LinearLayout r = across();
            r.setMinimumHeight(dp(48));
            LinearLayout l = column();
            l.addView(label(t.name + (on ? " (chosen)" : m.has.contains(t.name) ? " (has it)" : ""), 14, on ? GOLD : t.kind == Trainer.GOOD ? GREEN : t.kind == Trainer.BAD ? RED : t.kind == Trainer.MIXED ? BLUE : TEXT));
            l.addView(text(t.note + ".", 12, DIM));
            if (Math.abs(t.crew) >= 0.005) l.addView(text("Of that, " + plus(t.crew) + " through coworkers", 12, t.crew > 0 ? GREEN : RED));
            r.addView(l, share(1));
            cell(number(plus(t.worth), 14, t.worth > 0.005 ? GREEN : t.worth < -0.005 ? RED : DIM), r, 72);
            r.setContentDescription(Lang.tr(t.name + ", " + plus(t.worth) + " coins a day" + (on ? ", chosen" : "")));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (!picked.remove(t.name)) picked.add(t.name); renderTrainer(p); } });
            trainBox.addView(r);
        }
        trainBox.addView(button(all ? "Show fewer" : "Show all " + traits.size() + " traits", new View.OnClickListener() { public void onClick(View v) { if (!opened.remove("all traits")) opened.add("all traits"); renderTrainer(p); } }), below(8));
        note(trainBox, "Estimates, averaged until they turn 65, a day being a year. Traits with a condition count as if it holds. Luck, toolboxes and recruits have no price here.", DIM);
    }
    private void ask(final SharedPreferences p, String title, final String key, String[] names) {
        new Ask(this).setTitle(title).setItems(Lang.all(names), new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { mark(p, key, i); } }).show();
    }
    /** Keeps one thing about the employee on the screen. */
    private void mark(SharedPreferences p, String key, int value) {
        JSONArray a = staff(p);
        try { for (int i = 0; i < a.length(); i++) if (a.getJSONObject(i).optString("n").equals(p.getString("trWho", ""))) a.getJSONObject(i).put(key, value); } catch (org.json.JSONException e) { return; }
        keep(p, a);
    }
    private final java.util.Set<String> picked = new java.util.HashSet<String>(); // traits named on the cards in hand
    private static String two(double v) { return String.format(java.util.Locale.ENGLISH, "%.2f", v); }
    private static String plus(double v) { return Math.abs(v) < 0.005 ? "0" : (v > 0 ? "+" : "") + two(v); }

    // ---- Build ----
    private LinearLayout whoBox, planned, switched, landed;
    private double[][] steps; private String stepSaid = "", landSaid = ""; private java.util.List<Builder.Land> lands;
    private String planSaid = ""; // what the Build tab is doing, or why it could not
    private Builder.Fighter planMan; private Builder.Plan plan, planNow; private Builder.Day planDay, planNowDay; private boolean planTypical; private String planFor = "";
    private Builder.Shop shop(SharedPreferences p) {
        double work = 0;
        for (Core.Good g : allGoods(p)) if (g.raw) work = Math.max(work, g.perWork());
        Builder.Shop s = new Builder.Shop(Scanner.json(p, "goods"), Scanner.sales(p), work > 0 ? work : 0.1);
        s.bounty = 1000 * p.getFloat("bBounty", 0.014f);
        return s;
    }
    private void buildBuilder(final SharedPreferences p) {
        LinearLayout who = panel(pages[BUILD], "Player", BLUE);
        whoBox = column();
        who.addView(whoBox);
        LinearLayout two = across();
        two.addView(button("Me", new View.OnClickListener() { public void onClick(View v) {
            String id = p.getString("userId", null);
            if (id == null) askName(null); else readFighter(id);
        } }), share(1));
        LinearLayout.LayoutParams beside = share(1); beside.leftMargin = dp(8);
        two.addView(button("Another player", new View.OnClickListener() { public void onClick(View v) { askFighter(null); } }), beside);
        who.addView(two, below(8));
        LinearLayout box = panel(pages[BUILD], "What for", GOLD);
        final TextView ends = text("", 13, TEXT);
        final android.widget.SeekBar bar = new android.widget.SeekBar(this);
        final Runnable say = new Runnable() { public void run() {
            boolean war = p.getInt("bKind", 0) == 1;
            int at = p.getInt(war ? "bWar" : "bEco", 0);
            if (bar.getProgress() != at) bar.setProgress(at);
            ends.setText(Lang.tr(war ? at == 0 ? "Most profit: fights for cases and prizes" : at == 20 ? "Most damage: for bounties and contracts" : "Mix: " + at * 5 + "% of the way from most profit to most damage"
                    : at == 0 ? "Most production: no fighting" : at == 20 ? "Even: the most damage your income still pays for" : "Mix: up to " + at * 5 + "% of the income goes into fighting"));
        } };
        choose(box, null, new String[]{"Economy", "War"}, new int[]{0, 1}, "bKind", 0, new int[]{GREEN, RED}, new Runnable() { public void run() { say.run(); plan = null; page(); } });
        bar.setMax(20);
        bar.setMinimumHeight(dp(48));
        bar.setContentDescription(Lang.tr("From income to damage"));
        box.addView(bar, below(8));
        box.addView(ends, below(2));
        bar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar b, int v, boolean user) { if (!user) return; p.edit().putInt(p.getInt("bKind", 0) == 1 ? "bWar" : "bEco", v).apply(); say.run(); }
            public void onStartTrackingTouch(android.widget.SeekBar b) { }
            public void onStopTrackingTouch(android.widget.SeekBar b) { if (Scanner.json(p, "fighter").optInt("v") == 2) findBuild(p); }
        });
        say.run();
        choose(box, "Change", new String[]{"Both", "Skills", "Gear"}, new int[]{0, 1, 2}, "bWhat", 0, new int[]{BLUE}, null);
        choose(box, "Up to", new String[]{"Rare", "Epic", "Leg", "Mythic"}, new int[]{3, 4, 5, 6}, "bRare", 4, new int[]{BLUE, PURPLE, GOLD, RED}, null);
        choose(box, "Pill?", new String[]{"Whichever", "Yes", "No"}, new int[]{0, 1, 2}, "bPill", 0, new int[]{BLUE}, null);
        choose(box, null, new String[]{"Keep my factories", "Factories may change"}, new int[]{0, 1}, "bKeep", 1, new int[]{BLUE}, null);
        four(box, p, new String[]{"Battle bonus %", "Fights a day", "Bounty per 1K"}, new String[]{"bBattle", "bFights", "bBounty"}, new float[]{50, 3, 0.014f});
        note(box, "In War the factories always stay. A bounty of 0.014 is the average of all fights, since many pay none. Put in 0.025 if you only fight where one is open.", DIM);
        box.addView(button("Find the best build", new View.OnClickListener() { public void onClick(View v) { findBuild(p); } }), below(8));
        planned = column();
        panel(pages[BUILD], "Best build", GREEN).addView(planned);
        LinearLayout when = panel(pages[BUILD], "When to switch", PURPLE);
        when.addView(button("Compare levels 10 to 50", new View.OnClickListener() { public void onClick(View v) { findSwitch(p); } }));
        switched = column(); when.addView(switched);
        LinearLayout land = panel(pages[BUILD], "Which country", BLUE);
        land.addView(button("Compare countries", new View.OnClickListener() { public void onClick(View v) { findLand(p); } }));
        landed = column(); land.addView(landed);
    }
    private Builder.Wish wish(SharedPreferences p) {
        Builder.Wish w = new Builder.Wish();
        w.rarity = p.getInt("bRare", 4); w.pill = p.getInt("bPill", 0);
        w.skills = p.getInt("bWhat", 0) != 2; w.gear = p.getInt("bWhat", 0) != 1;
        w.keep = p.getInt("bKind", 0) == 1 || p.getInt("bKeep", 1) == 0;
        w.battle = p.getFloat("bBattle", 50); w.fights = Math.max(1, p.getFloat("bFights", 3));
        return w;
    }
    private void askFighter(String problem) {
        final EditText in = new EditText(this);
        in.setSingleLine();
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        in.setHint(Lang.tr("Exactly as in the game"));
        in.setContentDescription(Lang.tr("Name of the player"));
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(in);
        new Ask(this).setTitle("Name of the player").setMessage(problem == null ? "The app reads the public skills and gear of this player." : problem)
                .setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Find", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                    String name = in.getText().toString().trim();
                    if (name.length() < 2) askFighter("Type at least 2 letters."); else findFighter(name);
                } }).show();
    }
    private void findFighter(final String name) {
        planSaid = "Looking for " + name + "…"; page();
        new Thread(new Runnable() { public void run() {
            java.util.List<String[]> got = null;
            try { got = new Core(Core.NET).findPlayers(name); } catch (Exception ignored) { }
            final java.util.List<String[]> found = got;
            runOnUiThread(new Runnable() { public void run() {
                if (isFinishing() || isDestroyed()) return;
                planSaid = ""; page();
                if (found == null) askFighter("Could not reach the game. Check your connection and try again.");
                else if (found.isEmpty()) askFighter("No player found called " + name + ".");
                else if (found.size() == 1) readFighter(found.get(0)[0]);
                else {
                    String[] names = new String[found.size()];
                    for (int i = 0; i < names.length; i++) names[i] = found.get(i)[1];
                    new Ask(MainActivity.this).setTitle("Which one?").setItems(names, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { readFighter(found.get(i)[0]); } }).setNegativeButton("Cancel", null).show();
                }
            } });
        } }).start();
    }
    private void readFighter(final String id) {
        final SharedPreferences p = Scanner.prefs(this);
        planSaid = "Reading skills and gear…"; page();
        new Thread(new Runnable() { public void run() {
            String bad = "";
            try {
                Core core = new Core(Core.NET);
                JSONObject u = (JSONObject) core.call("user.getUserById", new JSONObject().put("userId", id)), gear = core.worn(id);
                JSONObject f = Builder.Fighter.parse(u, gear, shop(p)).save();
                if (!id.equals(p.getString("userId", null)) || Scanner.list(p, "factories").length() == 0) f.put("fs", core.factories(id, System.currentTimeMillis()));
                p.edit().putString("fighter", f.toString()).apply();
            } catch (Exception e) { bad = "Could not read this player. Check your connection and try again."; }
            final String said = bad;
            runOnUiThread(new Runnable() { public void run() {
                if (isFinishing() || isDestroyed()) return;
                planSaid = said;
                if (said.isEmpty()) { plan = null; steps = null; lands = null; }
                page();
            } });
        } }).start();
    }
    private void findBuild(final SharedPreferences p) {
        final Builder.Shop shop = shop(p);
        final Builder.Fighter f = Builder.Fighter.load(Scanner.json(p, "fighter"), shop);
        if (f == null) { planSaid = "Choose a player first."; page(); return; }
        own(p, f, shop);
        final boolean war = p.getInt("bKind", 0) == 1;
        final double slide = p.getInt(war ? "bWar" : "bEco", 0) / 20.0;
        final Builder.Wish w = wish(p);
        plan = null; planSaid = "Trying builds…"; page();
        new Thread(new Runnable() { public void run() {
            try { Thread.sleep(60); } catch (InterruptedException ignored) { } // lets the screen show it first
            final Builder.Plan best = war ? Builder.war(f, shop, w, slide) : w.skills ? Builder.economy(f, shop, w, slide) : gearOnly(f, shop, w, slide);
            final Builder.Plan now = Builder.now(f, w);
            now.pill = best.pill;
            runOnUiThread(new Runnable() { public void run() {
                if (isFinishing() || isDestroyed()) return;
                plan = best; planNow = now; planMan = f; planSaid = ""; planTypical = shop.typical; planFor = f.name;
                planDay = Builder.day(f, best, shop, w.battle, w.fights); planNowDay = Builder.day(f, now, shop, w.battle, w.fights);
                page();
            } });
        } }).start();
    }
    /** With the skills as they are, the economy slider only decides how much of the income goes into fighting. */
    private static Builder.Plan gearOnly(Builder.Fighter f, Builder.Shop shop, Builder.Wish w, double slide) {
        Builder.Plan q = Builder.now(f, w);
        q.rest = true;
        if (slide <= 0) return q;
        w.part = Builder.ALL; w.goal = Builder.BUDGET; w.budget = -(1 - slide) * Builder.day(f, q, shop, 0, 1).of(Builder.MADE);
        return Builder.best(f, shop, w);
    }
    /** Fills in the player's factories: from the saved employees, or typical staff if those are not known. */
    private void own(SharedPreferences p, Builder.Fighter f, Builder.Shop shop) {
        boolean me = f.id.equals(p.getString("userId", ""));
        JSONArray at = me && Scanner.list(p, "factories").length() > 0 ? Scanner.list(p, "factories") : Scanner.json(p, "fighter").optJSONArray("fs"), a = staff(p);
        if (at == null) at = new JSONArray();
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : allGoods(p)) by.put(g.code, g);
        Trainer.Man[] men = me ? crew(p, a, by) : new Trainer.Man[0];
        int known = 0;
        for (Trainer.Man m : men) if (m != null) known++;
        f.guessed = known == 0;
        f.sites = new double[at.length()];
        double sum = 0, pays = 0;
        for (int i = 0; i < at.length(); i++) {
            Core.Factory c = Core.Factory.parse(at.optJSONObject(i), 0);
            Core.Good g = by.get(c.item);
            double rate = g == null ? shop.work * 0.9 : g.perWork(), v = c.engine * 24 * rate;
            if (known == 0) { v += 3 * STAFF_NET * rate / 0.1; f.crew += 3 * (0.02 * 6 * 6 * rate + 0.03); }
            for (int j = 0; j < men.length; j++) if (men[j] != null && a.optJSONObject(j).optString("f").equals(c.name)) { v += men[j].profit(); f.crew += men[j].percent(2) + 0.03; }
            f.sites[i] = -v; sum += v; pays++;
        }
        java.util.Arrays.sort(f.sites);
        for (int i = 0; i < f.sites.length; i++) f.sites[i] = -f.sites[i];
        double typical = shop.work * (3 * 24 + 3 * STAFF_NET / 0.1);
        f.fresh = pays > 0 ? Math.min(typical, 0.8 * sum / pays) : typical;
        f.build = 50 * Scanner.price(p, "concrete"); f.fit = 160 * Scanner.price(p, "steel"); // engine level 3 and a break room for three
    }
    /** What an ordinary employee leaves a day, at 0.1 coins for a point of work. */
    private static final double STAFF_NET = 5;
    /** The saved employees as the Trainer sees them, each knowing who works beside them. Those in unknown factories are null. */
    private Trainer.Man[] crew(SharedPreferences p, JSONArray a, java.util.Map<String, Core.Good> by) {
        JSONArray mine = Scanner.list(p, "factories");
        java.util.Map<String, Core.Factory> where = new java.util.HashMap<String, Core.Factory>();
        java.util.Map<String, Integer> count = new java.util.HashMap<String, Integer>();
        for (int i = 0; i < mine.length(); i++) { Core.Factory f = Core.Factory.parse(mine.optJSONObject(i), 0); where.put(f.name, f); }
        for (int i = 0; i < a.length(); i++) { String f = a.optJSONObject(i).optString("f"); count.put(f, (count.containsKey(f) ? count.get(f) : 0) + 1); }
        Trainer.Man[] men = new Trainer.Man[a.length()];
        double market = market(by.values());
        for (int i = 0; i < men.length; i++) {
            JSONObject e = a.optJSONObject(i);
            Core.Factory f = where.get(e.optString("f"));
            if (f != null && by.containsKey(f.item)) men[i] = fit(Trainer.man(e, f, by.get(f.item), count.get(e.optString("f")) - 1), Scanner.player(p), market);
        }
        meet(men, a);
        return men;
    }
    private void findSwitch(final SharedPreferences p) {
        final Builder.Shop shop = shop(p);
        final Builder.Fighter f = Builder.Fighter.load(Scanner.json(p, "fighter"), shop);
        if (f == null) { stepSaid = "Choose a player first."; page(); return; }
        own(p, f, shop);
        final Builder.Wish w = wish(p);
        steps = null; stepSaid = "Trying builds for each level…"; page();
        new Thread(new Runnable() { public void run() {
            final double[][] out = new double[9][];
            for (int i = 0; i < out.length; i++) { try { Thread.sleep(40); } catch (InterruptedException ignored) { } out[i] = Builder.at(f, shop, w, 10 + 5 * i); }
            runOnUiThread(new Runnable() { public void run() { if (isFinishing() || isDestroyed()) return; steps = out; stepSaid = ""; page(); } });
        } }).start();
    }
    private void findLand(final SharedPreferences p) {
        final Builder.Shop shop = shop(p);
        final Builder.Fighter f = Builder.Fighter.load(Scanner.json(p, "fighter"), shop);
        final Core.Player me = Scanner.player(p);
        if (f == null || me == null) { landSaid = "Choose a player first."; page(); return; }
        own(p, f, shop);
        final Builder.Wish w = wish(p);
        final Builder.Plan q = plan != null && planMan != null && planMan.id.equals(f.id) ? plan.copy() : Builder.now(f, w);
        q.rest = false;
        landSaid = "Reading countries and battles…"; page();
        new Thread(new Runnable() { public void run() {
            java.util.List<Builder.Land> got = null;
            try {
                Core core = new Core(Core.NET);
                long now = System.currentTimeMillis();
                got = Builder.lands(core.lands(), core.battles(Scanner.countries(MainActivity.this, core, now), now), me.country, Scanner.json(p, "unit"), Scanner.json(p, "places"), 20);
                Builder.judge(got, f, q, shop, w.fights);
            } catch (Exception ignored) { got = null; }
            final java.util.List<Builder.Land> found = got;
            runOnUiThread(new Runnable() { public void run() { if (isFinishing() || isDestroyed()) return; lands = found; landSaid = found == null ? "Could not reach the game. Check your connection and try again." : ""; page(); } });
        } }).start();
    }
    private void renderSwitch() {
        switched.removeAllViews();
        if (!stepSaid.isEmpty()) note(switched, stepSaid, GOLD);
        if (steps == null) { if (stepSaid.isEmpty()) note(switched, "Finds the best economy, mixed and war build for each level with today's prices, and where one overtakes the other.", DIM); return; }
        int mixed = 0, war = 0;
        for (int i = steps.length - 1; i >= 0 && steps[i][3] >= 0.15 * 4 * (10 + 5 * i); i--) mixed = 10 + 5 * i;
        for (int i = steps.length - 1; i >= 0 && steps[i][3] >= 0.5 * 4 * (10 + 5 * i); i--) war = 10 + 5 * i;
        int first = mixed == 0 ? war : mixed;
        if (first == 0) switched.addView(text("Stay with an economy build up to level 50.", 15, GREEN), below(8));
        else {
            if (first > 10) switched.addView(text("Economy build up to about level " + (first - 5) + ".", 15, GREEN), below(8));
            if (war != first) switched.addView(text("Mixed build from about level " + first + ".", 15, GOLD), below(4));
            if (war > 0) switched.addView(text("War build from about level " + war + ".", 15, RED), below(4));
        }
        four(switched, new String[]{"Level", "Economy", "Best mix", "War", "In war"}, DIM, -1);
        for (int i = 0; i < steps.length; i++) {
            double[] v = steps[i];
            int best = v[1] >= v[2] ? v[1] > v[0] * 1.001 ? 2 : 1 : 3;
            four(switched, new String[]{String.valueOf(10 + 5 * i), whole(v[0]), whole(v[1]), whole(v[2]), Math.round(v[3] / (4 * (10 + 5 * i)) * 100) + "%"}, TEXT, best);
        }
        note(switched, "Coins a day, factories included. Economy never fights, Best mix is the most profitable of all builds, and War puts every point into fighting but keeps the factories. In war is the share of points the best mix puts into fighting.", DIM);
        note(switched, "It uses your factories as they are today, and the battle bonus, fights a day and bounty set above. Past level 50 you get mastery points, which favour war.", DIM);
    }
    private void four(LinearLayout box, String[] names, int color, int best) {
        LinearLayout r = across();
        for (int i = 0; i < names.length; i++) { TextView t = color == DIM ? text(names[i], 12, DIM) : i == 0 ? text(names[i], 13, DIM) : number(names[i], 13, i == best ? GREEN : color); t.setGravity(i == 0 ? Gravity.START : Gravity.END); r.addView(t, share(1)); }
        box.addView(r, below(6));
    }
    private void renderLands() {
        landed.removeAllViews();
        if (!landSaid.isEmpty()) note(landed, landSaid, GOLD);
        if (lands == null) { if (landSaid.isEmpty()) note(landed, "Compares what this build would earn as a citizen of each country: the free skills of its alliance and the bonus in the five battles that suit it best now.", DIM); return; }
        Builder.Land mine = null;
        for (Builder.Land l : lands) if (l.ours) mine = l;
        if (mine == null) return;
        double gain = lands.get(0).day.left() - mine.day.left(), least = Math.max(15, 0.1 * Math.abs(mine.day.left()));
        landed.addView(text(gain < least ? "Stay in " + mine.name + ". No country earns much more." : lands.get(0).name + " would earn about " + Math.round(gain) + " a day more.", 15, gain < least ? GREEN : GOLD), below(8));
        int n = 0;
        for (Builder.Land l : lands) {
            n++;
            if (n > 6 && !l.ours) continue;
            line(landed, 3, 3);
            LinearLayout r = across(), c = column();
            r.setMinimumHeight(dp(44));
            c.addView(text(n + ". " + l.name, 14, l.ours ? GOLD : TEXT));
            c.addView(text("+" + Math.round(l.bonus) + "% in battle, " + l.citizens + " active" + (l.enemy ? ", at war with yours" : ""), 12, l.enemy ? RED : DIM));
            r.addView(c, share(1));
            two(r, whole(l.day.left()), l.ours ? "now" : whole(l.day.left() - mine.day.left()), 90, l.day.left() > mine.day.left() ? GREEN : TEXT);
            landed.addView(r);
        }
        note(landed, "Coins a day. A change locks you in for 30 days, and wars, alliances and bonuses change faster than that, so a small lead is not worth a move. Orders of a unit are not counted, and your unit may not take you along.", DIM);
    }
    /** Three columns: what it is, now, and the best. */
    private void versus(LinearLayout box, String name, String now, String best, int color, boolean bold) {
        LinearLayout r = across();
        r.addView(bold ? label(name, 12, DIM) : text(name, 13, DIM), share(1.25f));
        TextView a = bold ? label(now, 12, DIM) : text(now, 13, TEXT), b = bold ? label(best, 12, DIM) : text(best, 13, color);
        a.setGravity(Gravity.END); b.setGravity(Gravity.END);
        LinearLayout.LayoutParams apart = share(1); apart.leftMargin = dp(8);
        r.addView(a, share(1)); r.addView(b, apart);
        box.addView(r, below(4));
    }
    private static String piece(Builder.Piece q) {
        return q == null ? "None" : SHORT[q.rarity] + " " + q.a + (q.b > 0 ? "/" + q.b : "");
    }
    private static String whole(double v) { return Math.round(v) == 0 ? "0" : String.format(java.util.Locale.ENGLISH, "%+,d", Math.round(v)); }
    private void renderBuild(SharedPreferences p) {
        whoBox.removeAllViews();
        JSONObject who = Scanner.json(p, "fighter");
        if (who.optInt("v") == 2) {
            whoBox.addView(text(who.optString("n"), 16, TEXT));
            note(whoBox, "Level " + who.optInt("lv") + ", " + who.optInt("p") + " skill points.", DIM);
        } else note(whoBox, "Choose yourself or another player. The app reads their public skills and gear and looks for a better build.", DIM);
        renderSwitch(); renderLands();
        planned.removeAllViews();
        if (!planSaid.isEmpty()) note(planned, planSaid, GOLD);
        if (plan == null) { if (planSaid.isEmpty()) note(planned, "Pick what matters to you above and tap Find the best build.", DIM); return; }
        Builder.Day a = planNowDay, b = planDay;
        planned.addView(label(planFor, 14, TEXT), below(4));
        versus(planned, "Skills", "Now", "Best", DIM, true);
        for (int i = 0; i < Builder.SKILLS; i++) {
            int x = planNow.skill[i], y = plan.skill[i], m = planNow.mastery[i], n = plan.mastery[i];
            if (x + y + m + n == 0) continue;
            versus(planned, Builder.NAMES[i], x + (m > 0 ? " +" + m : ""), y + (n > 0 ? " +" + n : ""), y + n > x + m ? GREEN : y + n < x + m ? RED : TEXT, false);
        }
        int owns = planMan == null ? 0 : planMan.sites.length, more = 2 + plan.skill[Builder.COMPANIES] - owns;
        if (more > 0) note(planned, "Needs " + more + " more " + (more == 1 ? "factory" : "factories") + ". The next one costs about " + Math.round(planMan.build * (owns + 1) + planMan.fit) + " coins with engine level 3 and room for three.", GOLD);
        if (!plan.rest) { line(planned, 8, 4);
        versus(planned, "Gear", "Now", "Best", DIM, true);
        for (int i = 0; i < 6; i++) versus(planned, Builder.SLOTS[i], i == 0 && planNow.gear[0] != null ? Core.goodName(Core.itemName(planNow.gear[0].code)) + " " + planNow.gear[0].a + "/" + planNow.gear[0].b : piece(planNow.gear[i]),
                i == 0 && plan.gear[0] != null ? Core.goodName(Core.itemName(plan.gear[0].code)) + " " + plan.gear[0].a + "/" + plan.gear[0].b : piece(plan.gear[i]), plan.gear[i] == null ? DIM : RARITY_COLOR[plan.gear[i].rarity], false);
        versus(planned, "Ammo", planNow.ammo == 0 ? "None" : Core.goodName(Builder.AMMO[planNow.ammo]), plan.ammo == 0 ? "None" : Core.goodName(Builder.AMMO[plan.ammo]), TEXT, false);
        versus(planned, "Food", Core.goodName(Builder.FOOD[planNow.food]), Core.goodName(Builder.FOOD[plan.food]), TEXT, false);
        versus(planned, "Pill", planNow.pill ? "Yes" : "No", plan.pill ? "Yes" : "No", TEXT, false); }
        line(planned, 8, 4);
        versus(planned, "A day", "Now", "Best", DIM, true);
        versus(planned, "Damage", Core.brief(Math.round(a.damage)), Core.brief(Math.round(b.damage)), b.damage > a.damage ? GREEN : RED, false);
        versus(planned, "Hits", String.valueOf(Math.round(a.hits)), String.valueOf(Math.round(b.hits)), TEXT, false);
        versus(planned, "Cases", String.valueOf(Math.round(a.cases)), String.valueOf(Math.round(b.cases)), TEXT, false);
        versus(planned, "Own work", whole(a.work), whole(b.work), TEXT, false);
        versus(planned, "Factories", whole(a.factories), whole(b.factories), TEXT, false);
        versus(planned, "From cases", whole(a.caseCoins), whole(b.caseCoins), TEXT, false);
        versus(planned, "Gear prizes", whole(a.prizes), whole(b.prizes), TEXT, false);
        versus(planned, "Bounties", whole(a.bounty), whole(b.bounty), TEXT, false);
        versus(planned, "Gear wear", whole(-a.gear), whole(-b.gear), TEXT, false);
        versus(planned, "Ammo, food, pill", whole(-a.ammo - a.food - a.pill), whole(-b.ammo - b.food - b.pill), TEXT, false);
        versus(planned, "Result", whole(a.left()), whole(b.left()), b.left() >= 0 ? GREEN : RED, false);
        if (!plan.rest) {
            versus(planned, "Of that, fighting", whole(a.war()), whole(b.war()), b.war() >= 0 ? GREEN : RED, false);
            versus(planned, "Pays from a bounty of", a.even() <= 0 ? "Any" : String.format(java.util.Locale.ENGLISH, "%.3f", a.even()), b.even() <= 0 ? "Any" : String.format(java.util.Locale.ENGLISH, "%.3f", b.even()), TEXT, false);
            note(planned, "The bounty is per 1K damage: from that price on the fighting costs nothing.", DIM);
        }
        note(planned, "Gear wear is counted at market price, also for pieces they won or crafted.", DIM);
        note(planned, planMan != null && planMan.guessed ? "Factories count with three ordinary employees each, because the staff is not known." : "Factories count with your saved employees as they are now.", DIM);
        note(planned, "Prizes and bounties are averages of about 170 finished fights, so a single day can be very different. Small fights are the least certain.", DIM);
        if (planTypical) note(planned, "Some gear prices are typical ones from January 2027. With an API key in Settings the app uses today's sales.", GOLD);
    }

    private void renderFactories(SharedPreferences p) {
        factories.removeAllViews();
        LinearLayout box = panel(factories, "My factories", GOLD);
        if (!p.getString("badFactories", "").isEmpty()) note(box, p.getString("badFactories", ""), RED);
        java.util.List<Core.Good> all = allGoods(p);
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : all) by.put(g.code, g);
        double total = 0;
        try {
            double concrete = new JSONObject(p.getString("goods", "{}")).optDouble("concrete", 0);
            JSONArray a = new JSONArray(p.getString("factories", "[]"));
            if (a.length() == 0 || all.isEmpty()) { note(box, "Your factories appear here once they are loaded.", DIM); return; }
            long now = System.currentTimeMillis();
            Core.Good best = all.get(0);
            for (int i = 0; i < a.length(); i++) {
                Core.Factory f = Core.Factory.parse(a.getJSONObject(i), now);
                Core.Good g = by.get(f.item);
                double day = f.perDay(g), gain = f.perDay(best) - day;
                total += day;
                if (i > 0) line(box, 6, 6);
                LinearLayout r = across();
                r.addView(label(f.name, 14, TEXT), share(1));
                r.addView(number(g == null ? "?" : String.format(java.util.Locale.ENGLISH, "%.1f", day) + " a day", 14, GREEN));
                box.addView(r);
                long full = f.fullAt();
                LinearLayout store = across();
                double part = f.storedAt(now) / f.most();
                View used = new View(this), free = new View(this);
                used.setBackgroundColor(part >= 0.9 ? RED : GOLD); free.setBackgroundColor(LINE);
                store.addView(used, new LinearLayout.LayoutParams(0, dp(5), (float) Math.max(0.01, part)));
                store.addView(free, new LinearLayout.LayoutParams(0, dp(5), (float) Math.max(0.01, 1 - part)));
                box.addView(store, below(6));
                box.addView(text(Core.goodName(f.item) + ", engine " + f.engine + ". Storage " + Math.round(f.storedAt(now)) + " of " + Math.round(f.most())
                        + (full <= now ? ", full: the engine has stopped" : ", full " + when(full, now) + " or sooner"), 12, full <= now ? RED : DIM), below(4));
                double cost = Core.CHANGE_CONCRETE * concrete, days = gain > 0 ? cost / gain : Double.MAX_VALUE;
                if (g != null && g != best) box.addView(text(days <= 14 ? Core.goodName(best.code) + " earns " + String.format(java.util.Locale.ENGLISH, "%.1f", gain) + " more a day. Changing costs about " + String.format(java.util.Locale.ENGLISH, "%.0f", cost)
                        + " coins and pays back in " + (int) Math.ceil(days) + (days <= 1 ? " day" : " days") : "Keep it. " + Core.goodName(best.code) + " earns only " + String.format(java.util.Locale.ENGLISH, "%.2f", gain) + " more a day", 12, days <= 14 ? GOLD : DIM));
            }
        } catch (org.json.JSONException e) { return; }
        line(box, 6, 4);
        note(box, "All engines: about " + String.format(java.util.Locale.ENGLISH, "%.1f", total) + " coins a day. Your own work and your employees add to this. Wages, tax and employee bonuses are not counted, and changing a good may reset those bonuses.", DIM);
    }

    /** What a random craft costs and is worth, by rarity, with real sales if there is an API key. */
    private void renderCrafting(final SharedPreferences p) {
        crafting.removeAllViews();
        LinearLayout box = panel(crafting, "Crafting", PURPLE);
        double scrap, steel;
        try { JSONObject g = new JSONObject(p.getString("goods", "{}")); scrap = g.optDouble("scraps", 0); steel = g.optDouble("steel", 0); }
        catch (org.json.JSONException e) { return; }
        if (!(scrap > 0) || !(steel > 0)) { note(box, "Crafting costs appear here once they are loaded.", DIM); return; }
        boolean key = p.contains("apiKey") && !Core.keyRefused;
        LinearLayout h = across();
        h.addView(label("Random craft", 12, DIM), share(1));
        cell(label("Cost", 12, DIM), h, 64); cell(label("Sells", 12, DIM), h, 64); cell(label("Gain", 12, DIM), h, 68);
        box.addView(h);
        for (int r = 6; r >= 2; r--) {
            final String[] codes = Core.pieces(r);
            double[] worth = new double[6];
            int real = 0;
            for (int i = 0; i < 6; i++) { worth[i] = Scanner.worth(p, codes[i]); if (Scanner.salePrice(p, codes[i]) > 0) real++; }
            double cost = Core.craftCost(r, scrap, steel, false), value = Core.craftWorth(worth), gain = value - cost;
            line(box, 3, 3);
            LinearLayout row = across();
            row.setMinimumHeight(dp(36));
            row.addView(label(Core.RARITY[r], 14, RARITY_COLOR[r]), share(1));
            cell(number(String.format(java.util.Locale.ENGLISH, "%.1f", cost), 13, TEXT), row, 64);
            cell(number((real == 6 ? "" : "~") + String.format(java.util.Locale.ENGLISH, "%.1f", value), 13, TEXT), row, 64);
            cell(number(String.format(java.util.Locale.ENGLISH, "%+.1f", gain), 13, Math.abs(gain) < 0.02 * cost ? GOLD : gain > 0 ? GREEN : RED), row, 68);
            box.addView(row);
            if (real == 6) {
                int top = 0;
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < 6; i++) {
                    if (worth[i] > worth[top]) top = i;
                    double d = Scanner.salesPerDay(p, codes[i]);
                    s.append('\n').append(cap(Core.itemName(codes[i]))).append(": ").append(String.format(java.util.Locale.ENGLISH, worth[i] < 100 ? "%.1f" : "%.0f", worth[i])).append(" coins")
                            .append(d < 0 ? "" : ", " + (d >= 10 ? Math.round(d) + "" : String.format(java.util.Locale.ENGLISH, "%.1f", d)) + " sold a day");
                }
                double chosen = worth[top] - Core.craftCost(r, scrap, steel, true);
                box.addView(text("Choosing the " + Core.itemName(codes[top]) + ": " + (chosen >= 0 ? "gains " : "loses ") + String.format(java.util.Locale.ENGLISH, "%.1f", Math.abs(chosen)) + s, 12, DIM));
            }
        }
        note(box, "A random craft gives the weapon 30% of the time and each other piece 14%. " + (key ? "" : "Add an API key in Settings to see real prices and sales a day. ")
                + "Prices with ~ come from Settings. Market tax is not counted.", DIM);
    }

    private static String when(long t, long now) {
        if (t == Long.MAX_VALUE) return "never";
        return (t - now < 20 * Core.HOUR ? "at " : new java.text.SimpleDateFormat("EEEE", Lang.locale()).format(new java.util.Date(t)) + " at ") + Scanner.time(t);
    }

    /** Every good, best first: what a point of work earns, its price, and how finished goods compare with their raw material. */
    private void renderGoods(SharedPreferences p) {
        goods.removeAllViews();
        LinearLayout box = panel(goods, "What to make", GREEN);
        java.util.List<Core.Good> all = allGoods(p);
        String goodsProblem = p.getString("badGoods", "");
        if (!goodsProblem.isEmpty()) note(box, goodsProblem, RED);
        if (all.isEmpty()) { if (goodsProblem.isEmpty()) note(box, "Prices appear here once they are loaded.", DIM); return; }
        double best = all.get(0).perWork();
        LinearLayout h = across();
        h.addView(label("Good", 12, DIM), share(1));
        cell(label("A point", 12, DIM), h, 58); cell(label("Price", 12, DIM), h, 52); cell(label("24h", 12, DIM), h, 50); cell(label("A day", 12, DIM), h, 52);
        final JSONObject trend = Scanner.json(p, "trend"), volume = Scanner.json(p, "volumes");
        box.addView(h);
        for (final Core.Good g : all) {
            line(box, 2, 2);
            LinearLayout r = across();
            r.setMinimumHeight(dp(44));
            r.addView(label(Core.goodName(g.code), 14, TEXT), share(1));
            double k = g.perWork() / best;
            int color = k >= 0.95 ? GREEN : k >= 0.75 ? 0xFF2FA574 : GOLD;
            TextView e = cell(number(String.format(java.util.Locale.ENGLISH, "%.4f", g.perWork()), 13, color), r, 58);
            e.setBackgroundColor((color & 0xFFFFFF) | (k >= 0.95 ? 0x33000000 : 0x14000000));
            e.setPadding(0, dp(3), dp(4), dp(3));
            cell(number(coins(g.price), 13, TEXT), r, 52);
            double move = Core.move(trend.optJSONArray(g.code), 24), sold = volume.optDouble(g.code, 0);
            cell(number(Double.isNaN(move) ? "-" : String.format(java.util.Locale.ENGLISH, "%+.1f%%", move), 12, Double.isNaN(move) ? DIM : move > 0.05 ? GREEN : move < -0.05 ? RED : DIM), r, 50);
            cell(number(sold <= 0 ? "-" : Chart.number(sold), 12, DIM), r, 52);
            box.addView(r);
            final LinearLayout more = column();
            more.setVisibility(opened.contains(g.code) ? View.VISIBLE : View.GONE);
            if (opened.contains(g.code)) more(more, g, trend.optJSONArray(g.code));
            box.addView(more);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                boolean show = opened.add(g.code);
                if (!show) opened.remove(g.code);
                more.removeAllViews();
                if (show) more(more, g, trend.optJSONArray(g.code));
                more.setVisibility(show ? View.VISIBLE : View.GONE);
            } });
        }
        if (p.contains("apiKey")) box.addView(button(volumesSaid.isEmpty() ? "Load how much is traded" : volumesSaid, new View.OnClickListener() { public void onClick(View v) { readVolumes(p); } }), below(8));
        else note(box, "With an API key in Settings the app can also show how much of each good is traded a day.", DIM);
        note(box, "A point is what one point of work earns after buying the ingredients. 24h is how the price moved since yesterday, and A day is how many are traded. Tap a good for its recipe and its price over time. Wages and tax are not counted. Prices read at "
                + Scanner.time(p.getLong("goodsAt", 0)) + ".", DIM);
        note(box, "The app collects the price history itself, so the move appears after one day, and the graph grows up to 30 days.", DIM);
    }
    private String volumesSaid = "";
    /** Recipe, comparison with the raw good, and the price over time. */
    private void more(LinearLayout box, Core.Good g, JSONArray h) {
        if (!g.raw) {
            String raw = g.recipe.substring(g.recipe.indexOf(' ') + 1);
            box.addView(text(g.recipe + " + " + (long) g.work + " work. Sells for " + coins(g.price) + ", costs " + coins(g.breakEven()) + ". " + cap(raw) + " earns " + coins(g.rawRate) + " per work.", 12, DIM));
            box.addView(text(Lang.tr("Against its raw good:") + " " + String.format(java.util.Locale.ENGLISH, "%.3f", g.ratio()), 12, Math.abs(g.ratio() - 1) < 0.01 ? GOLD : g.ratio() > 1 ? GREEN : RED));
        }
        if (h == null || h.length() < 3) { note(box, "The graph appears once the app has read a few prices.", DIM); return; }
        double week = Core.move(h, 168);
        if (!Double.isNaN(week)) box.addView(text(String.format(java.util.Locale.ENGLISH, "%+.1f%% in 7 days", week), 12, week >= 0 ? GREEN : RED));
        double[] v = new double[h.length()]; String[] at = new String[v.length];
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.ENGLISH);
        for (int i = 0; i < v.length; i++) { v[i] = h.optJSONArray(i).optDouble(1) / 1e5; at[i] = f.format(new java.util.Date(h.optJSONArray(i).optLong(0) * Core.HOUR)); }
        Chart c = new Chart(this);
        box.addView(c, new LinearLayout.LayoutParams(-1, dp(120)));
        c.show(v, at, false, GREEN);
    }
    /** Reads the latest trades of each good, one request for each. */
    private void readVolumes(final SharedPreferences p) {
        if (volumesSaid.startsWith("Reading")) return;
        volumesSaid = "Reading trades…"; page();
        final java.util.List<Core.Good> all = allGoods(p);
        new Thread(new Runnable() { public void run() {
            JSONObject out = Scanner.json(p, "volumes");
            String said = "";
            try {
                Scanner.useKey(p);
                Core core = new Core(Core.patient(Core.NET, null));
                for (Core.Good g : all) {
                    Core.Book b = new Core.Book();
                    b.code = g.code;
                    core.pace(b, System.currentTimeMillis());
                    if (b.perDay > 0) out.put(g.code, Math.round(b.perDay));
                }
            } catch (Exception e) { said = "Could not read the trades. Tap to try again"; }
            p.edit().putString("volumes", out.toString()).apply();
            final String done = said;
            runOnUiThread(new Runnable() { public void run() { volumesSaid = done; if (!isFinishing() && !isDestroyed()) page(); } });
        } }).start();
    }

    // ---- Settings ----
    private void renderSettings(SharedPreferences p) {
        for (int k = 2; k <= 6; k++) gearPrices[k].setHint(close(Scanner.marketPrice(p, k)));
        playerName.setText(p.getString("name", "Not chosen yet"));
        keyState.setText(!p.contains("apiKey") ? "No key saved. The app works without one."
                : Core.keyRefused ? "The game refused your saved key. The app is working without it. Paste a new one or remove it." : "Key saved.");
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(new java.util.Date());
        long used = today.equals(p.getString("usedDay", "")) ? p.getLong("used", 0) : 0;
        loadState.setText(Scanner.loading(p) == Scanner.LOAD_OFF ? "Off. Prizes and figures are read only while the app is open."
                : p.getString("loadSaid", "Not loaded yet") + ". Data used in the background today: " + String.format(java.util.Locale.ENGLISH, "%.1f", used / 1048576.0) + " MB.");
    }
}
