package com.rog.lootalerts;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static final int TEXT = 0xFFECEFF4, DIM = 0xFFA3ACBA, GOLD = 0xFFF0B64B, CARD = 0xFF1A1F28;
    static final int[] LEADS = {10, 15, 20, 30, 45, 60};
    static final int[] RARITY_COLOR = {0, 0, 0xFF4CC38A, 0xFF5AA5F5, 0xFFC084FC, 0xFFF0B64B, 0xFFF2766B};
    static final int[] CLOSES = {0, 5, 15, 30, 60};
    private Button[] timers = new Button[CLOSES.length];
    private final android.os.Handler clock = new android.os.Handler();
    private final Runnable minute = new Runnable() { public void run() { if (!busy) render(); clock.postDelayed(this, 30000); } };
    private LinearLayout list, battery, snipes, goods, planBox, factories, crafting;
    private int current;
    private LinearLayout[] pages = new LinearLayout[4];
    private Button[] tabs = new Button[4];
    private String problem = "", goodsProblem = "", factoryProblem = "", craftNote = "";
    private TextView status, who, stats, keyState;
    private EditText max;
    private Button check;
    private boolean busy;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        return t;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD); g.setCornerRadius(dp(12));
        l.setBackground(g);
        l.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(12);
        parent.addView(l, lp);
        return l;
    }

    private void row(LinearLayout parent, String label, View field) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(52));
        r.addView(text(label, 16, TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(field, new LinearLayout.LayoutParams(dp(150), -2));
        parent.addView(r);
    }

    private Spinner spinner(String[] items, int selected, final String key, final int[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> a = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items);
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
                if (key.startsWith("filter")) render(); else if (!first) settingsChanged();
            }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        return s;
    }

    /** New limits apply to rounds that were already judged under the old ones. */
    private void settingsChanged() {
        Scanner.prefs(this).edit().remove("alerted").apply();
        if (Scanner.on(this)) Scanner.schedule(this, System.currentTimeMillis() + 5000);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final SharedPreferences p = Scanner.prefs(this);
        Scanner.channel(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(32));
        root.setFocusableInTouchMode(true);
        scroll.addView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("Loot Alerts", 26, TEXT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setContentDescription("Alerts on or off");
        sw.setMinHeight(dp(48));
        sw.setChecked(Scanner.on(this));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton v, boolean on) {
                p.edit().putBoolean("on", on).apply();
                if (on) Scanner.start(MainActivity.this); else Scanner.stop(MainActivity.this);
                render();
            }
        });
        head.addView(sw);
        root.addView(head);
        status = text("", 14, DIM);
        root.addView(status);

        battery = card(root);
        battery.addView(text("Your phone may delay alerts to save battery. Set this app to Unrestricted so they arrive on time.", 14, TEXT));
        Button bb = new Button(this);
        bb.setText("Open battery settings"); bb.setAllCaps(false);
        bb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } });
        battery.addView(bb);

        LinearLayout me = card(root);
        who = text("", 18, TEXT);
        who.setTypeface(Typeface.DEFAULT_BOLD);
        me.addView(who);
        stats = text("", 14, DIM);
        me.addView(stats);
        String[] tabNames = {"Snipes", "Battles", "Economy", "Settings"};
        LinearLayout bar = new LinearLayout(this);
        for (int i = 0; i < 4; i++) {
            final int n = i;
            tabs[i] = new Button(this);
            tabs[i].setText(tabNames[i]); tabs[i].setAllCaps(false);
            tabs[i].setTextSize(13); tabs[i].setSingleLine(); tabs[i].setMinWidth(0); tabs[i].setMinimumWidth(0); tabs[i].setPadding(0, 0, 0, 0);
            tabs[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tab(n); } });
            bar.addView(tabs[i], new LinearLayout.LayoutParams(0, -2, 1));
            pages[i] = new LinearLayout(this);
            pages[i].setOrientation(LinearLayout.VERTICAL);
        }
        LinearLayout.LayoutParams barp = new LinearLayout.LayoutParams(-1, -2);
        barp.topMargin = dp(12);
        root.addView(bar, barp);
        check = new Button(this);
        check.setText("Refresh"); check.setAllCaps(false);
        check.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { save(); checkNow(); } });
        root.addView(check, new LinearLayout.LayoutParams(-1, -2));
        for (LinearLayout page : pages) root.addView(page);

        LinearLayout filter = card(pages[0]);
        row(filter, "Prizes", spinner(new String[]{"Any", "Rare or better", "Epic or better", "Legendary or better", "Mythic only"},
                Math.max(0, p.getInt("filterRarity", 2) - 2), "filterRarity", new int[]{2, 3, 4, 5, 6}));
        row(filter, "Sort by", spinner(new String[]{"Best value", "Fewest hits", "Closing first"}, p.getInt("filterSort", 0), "filterSort", null));
        final EditText damage = new EditText(this);
        damage.setInputType(InputType.TYPE_CLASS_NUMBER);
        damage.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(9)});
        damage.setHint("No limit");
        damage.setHintTextColor(DIM);
        damage.setImeOptions(EditorInfo.IME_ACTION_DONE);
        damage.setContentDescription("Most damage needed");
        if (p.getInt("filterDamage", 0) > 0) damage.setText(String.valueOf(p.getInt("filterDamage", 0)));
        damage.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) {
                int v = 0; // empty or 0 means no limit
                try { v = Integer.parseInt(s.toString().trim()); } catch (NumberFormatException ignored) { }
                p.edit().putInt("filterDamage", v).apply();
                renderSnipes(p, Scanner.player(p));
            }
        });
        row(filter, "Most damage needed", damage);
        if (!p.contains("lighter")) p.edit().putBoolean("lighter", true).putInt("filterCloses", 60).apply(); // fewer requests by default
        filter.addView(text("Closing within", 16, TEXT));
        LinearLayout timerRow = new LinearLayout(this);
        String[] timerNames = {"Any", "5 min", "15 min", "30 min", "1 hour"};
        boolean known = false;
        for (int v : CLOSES) known |= v == p.getInt("filterCloses", 60);
        if (!known) p.edit().putInt("filterCloses", 60).apply(); // a choice an older version offered
        for (int i = 0; i < CLOSES.length; i++) {
            final int minutes = CLOSES[i];
            timers[i] = new Button(this);
            timers[i].setText(timerNames[i]); timers[i].setAllCaps(false);
            timers[i].setTextSize(13); timers[i].setSingleLine();
            timers[i].setMinWidth(0); timers[i].setMinimumWidth(0);
            timers[i].setPadding(0, 0, 0, 0);
            timers[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                p.edit().putInt("filterCloses", minutes).apply();
                render();
            } });
            timerRow.addView(timers[i], new LinearLayout.LayoutParams(0, -2, 1));
        }
        filter.addView(timerRow);
        LinearLayout planCard = card(pages[0]);
        TextView planTitle = text("Best plan for your health", 18, GOLD);
        planTitle.setTypeface(Typeface.DEFAULT_BOLD);
        planCard.addView(planTitle);
        final EditText spend = new EditText(this);
        spend.setInputType(InputType.TYPE_CLASS_NUMBER);
        spend.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4)});
        spend.setHint("What I have"); spend.setHintTextColor(DIM);
        spend.setImeOptions(EditorInfo.IME_ACTION_DONE);
        spend.setContentDescription("Health to spend");
        if (p.getInt("planHealth", 0) > 0) spend.setText(String.valueOf(p.getInt("planHealth", 0)));
        spend.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) {
                int v = 0; // empty or 0 means the health the player will have by then
                try { v = Integer.parseInt(s.toString().trim()); } catch (NumberFormatException ignored) { }
                p.edit().putInt("planHealth", v).apply();
                renderSnipes(p, Scanner.player(p));
            }
        });
        row(planCard, "Health to spend", spend);
        planBox = new LinearLayout(this);
        planBox.setOrientation(LinearLayout.VERTICAL);
        planCard.addView(planBox);
        snipes = new LinearLayout(this);
        snipes.setOrientation(LinearLayout.VERTICAL);
        pages[0].addView(snipes);

        factories = new LinearLayout(this);
        factories.setOrientation(LinearLayout.VERTICAL);
        pages[2].addView(factories);
        crafting = new LinearLayout(this);
        crafting.setOrientation(LinearLayout.VERTICAL);
        pages[2].addView(crafting);
        goods = new LinearLayout(this);
        goods.setOrientation(LinearLayout.VERTICAL);
        pages[2].addView(goods);

        Button change = new Button(this);
        change.setText("Change player"); change.setAllCaps(false);
        change.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { askName(null); } });
        pages[3].addView(change);

        LinearLayout set = card(pages[3]);
        String[] leadNames = new String[LEADS.length];
        int li = 2;
        for (int i = 0; i < LEADS.length; i++) { leadNames[i] = LEADS[i] + " min"; if (LEADS[i] == p.getInt("lead", 20)) li = i; }
        row(set, "Alert me before it closes", spinner(leadNames, li, "lead", LEADS));
        max = new EditText(this);
        max.setInputType(InputType.TYPE_CLASS_NUMBER);
        max.setText(String.valueOf(p.getInt("hits", 5)));
        max.setImeOptions(EditorInfo.IME_ACTION_DONE);
        max.setContentDescription("Most hits I will spend");
        row(set, "Most hits I will spend", max);
        row(set, "Lowest prize", spinner(new String[]{"Uncommon", "Rare", "Epic", "Legendary", "Mythic"},
                p.getInt("rarity", 2) - 2, "rarity", new int[]{2, 3, 4, 5, 6}));
        row(set, "Quiet hours", spinner(new String[]{"Off", "23:00 to 07:00", "00:00 to 08:00", "01:00 to 09:00"}, p.getInt("quiet", 0), "quiet", null));
        Button test = new Button(this);
        test.setText("Send a test alert"); test.setAllCaps(false);
        test.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Context c = MainActivity.this;
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(c, "Notifications are blocked. Allow them for Loot Alerts in the app settings.", Toast.LENGTH_LONG).show();
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
                return;
            }
            String link = "https://app.warera.io";
            try { link = new JSONArray(p.getString("list", "[]")).getJSONObject(0).getString("l"); } catch (org.json.JSONException ignored) { }
            Scanner.show(c, 7, "Test alert", "Tap to open the battle that closes next", "Real alerts name the prize and the damage needed.", link, 10 * Scanner.MIN);
        } });
        pages[3].addView(test);

        LinearLayout keys = card(pages[3]);
        keys.addView(text("API key (optional)", 16, TEXT));
        keys.addView(text("Raises the request limit, if the game grants your key a higher one, and reads real gear sale prices. It stays on this phone and is sent only to War Era.", 14, DIM));
        final EditText key = new EditText(this);
        key.setSingleLine();
        key.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        key.setHint("Paste your key"); key.setHintTextColor(DIM);
        key.setSaveEnabled(false);
        key.setContentDescription("API key");
        keys.addView(key);
        LinearLayout keyRow = new LinearLayout(this);
        final Button saveKey = new Button(this), dropKey = new Button(this);
        saveKey.setText("Test and save"); saveKey.setAllCaps(false);
        dropKey.setText("Remove key"); dropKey.setAllCaps(false);
        keyRow.addView(saveKey, new LinearLayout.LayoutParams(0, -2, 1));
        keyRow.addView(dropKey, new LinearLayout.LayoutParams(0, -2, 1));
        keys.addView(keyRow);
        keyState = text("", 14, TEXT);
        keys.addView(keyState);
        dropKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            p.edit().remove("apiKey").remove("sales").apply();
            Scanner.useKey(p);
            key.setText("");
            render();
        } });
        saveKey.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String k = key.getText().toString().trim();
            if (!Core.validKey(k)) { keyState.setText("That does not look like a key. Copy it again from the game."); return; }
            if (busy) { keyState.setText("Wait until the current refresh finishes, then try again."); return; }
            busy = true;
            saveKey.setEnabled(false); check.setEnabled(false);
            keyState.setText("Testing the key…");
            new Thread(new Runnable() { public void run() {
                String said;
                Core.apiKey = k; Core.keyRefused = false;
                try {
                    new Core(Core.NET).sales("gun", System.currentTimeMillis());
                    p.edit().putString("apiKey", k).apply();
                    said = null;
                } catch (Core.KeyNeeded e) { said = "The game refused this key, so it was not saved."; }
                catch (Exception e) { said = "Could not test the key, so it was not saved. Check your connection and try again."; }
                Scanner.useKey(p);
                final String message = said;
                runOnUiThread(new Runnable() { public void run() {
                    busy = false;
                    saveKey.setEnabled(true); check.setEnabled(true);
                    if (message == null) { key.setText(""); render(); } else keyState.setText(message);
                } });
            } }).start();
        } });

        LinearLayout gear = card(pages[3]);
        gear.addView(text("Gear prices, in coins", 16, TEXT));
        gear.addView(text("Used to sort snipes by value when there is no real sale price. The simulator shows current prices in Battle, Chase.", 14, DIM));
        for (int k = 2; k <= 6; k++) {
            final int rarity = k;
            final EditText e = new EditText(this);
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(6)});
            e.setHint("Unknown"); e.setHintTextColor(DIM);
            e.setContentDescription(Core.RARITY[k] + " price");
            if (Scanner.gearPrice(p, k) > 0) e.setText(String.valueOf(Scanner.gearPrice(p, k)));
            e.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                public void onTextChanged(CharSequence s, int a, int b, int c) { }
                public void afterTextChanged(android.text.Editable s) {
                    int v = 0;
                    try { v = Integer.parseInt(s.toString().trim()); } catch (NumberFormatException ignored) { }
                    p.edit().putInt("gear" + rarity, v).apply();
                    renderSnipes(p, Scanner.player(p));
                }
            });
            row(gear, Core.RARITY[k], e);
        }
        Button sim = new Button(this);
        sim.setText("Open the simulator"); sim.setAllCaps(false);
        sim.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://sim.warera.app/battleintel")));
        } });
        gear.addView(sim);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        pages[1].addView(list);
        TextView foot = text("Hits are an average of your attack, precision and crits, with no battle bonus counted, so you may need fewer. Closing times are the earliest possible: a round runs longer if the losing side scores. Unofficial app, uses the game's public data and never signs in.", 13, DIM);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = dp(16);
        root.addView(foot, flp);
        setContentView(scroll);
        tab(0);

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        if (Scanner.on(this)) Scanner.backup(this);
        if (p.getString("userId", null) == null) { render(); askName(null); } else checkNow();
    }

    private void open(Intent i) {
        try { startActivity(i); } catch (ActivityNotFoundException e) { Toast.makeText(this, "No app can open this", Toast.LENGTH_LONG).show(); }
    }

    private void save() {
        SharedPreferences p = Scanner.prefs(this);
        int m;
        try { m = Math.max(1, Math.min(999, Integer.parseInt(max.getText().toString().trim()))); } catch (NumberFormatException e) { m = 5; }
        if (m != p.getInt("hits", 5)) { p.edit().putInt("hits", m).apply(); settingsChanged(); }
        max.setText(String.valueOf(m));
    }

    /** Asks for the in-game name, then looks it up. */
    private void askName(String problem) {
        final EditText in = new EditText(this);
        in.setSingleLine();
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        in.setText(Scanner.prefs(this).getString("name", ""));
        in.setHint("Exactly as in the game");
        in.setSelection(in.length());
        in.setContentDescription("Your name in the game");
        FrameLayout box = new FrameLayout(this);
        box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(in);
        new android.app.AlertDialog.Builder(this).setTitle("Your name in the game")
                .setMessage(problem == null ? "The app reads your public stats to work out how many hits each prize needs." : problem)
                .setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Find me", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                    String name = in.getText().toString().trim();
                    if (name.length() < 3) askName("Type at least 3 letters."); else find(name);
                } }).show();
    }

    private void find(final String name) {
        status.setText("Looking for " + name + "…");
        new Thread(new Runnable() { public void run() {
            java.util.List<String[]> got = null;
            try { got = new Core(Core.NET).findPlayers(name); } catch (Exception ignored) { }
            final java.util.List<String[]> found = got;
            runOnUiThread(new Runnable() { public void run() {
                if (isFinishing() || isDestroyed()) return;
                render();
                if (found == null) askName("Could not reach the game. Check your connection and try again.");
                else if (found.isEmpty()) askName("No player found called " + name + ".");
                else if (found.size() == 1 && found.get(0)[1].equalsIgnoreCase(name)) use(found.get(0));
                else choose(found);
            } });
        } }).start();
    }

    private void choose(final java.util.List<String[]> found) {
        String[] names = new String[found.size()];
        for (int i = 0; i < names.length; i++) names[i] = found.get(i)[1];
        new android.app.AlertDialog.Builder(this).setTitle("Which one is you?")
                .setItems(names, new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int i) { use(found.get(i)); } })
                .setNegativeButton("Try another name", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { askName(null); } })
                .show();
    }

    private void use(String[] player) {
        Scanner.prefs(this).edit().putString("userId", player[0]).putString("name", player[1])
                .remove("player").remove("alerted").remove("list").remove("snipes").remove("snipesAt").apply();
        render();
        checkNow();
    }

    private void checkNow() {
        if (Scanner.prefs(this).getString("userId", null) == null) { askName(null); return; }
        if (busy) return;
        busy = true;
        problem = "";
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // a dark screen stops the reading
        check.setEnabled(false);
        status.setText("Checking battles…");
        final Context app = getApplicationContext();
        new Thread(new Runnable() { public void run() {
            final String[] bad = Scanner.refresh(app, new Core.Progress() {
                private int done, total; private long drawn;
                public void at(int d, int t, Core.Pool read) {
                    done = d; total = t;
                    show("Reading prizes: " + d + " of " + t + " lists. Prizes appear as they are read.", draw());
                }
                public void waiting(int seconds) {
                    show("Reading prizes: " + done + " of " + total + " lists. Pausing " + seconds + " seconds for the game's request limit, then carrying on.", false);
                }
                private boolean draw() {
                    long t = System.currentTimeMillis();
                    if (t - drawn < 1500) return false;
                    drawn = t;
                    return true;
                }
                private void show(final String s, final boolean draw) {
                    runOnUiThread(new Runnable() { public void run() {
                        if (draw) renderSnipes(Scanner.prefs(MainActivity.this), Scanner.player(Scanner.prefs(MainActivity.this)));
                        status.setText(s);
                    } });
                }
            }, new Scanner.Ready() { public void ready() {
                runOnUiThread(new Runnable() { public void run() { CharSequence s = status.getText(); render(); status.setText(s); } });
            } });
            runOnUiThread(new Runnable() { public void run() { problem = bad[0]; goodsProblem = bad[1]; factoryProblem = bad[2]; busy = false; getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); check.setEnabled(true); render(); } });
        } }).start();
    }

    @Override protected void onPause() { super.onPause(); clock.removeCallbacks(minute); save(); }
    @Override protected void onResume() { super.onResume();
        clock.postDelayed(minute, 30000);
        if (busy) return;
        SharedPreferences p = Scanner.prefs(this);
        if (p.getString("userId", null) != null && System.currentTimeMillis() - p.getLong("snipesAt", 0) > 5 * Scanner.MIN) checkNow(); else render();
    }

    private void tab(int n) {
        current = n;
        for (int i = 0; i < 4; i++) {
            pages[i].setVisibility(i == n ? View.VISIBLE : View.GONE);
            tabs[i].setTextColor(i == n ? GOLD : DIM);
            tabs[i].setSelected(i == n);
        }
        page();
    }

    /** Draws only the tab on screen. */
    private void page() {
        SharedPreferences p = Scanner.prefs(this);
        if (current == 0) renderSnipes(p, Scanner.player(p));
        else if (current == 1) renderBattles(p);
        else if (current == 2) { renderFactories(p); renderCrafting(p); renderGoods(p); }
    }

    private static String in(long ms) {
        long m = ms / Scanner.MIN;
        return m < 1 ? "closing now" : m >= 60 ? "closes in " + (m / 60) + " h " + (m % 60) + " min" : "closes in " + m + " min";
    }

    private void heading(String s) {
        TextView t = text(s, 15, DIM);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(20);
        snipes.addView(t, lp);
    }

    /** Fills the Snipes tab: prizes you hold, prizes your health covers, then the rest. */
    private void renderSnipes(final SharedPreferences p, final Core.Player me) {
        if (current != 0) return;
        snipes.removeAllViews();
        planBox.removeAllViews();
        for (int i = 0; i < CLOSES.length; i++) {
            boolean on = CLOSES[i] == p.getInt("filterCloses", 60);
            timers[i].setTextColor(on ? GOLD : DIM);
            timers[i].setSelected(on);
        }
        if (!problem.isEmpty()) heading(problem);
        if (me == null || !p.contains("snipes")) { if (problem.isEmpty()) heading("Prizes appear here after the first refresh."); return; }
        int loaded = p.getInt("snipesWithin", 0), wanted = p.getInt("filterCloses", 60);
        if (loaded != 0 && (wanted == 0 || wanted > loaded)) heading("Only battles closing within " + loaded + " min were read. Tap Refresh to read the rest.");
        int readRarity = p.getInt("snipesRarity", 2);
        if (p.getInt("filterRarity", 2) < readRarity) heading("Only " + Core.RARITY[readRarity] + " or better was read. Tap Refresh to read the rest.");
        final long now = System.currentTimeMillis();
        int rarity = p.getInt("filterRarity", 2), within = p.getInt("filterCloses", 60), most = p.getInt("filterDamage", 0);
        final int sort = p.getInt("filterSort", 0);
        java.util.List<JSONObject> reach = new java.util.ArrayList<JSONObject>(), far = new java.util.ArrayList<JSONObject>(), held = new java.util.ArrayList<JSONObject>();
        try {
            JSONArray a = new JSONArray(p.getString("snipes", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long left = o.getLong("c") - now;
                if (left < -2 * Scanner.MIN || Core.rarity(o.getString("i")) < rarity || (within > 0 && left > within * Scanner.MIN)) continue;
                if (o.getLong("d") == 0) held.add(o);
                else if (most > 0 && o.getLong("d") > most) continue;
                else if (me.hitsFor(o.getLong("d")) <= me.hitsAt(o.getLong("c"))) reach.add(o);
                else far.add(o);
            }
        } catch (org.json.JSONException e) { return; }
        java.util.Comparator<JSONObject> order = new java.util.Comparator<JSONObject>() { public int compare(JSONObject x, JSONObject y) {
            if (sort == 2) return Long.compare(x.optLong("c"), y.optLong("c"));
            if (sort == 0) {
                int k = Double.compare(worth(p, y.optString("i")) / me.hitsFor(y.optLong("d")), worth(p, x.optString("i")) / me.hitsFor(x.optLong("d")));
                if (k != 0) return k;
            }
            return Long.compare(x.optLong("d"), y.optLong("d"));
        } };
        java.util.Collections.sort(reach, order); java.util.Collections.sort(far, order); java.util.Collections.sort(held, order);
        java.util.List<JSONObject> open = new java.util.ArrayList<JSONObject>(reach);
        open.addAll(far);
        renderPlan(p, me, open, held);
        section("Within your health", "Your health covers no prize that fits these filters right now.", reach, me, now);
        section("Needs more health or food", null, far, me, now);
        section("Prizes you hold now", null, held, me, now);
        if (busy) heading("Still reading. This list is not complete yet.");
        else heading("Read at " + Scanner.time(p.getLong("snipesAt", 0)) + ". Prices marked About come from Settings. The others are recent sales in the game.");
    }

    /** The best set of prizes for the health to spend, after ammo, gear wear and any prize given up. */
    private void renderPlan(final SharedPreferences p, Core.Player me, java.util.List<JSONObject> open, java.util.List<JSONObject> held) {
        JSONObject worn, prices;
        try { worn = new JSONObject(p.getString("worn", "{}")); prices = new JSONObject(p.getString("goods", "{}")); }
        catch (org.json.JSONException e) { return; }
        double each = Core.hitCost(worn, prices, me.dodge, new Core.Worth() { public double of(String code) { return worth(p, code); } });
        java.util.Map<String, Double> have = new java.util.HashMap<String, Double>();
        for (JSONObject o : held) have.put(o.optString("k"), worth(p, o.optString("i")));
        java.util.List<Core.Aim> aims = new java.util.ArrayList<Core.Aim>();
        for (JSONObject o : open) {
            Core.Aim a = new Core.Aim();
            a.battle = o.optString("l"); a.whole = o.optBoolean("w"); a.damage = o.optLong("d"); a.closes = o.optLong("c"); a.row = o;
            a.worth = worth(p, o.optString("i")) - (have.containsKey(o.optString("k")) ? have.get(o.optString("k")) : 0); // the better prize replaces the one held
            aims.add(a);
        }
        int health = p.getInt("planHealth", 0);
        Core.Plan plan = Core.plan(aims, me, health, each);
        String cost = "Each hit costs about " + String.format("%.2f", each) + " coins in ammo and gear wear.";
        if (plan.steps.isEmpty()) {
            planBox.addView(text(aims.isEmpty() ? "No prizes fit your filters yet." : health > 0 ? "No prize is worth it for that much health."
                    : "No prize pays with the health you will have in time. Type a higher number to plan with food.", 14, TEXT));
            planBox.addView(text(cost, 14, DIM));
            return;
        }
        planBox.addView(text("About " + String.format("%.1f", plan.net) + " coins of profit from " + plan.hits + (plan.hits == 1 ? " hit" : " hits")
                + ", using " + Math.round(plan.hits * me.healthPerHit()) + " health", 16, TEXT));
        int n = 0;
        for (final Core.Step s : plan.steps) {
            if (++n > 12) { planBox.addView(text("And " + (plan.steps.size() - 12) + " more.", 14, DIM)); break; }
            StringBuilder what = new StringBuilder();
            for (Core.Aim a : s.aims) what.append(what.length() == 0 ? "" : " + ").append(Core.RARITY[Core.rarity(a.row.optString("i"))]).append(' ')
                    .append(Core.itemName(a.row.optString("i"))).append(a.whole ? " (battle)" : " (round)");
            TextView t = text(n + ". " + s.hits + (s.hits == 1 ? " hit" : " hits") + ": " + what + "\n" + s.aims.get(0).row.optString("t") + ", by " + Scanner.time(s.closes), 15, TEXT);
            t.setPadding(0, dp(10), 0, dp(4));
            t.setMinHeight(dp(48));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                open(new Intent(Intent.ACTION_VIEW, Uri.parse(s.aims.get(0).battle)));
            } });
            planBox.addView(t);
        }
        planBox.addView(text(cost + " Hits are averages and other players can still pass you, so hit late and check the battle first.", 14, DIM));
    }

    /** A prize with no known price is ranked as at least the rarity below it. */
    private static double worth(SharedPreferences p, String code) {
        double sold = Scanner.salePrice(p, code);
        if (sold > 0) return sold;
        int v = 0;
        for (int k = Core.rarity(code); k >= 2 && v == 0; k--) v = Scanner.gearPrice(p, k);
        return v;
    }

    private static String coins(double v) { return String.format(v < 1 ? "%.4f" : v < 10 ? "%.3f" : "%.2f", v); }

    private static java.util.List<Core.Good> allGoods(SharedPreferences p) {
        try { return Core.goods(new JSONObject(p.getString("recipes", "{}")), new JSONObject(p.getString("goods", "{}"))); }
        catch (org.json.JSONException e) { return new java.util.ArrayList<Core.Good>(); }
    }

    private void title(LinearLayout parent, String s) {
        TextView t = text(s, 20, TEXT);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(24);
        parent.addView(t, lp);
    }

    /** What each factory's engine earns, whether another good would pay, and when storage fills. */
    private void renderFactories(SharedPreferences p) {
        factories.removeAllViews();
        title(factories, "My factories");
        if (!factoryProblem.isEmpty()) factories.addView(text(factoryProblem, 14, TEXT));
        java.util.List<Core.Good> all = allGoods(p);
        double concrete = 0, total = 0;
        java.util.Map<String, Core.Good> by = new java.util.HashMap<String, Core.Good>();
        for (Core.Good g : all) by.put(g.code, g);
        try {
            concrete = new JSONObject(p.getString("goods", "{}")).optDouble("concrete", 0);
            JSONArray a = new JSONArray(p.getString("factories", "[]"));
            if (a.length() == 0 || all.isEmpty()) { factories.addView(text("Your factories appear here after a refresh.", 14, DIM)); return; }
            long now = System.currentTimeMillis();
            Core.Good best = all.get(0);
            for (int i = 0; i < a.length(); i++) {
                Core.Factory f = Core.Factory.parse(a.getJSONObject(i), now);
                Core.Good g = by.get(f.item);
                double day = f.perDay(g), gain = f.perDay(best) - day;
                total += day;
                LinearLayout c = card(factories);
                TextView t = text(f.name, 17, TEXT);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                c.addView(t);
                c.addView(text(Core.goodName(f.item) + ", engine level " + f.engine + ": " + (g == null ? "price unknown" : "about " + String.format("%.1f", day) + " coins a day"), 15, TEXT));
                double cost = Core.CHANGE_CONCRETE * concrete, days = gain > 0 ? cost / gain : Double.MAX_VALUE;
                if (g == best) c.addView(text("Already making the best good", 14, RARITY_COLOR[2]));
                else if (g != null && days <= 14) c.addView(text(Core.goodName(best.code) + " would earn " + String.format("%.1f", gain) + " more a day. Changing costs about "
                        + String.format("%.0f", cost) + " coins and pays back in " + (int) Math.ceil(days) + (days <= 1 ? " day" : " days"), 14, GOLD));
                else if (g != null) c.addView(text("Keep it. " + Core.goodName(best.code) + " earns only " + String.format("%.2f", gain) + " more a day, and changing costs about " + String.format("%.0f", cost) + " coins", 14, DIM));
                long full = f.fullAt();
                String stored = "Storage " + Math.round(f.storedAt(now)) + " of " + Math.round(f.most());
                c.addView(text(full <= now ? stored + ". Full: the engine has stopped" : stored + ", full " + when(full, now) + " or sooner if anyone works there", 14, full <= now ? RARITY_COLOR[6] : DIM));
            }
        } catch (org.json.JSONException e) { return; }
        TextView sum = text("All engines together: about " + String.format("%.1f", total) + " coins a day. Your own work and your workers add to this. Production bonuses, wages and tax are not counted.", 14, DIM);
        sum.setPadding(0, dp(8), 0, 0);
        factories.addView(sum);
    }

    /** What a random craft costs and is worth, by rarity, with real sales if there is an API key. */
    private void renderCrafting(final SharedPreferences p) {
        crafting.removeAllViews();
        title(crafting, "Crafting");
        double scrap, steel;
        try { JSONObject g = new JSONObject(p.getString("goods", "{}")); scrap = g.optDouble("scraps", 0); steel = g.optDouble("steel", 0); }
        catch (org.json.JSONException e) { return; }
        if (!(scrap > 0) || !(steel > 0)) { crafting.addView(text("Crafting costs appear here after a refresh.", 14, DIM)); return; }
        if (!craftNote.isEmpty()) crafting.addView(text(craftNote, 14, TEXT));
        boolean key = p.contains("apiKey") && !Core.keyRefused;
        for (int r = 6; r >= 2; r--) {
            final int rarity = r;
            final String[] codes = Core.pieces(r);
            double[] worth = new double[6];
            int real = 0;
            for (int i = 0; i < 6; i++) { worth[i] = worth(p, codes[i]); if (Scanner.salePrice(p, codes[i]) > 0) real++; }
            double cost = Core.craftCost(r, scrap, steel, false), value = Core.craftWorth(worth), gain = value - cost;
            boolean even = Math.abs(gain) < 0.02 * cost;
            LinearLayout c = card(crafting), head = new LinearLayout(this);
            TextView name = text(Core.RARITY[r], 17, RARITY_COLOR[r]);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            head.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            head.addView(text(even ? "Breaks even" : (gain > 0 ? "Gains " : "Loses ") + String.format("%.1f", Math.abs(gain)), 16, even ? GOLD : gain > 0 ? RARITY_COLOR[2] : RARITY_COLOR[6]));
            c.addView(head);
            c.addView(text(String.format("%,d", Core.SCRAPS[r]) + " scraps + " + Core.STEEL[r] + " steel: costs " + String.format("%.1f", cost)
                    + ", sells for " + (real == 6 ? "" : "about ") + String.format("%.1f", value) + " on average", 14, TEXT));
            if (real == 6) {
                int top = 0;
                StringBuilder s = new StringBuilder();
                for (int i = 0; i < 6; i++) {
                    if (worth[i] > worth[top]) top = i;
                    double d = Scanner.salesPerDay(p, codes[i]);
                    s.append('\n').append(cap(Core.itemName(codes[i]))).append(": ").append(String.format(worth[i] < 100 ? "%.1f" : "%.0f", worth[i])).append(" coins")
                            .append(d < 0 ? "" : ", " + (d >= 10 ? Math.round(d) + "" : String.format("%.1f", d)) + " sold a day");
                }
                double chosen = worth[top] - Core.craftCost(r, scrap, steel, true);
                c.addView(text("Choosing the " + Core.itemName(codes[top]) + ": " + (chosen >= 0 ? "gains " : "loses ") + String.format("%.1f", Math.abs(chosen)) + s, 14, DIM));
            } else if (key) {
                Button b = new Button(this);
                b.setText("Read real sales"); b.setAllCaps(false); b.setEnabled(!busy);
                b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { readSales(codes, rarity); } });
                c.addView(b);
            }
        }
        TextView n = text("A random craft gives the weapon 30% of the time and each other piece 14%. " + (key ? "" : "Add an API key in Settings to see real prices and sales a day. ")
                + "Prices marked about come from Settings. Market tax is not counted.", 14, DIM);
        n.setPadding(0, dp(8), 0, 0);
        crafting.addView(n);
    }

    private void readSales(final String[] codes, int rarity) {
        if (busy) return;
        busy = true;
        check.setEnabled(false);
        craftNote = "Reading " + Core.RARITY[rarity].toLowerCase() + " sales…";
        renderCrafting(Scanner.prefs(this));
        final Context app = getApplicationContext();
        new Thread(new Runnable() { public void run() {
            final String bad = Scanner.readSales(Scanner.prefs(app), new Core(Core.patient(Core.NET, null)), java.util.Arrays.asList(codes));
            runOnUiThread(new Runnable() { public void run() {
                busy = false;
                craftNote = bad;
                check.setEnabled(true);
                render();
            } });
        } }).start();
    }

    private static String when(long t, long now) {
        if (t == Long.MAX_VALUE) return "never";
        return (t - now < 20 * Core.HOUR ? "at " : new java.text.SimpleDateFormat("EEEE", java.util.Locale.ENGLISH).format(new java.util.Date(t)) + " at ") + Scanner.time(t);
    }

    /** Fills the Economy tab: is each finished good worth making, and what earns most per point of work? */
    private void renderGoods(SharedPreferences p) {
        goods.removeAllViews();
        title(goods, "What to make");
        java.util.List<Core.Good> all = allGoods(p);
        if (!goodsProblem.isEmpty()) note(goodsProblem);
        if (all.isEmpty()) { if (goodsProblem.isEmpty()) note("Prices appear here after the first refresh."); return; }
        Core.Good top = all.get(0);
        LinearLayout best = card(goods);
        TextView t = text("Best for a factory now: " + Core.goodName(top.code), 18, GOLD);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        best.addView(t);
        best.addView(text(coins(top.perWork()) + " coins per point of work" + (top.raw ? "" : ", after buying ingredients"), 14, TEXT));
        java.util.List<Core.Good> made = new java.util.ArrayList<Core.Good>(), raw = new java.util.ArrayList<Core.Good>();
        for (Core.Good g : all) (g.raw ? raw : made).add(g);
        java.util.Collections.sort(made, new java.util.Comparator<Core.Good>() { public int compare(Core.Good x, Core.Good y) { return Double.compare(y.ratio(), x.ratio()); } });
        note("Finished goods: price divided by cost");
        for (Core.Good g : made) {
            LinearLayout c = card(goods);
            double k = g.ratio();
            boolean close = Math.abs(k - 1) < 0.01;
            LinearLayout head = new LinearLayout(this);
            TextView name = text(Core.goodName(g.code), 17, TEXT);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            head.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            TextView score = text(String.format("%.3f", k), 17, close ? GOLD : k > 1 ? RARITY_COLOR[2] : RARITY_COLOR[6]);
            score.setTypeface(Typeface.DEFAULT_BOLD);
            head.addView(score);
            c.addView(head);
            String rawName = g.recipe.substring(g.recipe.indexOf(' ') + 1);
            c.addView(text(close ? "About the same as making " + rawName : k > 1 ? "Worth making over " + rawName : "Make " + rawName + " instead", 15, TEXT));
            c.addView(text(g.recipe + " + " + (long) g.work + " work\nSells for " + coins(g.price) + ", costs " + coins(g.breakEven())
                    + "\nEarns " + coins(g.perWork()) + " per work, " + rawName + " earns " + coins(g.rawRate), 14, DIM));
        }
        note("Raw materials: coins per point of work");
        LinearLayout c = card(goods);
        for (Core.Good g : raw) row(c, Core.goodName(g.code), text(coins(g.perWork()), 16, TEXT));
        note("Cost is the ingredients at market price, plus the work paid at what the raw material earns. Above 1.000 is worth making. Regional production bonuses, wages and market tax are not counted. Read at " + Scanner.time(p.getLong("goodsAt", 0)) + ".");
    }

    private void note(String s) {
        TextView t = text(s, 15, DIM);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(20);
        goods.addView(t, lp);
    }

    private void section(String title, String empty, java.util.List<JSONObject> rows, Core.Player me, long now) {
        if (rows.isEmpty() && empty == null) return;
        heading(title + (rows.isEmpty() ? "" : " (" + rows.size() + ")"));
        if (rows.isEmpty()) { snipes.addView(text(empty, 14, TEXT)); return; }
        for (int i = 0; i < Math.min(30, rows.size()); i++) {
            final JSONObject o = rows.get(i);
            String code = o.optString("i");
            long d = o.optLong("d");
            LinearLayout c = card(snipes);
            LinearLayout top = new LinearLayout(this);
            TextView name = text(Core.RARITY[Core.rarity(code)] + " " + Core.itemName(code), 17, RARITY_COLOR[Core.rarity(code)]);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            top.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            double sold = Scanner.salePrice(Scanner.prefs(this), code);
            int price = Scanner.gearPrice(Scanner.prefs(this), Core.rarity(code));
            if (sold > 0) top.addView(text(String.format(sold < 100 ? "%.1f coins" : "%.0f coins", sold), 15, TEXT));
            else if (price > 0) top.addView(text("About " + price + " coins", 15, TEXT));
            c.addView(top);
            if (d > 0) c.addView(text(cap(me.hitsText(d)) + " (" + String.format("%,d", d) + " damage)", 15, TEXT));
            long left = o.optLong("c") - now;
            c.addView(text(o.optString("t") + (o.optBoolean("w") ? ", whole battle" : ", this round"), 14, DIM));
            c.addView(text(cap(in(left)) + " (" + Scanner.time(o.optLong("c")) + ")", 14, left <= 30 * Scanner.MIN ? GOLD : DIM));
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                open(new Intent(Intent.ACTION_VIEW, Uri.parse(o.optString("l"))));
            } });
        }
        if (rows.size() > 30) snipes.addView(text("And " + (rows.size() - 30) + " more. Use the filters to narrow the list.", 14, DIM));
    }

    private static String cap(String s) { return s.substring(0, 1).toUpperCase() + s.substring(1); }

    private void render() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        battery.setVisibility(pm.isIgnoringBatteryOptimizations(getPackageName()) ? View.GONE : View.VISIBLE);
        SharedPreferences p = Scanner.prefs(this);
        Core.Player me = Scanner.player(p);
        if (p.getString("userId", null) == null) { who.setText("Who are you in the game?"); stats.setText("Your name lets the app work out how many hits you need."); }
        else if (me == null) { who.setText(p.getString("name", "")); stats.setText("Stats not loaded yet"); }
        else {
            long t = System.currentTimeMillis();
            int n = me.hitsAt(t);
            who.setText(me.name + ", level " + me.level);
            android.text.SpannableStringBuilder all = new android.text.SpannableStringBuilder("About " + Math.round(me.perHit()) + " damage a hit, health for about " + n + (n == 1 ? " hit" : " hits"));
            for (int i = 0; i < Core.BARS.length; i++) {
                double[] b = me.bars[i];
                if (b == null) continue;
                double v = me.barAt(i, t);
                boolean full = v >= b[1] - 1e-6;
                int from = all.length();
                all.append("\n").append(Core.BARS[i][1]).append(' ').append(String.format(b[1] < 20 ? "%.1f" : "%.0f", v)).append(" of ").append(String.valueOf(Math.round(b[1])));
                all.append(full ? ": full, losing " + String.format(b[2] < 2 ? "%.1f" : "%.0f", b[2]) + " an hour" : ", full " + when(me.fullAt(i), t));
                if (full) all.setSpan(new android.text.style.ForegroundColorSpan(GOLD), from, all.length(), 0);
            }
            stats.setText(all);
        }
        keyState.setText(!p.contains("apiKey") ? "No key saved. The app works without one."
                : Core.keyRefused ? "The game refused your saved key. The app is working without it. Paste a new one or remove it." : "Key saved.");
        String s = p.getString("status", "");
        if (!Scanner.on(this)) s = "Alerts are off. " + s;
        else if (p.getLong("next", 0) > System.currentTimeMillis()) s += "\nNext check at " + Scanner.time(p.getLong("next", 0));
        status.setText(s);
        page();
    }

    private void renderBattles(SharedPreferences p) {
        list.removeAllViews();
        try {
            JSONArray a = new JSONArray(p.getString("list", "[]"));
            for (int i = 0; i < a.length(); i++) {
                final JSONObject o = a.getJSONObject(i);
                long left = o.getLong("c") - System.currentTimeMillis();
                if (left < -10 * Scanner.MIN) continue;
                LinearLayout c = card(list);
                TextView t = text(o.getString("t"), 17, TEXT);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                c.addView(t);
                long m = Math.max(0, left / Scanner.MIN);
                String in = m >= 60 ? (m / 60) + " h " + (m % 60) + " min" : m + " min";
                c.addView(text("Closes in " + in + " (" + Scanner.time(o.getLong("c")) + "), score " + o.getString("s"), 14, m <= 30 ? GOLD : DIM));
                if (!o.isNull("p")) c.addView(text(o.getString("p"), 14, TEXT));
                c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    open(new Intent(Intent.ACTION_VIEW, Uri.parse(o.optString("l"))));
                } });
            }
        } catch (org.json.JSONException ignored) { }
    }
}
