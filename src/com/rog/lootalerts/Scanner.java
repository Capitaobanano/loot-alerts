package com.rog.lootalerts;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.PowerManager;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

final class Scanner {
    static final String CHANNEL = "closing";
    static final long MIN = 60000L;
    static final long MAX_GAP = 30 * MIN;
    private static final Object LOCK = new Object();

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("loot", Context.MODE_PRIVATE); }
    static boolean on(Context c) { return prefs(c).getBoolean("on", true); }

    static void useKey(SharedPreferences p) {
        String k = p.getString("apiKey", null);
        if (k == null ? Core.apiKey != null : !k.equals(Core.apiKey)) { Core.apiKey = k; Core.keyRefused = false; }
    }

    /** Reads recent sales of these pieces, at most twice a day each. Only with an API key. */
    static String readSales(SharedPreferences p, Core core, java.util.Collection<String> codes) {
        if (Core.apiKey == null || Core.keyRefused) return "This needs a working API key.";
        long now = System.currentTimeMillis();
        try {
            for (String code : new java.util.TreeSet<String>(codes)) {
                JSONObject saved = new JSONObject(p.getString("sales", "{}")), one = saved.optJSONObject(code);
                if (one != null && one.has("d") && now - one.optLong("at") < 12 * 60 * MIN) continue;
                Core.Sales v = core.sales(code, now);
                saved.put(code, new JSONObject().put("v", v.price).put("d", v.perDay).put("at", now));
                p.edit().putString("sales", saved.toString()).apply();
            }
            return "";
        } catch (Exception e) { return "Could not read all the sales: " + (e.getMessage() == null ? "no connection" : e.getMessage()); }
    }

    /** Sales a day of a piece of gear, or -1 if not read. */
    static double salesPerDay(SharedPreferences p, String code) {
        if (!p.contains("apiKey")) return -1;
        try {
            JSONObject one = new JSONObject(p.getString("sales", "{}")).optJSONObject(code);
            return one == null || !one.has("d") || System.currentTimeMillis() - one.optLong("at") > 7L * 24 * 60 * MIN ? -1 : one.optDouble("d", -1);
        } catch (org.json.JSONException e) { return -1; }
    }

    /** Recent sale price of a piece of gear, or 0 if there is none from the last week. */
    static double salePrice(SharedPreferences p, String code) {
        if (!p.contains("apiKey")) return 0;
        try {
            JSONObject one = new JSONObject(p.getString("sales", "{}")).optJSONObject(code);
            return one == null || System.currentTimeMillis() - one.optLong("at") > 7L * 24 * 60 * MIN ? 0 : one.optDouble("v", 0);
        } catch (org.json.JSONException e) { return 0; }
    }

    /** Gear price the player set for a rarity, or the starting one. */
    static int gearPrice(SharedPreferences p, int rarity) { return p.getInt("gear" + rarity, Core.GEAR_PRICE[rarity]); }

    /** Told as soon as something new is saved and can be shown. */
    interface Ready { void ready(); }

    private static String why(Exception e) { return e.getMessage() == null ? "no connection" : e.getMessage(); }

    /**
     * A refresh while the app is open. Quick things come first, so the screen fills at once, then the prize lists that
     * are missing or too old, soonest to close first. strict is for the Refresh button: only the last minute counts as new.
     * Returns {problem with snipes, problem with prices, problem with factories}, "" for none.
     */
    static String[] refresh(Context c, boolean strict, Core.Progress progress, Ready ready) {
        SharedPreferences p = prefs(c);
        String user = p.getString("userId", null);
        String[] bad = {"", "", ""};
        if (user == null) return bad;
        inFront = true; // a background load stops at its next request and leaves the rest to this one
        try { synchronized (LISTS) {
            Core.slow = false;
            useKey(p);
            Core core = new Core(Core.remember(Core.patient(Core.NET, progress)));
            long now = System.currentTimeMillis();
            try { refreshPlayer(c, core, user, now); } catch (Exception ignored) { } // the saved stats still work
            try { prices(p, core, now); } catch (Exception e) { bad[1] = "Could not load prices: " + why(e); }
            try { p.edit().putString("worn", core.worn(user).toString()).apply(); } catch (Exception ignored) { }
            ready.ready();
            List<Core.Battle> battles = null;
            try {
                now = System.currentTimeMillis();
                battles = core.battles(countries(c, core, now), now);
                saveBattles(p, battles, now);
                Lists lists = new Lists(p, battles);
                ready.ready();
                bad[0] = lists.read(core, user, now, p.getInt("filterCloses", 60), strict, 0, progress);
            } catch (Exception e) { bad[0] = "Could not load the prizes: " + why(e); }
            ready.ready();
            final long read = now;
            now = System.currentTimeMillis();
            try { recipes(p, core, now); } catch (Exception e) { bad[1] = "Could not load recipes: " + why(e); }
            if (strict || now - p.getLong("factoriesAt", 0) > 10 * MIN) try { factories(p, core, user, now); } catch (Exception e) { bad[2] = "Could not load your factories: " + why(e); }
            ready.ready();
            if (battles != null) synchronized (LOCK) { scan(c, true, core, battles, read); }
            ready.ready();
            if (p.contains("apiKey") && !Core.keyRefused) try { // last, because the list already works without it
                java.util.Set<String> codes = new java.util.TreeSet<String>();
                JSONArray rows = new JSONArray(p.getString("snipes", "[]"));
                for (int i = 0; i < rows.length(); i++) codes.add(rows.getJSONObject(i).getString("i"));
                readSales(p, core, codes);
            } catch (org.json.JSONException ignored) { }
        } } finally { inFront = false; }
        return bad;
    }

    private static void prices(SharedPreferences p, Core core, long now) throws Exception {
        p.edit().putString("goods", core.prices().toString()).putLong("goodsAt", now).apply();
    }
    private static void recipes(SharedPreferences p, Core core, long now) throws Exception {
        if (!p.contains("recipes") || now - p.getLong("recipesAt", 0) > 24 * 60 * MIN)
            p.edit().putString("recipes", core.recipes().toString()).putLong("recipesAt", now).apply();
    }
    private static void factories(SharedPreferences p, Core core, String user, long now) throws Exception {
        p.edit().putString("factories", core.factories(user, now).toString()).putLong("factoriesAt", now).apply();
    }

    // ---- loading in the background ----
    /** Held by whichever load is running, so there is only ever one. */
    private static final Object LISTS = new Object();
    static volatile boolean inFront, stopLoad;
    static final int LOAD_OFF = 0, LOAD_WIFI = 1, LOAD_ANY = 2;
    static int loading(SharedPreferences p) { return p.getInt("load", LOAD_WIFI); }

    /**
     * A slow load while the app is closed: the player's figures, then the prize lists that need reading, one request
     * every two seconds for at most eight minutes. It stops at once if the app is opened.
     */
    static void load(Context c) {
        SharedPreferences p = prefs(c);
        String user = p.getString("userId", null);
        if (user == null || inFront || loading(p) == LOAD_OFF) return;
        long bytes = Core.received.get(), started = System.currentTimeMillis();
        String said;
        synchronized (LISTS) {
            stopLoad = false;
            Core.slow = true;
            useKey(p);
            try {
                Core core = new Core(Core.remember(new Core.Http() { public String get(String url) throws java.io.IOException {
                    if (inFront || stopLoad) throw new Stopped();
                    return Core.NET.get(url);
                } }));
                refreshPlayer(c, core, user, started);
                if (started - p.getLong("goodsAt", 0) > 60 * MIN) prices(p, core, started);
                if (started - p.getLong("factoriesAt", 0) > 180 * MIN) { recipes(p, core, started); factories(p, core, user, started); }
                long now = System.currentTimeMillis();
                List<Core.Battle> battles = core.battles(countries(c, core, now), now);
                saveBattles(p, battles, now);
                int within = p.getInt("filterCloses", 60);
                new Lists(p, battles).read(core, user, now, within == 0 ? 0 : Math.max(within, 90), false, started + 8 * MIN, null);
                said = "Last loaded at " + time(System.currentTimeMillis());
            } catch (Stopped e) { said = "Paused at " + time(System.currentTimeMillis()) + " because the app was opened or the phone stopped it"; }
            catch (Exception e) { said = "Stopped at " + time(System.currentTimeMillis()) + ": " + why(e); }
            finally { Core.slow = false; }
        }
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(new Date(started));
        long used = (today.equals(p.getString("usedDay", "")) ? p.getLong("used", 0) : 0) + Core.received.get() - bytes;
        p.edit().putString("loadSaid", said).putString("usedDay", today).putLong("used", used).apply();
    }

    private static final class Stopped extends java.io.IOException { Stopped() { super("Stopped"); } }

    static final int LOAD_JOB = 2;

    /** Asks Android to run the background load about every 15 minutes, also after a restart. */
    static void planLoads(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        SharedPreferences p = prefs(c);
        int how = loading(p);
        if (how == LOAD_OFF) { js.cancel(LOAD_JOB); p.edit().remove("planned").apply(); return; }
        boolean there = false;
        for (JobInfo j : js.getAllPendingJobs()) there |= j.getId() == LOAD_JOB;
        if (there && p.getInt("planned", -1) == how) return; // asking again would restart the 15 minutes
        js.schedule(new JobInfo.Builder(LOAD_JOB, new ComponentName(c, LoadJob.class)).setPeriodic(15 * MIN).setPersisted(true)
                .setRequiredNetworkType(how == LOAD_WIFI ? JobInfo.NETWORK_TYPE_UNMETERED : JobInfo.NETWORK_TYPE_ANY).build());
        p.edit().putInt("planned", how).apply();
    }

    /** The open battles, for the Battles tab. */
    private static void saveBattles(SharedPreferences p, List<Core.Battle> battles, long now) throws org.json.JSONException {
        JSONArray list = new JSONArray();
        for (Core.Battle b : battles)
            list.put(new JSONObject().put("t", b.attacker + " vs " + b.defender).put("s", b.attPoints + " to " + b.defPoints)
                    .put("c", b.closesAt).put("l", b.link()).put("r", b.roundId));
        p.edit().putString("list", list.toString()).putLong("last", now).apply();
    }

    /** The player's damage in a battle, remembered until they fight again, or for an hour at most. */
    private static Core.Own own(final SharedPreferences p, final Core core, final String user) {
        final double fought = fought(p);
        return new Core.Own() { public double damage(String battleId) throws java.io.IOException, org.json.JSONException {
            synchronized (OWN) {
                long now = System.currentTimeMillis();
                JSONObject o = new JSONObject(p.getString("own", "{}"));
                if (!user.equals(o.optString("user")) || o.optDouble("fought", -2) != fought || now - o.optLong("at") > 60 * MIN)
                    o = new JSONObject().put("user", user).put("fought", fought).put("at", now).put("b", new JSONObject());
                JSONObject b = o.getJSONObject("b");
                if (b.has(battleId)) return b.getDouble(battleId);
                double v = core.battleDamage(battleId, user);
                b.put(battleId, v);
                p.edit().putString("own", o.toString()).apply();
                return v;
            }
        } };
    }
    private static final Object OWN = new Object();
    private static double fought(SharedPreferences p) { Core.Player me = player(p); return me == null ? -1 : me.fought; }

    /**
     * The saved prize lists. "snipes" holds the prizes, "reads" when and how each list was read, and "pools" every list
     * open now, so the app can tell what is still unread.
     */
    private static final class Lists {
        final SharedPreferences p;
        final List<Core.Pool> open;
        final Map<String, List<JSONObject>> rows = new HashMap<String, List<JSONObject>>();
        final JSONObject reads;

        /** Drops lists that have closed and moves the rest to their new closing times. */
        Lists(SharedPreferences p, List<Core.Battle> battles) throws org.json.JSONException {
            this.p = p;
            open = Core.pools(battles, 0);
            JSONArray saved = new JSONArray(p.getString("snipes", "[]"));
            JSONObject before = new JSONObject(p.getString("reads", "{}"));
            reads = new JSONObject();
            JSONArray pools = new JSONArray();
            for (Core.Pool pool : open) {
                String k = key(pool);
                pools.put(new JSONObject().put("k", k).put("c", pool.closesAt()));
                if (!before.has(k)) continue;
                reads.put(k, before.getJSONObject(k));
                List<JSONObject> mine = new ArrayList<JSONObject>();
                for (int i = 0; i < saved.length(); i++) {
                    JSONObject o = saved.getJSONObject(i);
                    if (k.equals(o.optString("k"))) mine.add(o.put("c", pool.closesAt()));
                }
                rows.put(k, mine);
            }
            p.edit().putString("pools", pools.toString()).apply();
            save();
        }

        void save() {
            JSONArray out = new JSONArray();
            for (List<JSONObject> l : rows.values()) for (JSONObject o : l) out.put(o);
            p.edit().putString("snipes", out.toString()).putString("reads", reads.toString()).apply();
        }

        /** Whether a saved list can still be used, as far as its age goes. */
        private boolean good(Core.Pool pool, long now, int rarity, boolean strict) {
            JSONObject o = reads.optJSONObject(key(pool));
            if (o == null || o.optInt("depth", 9) > rarity) return false;
            long most = Core.goodFor(pool.closesAt() - now);
            return now - o.optLong("at") <= (strict ? Math.min(MIN, most) : most);
        }

        /** After the player has fought, a list still holds only if their own place in it did not change. */
        private boolean sameDamage(Core.Pool pool, double fought, Core.Own own) throws java.io.IOException, org.json.JSONException {
            JSONObject o = reads.getJSONObject(key(pool));
            if (o.optDouble("fought", -1) == fought) return true;
            double dealt = own.damage(pool.battle.id), then = o.optDouble("mine", 0); // -1: the player is in this round
            if (then < 0 || (then == 0 ? dealt > 0 : !pool.whole || Math.abs(dealt - then) >= 1)) return false;
            o.put("fought", fought);
            return true;
        }

        /** Reads every list that needs it, soonest to close first, until the given time (0 for no end). */
        String read(Core core, final String user, final long now, int within, boolean strict, final long until, final Core.Progress progress) throws Exception {
            final int rarity = p.getInt("filterRarity", 2);
            final double fought = fought(p);
            Core.Own own = own(p, core, user);
            List<Core.Pool> need = new ArrayList<Core.Pool>();
            for (Core.Pool pool : open) {
                if (within != 0 && pool.closesAt() - now > within * MIN) continue;
                if (!good(pool, now, rarity, strict)) { need.add(pool); continue; }
                try { if (!sameDamage(pool, fought, own)) need.add(pool); }
                catch (Stopped e) { throw e; }
                catch (java.io.IOException e) { need.add(pool); }
            }
            int failed = 0;
            long shown = System.currentTimeMillis();
            try {
                for (int i = 0; i < need.size(); i++) {
                    if (until != 0 && System.currentTimeMillis() > until) break;
                    Core.Pool pool = need.get(i);
                    try { pool.ranking = core.ranking(pool.battle, pool.whole, user, rarity, own); }
                    catch (Stopped e) { throw e; }
                    catch (Core.LimitReached e) { if (until != 0) throw e; failed++; pool.failed = true; }
                    catch (java.io.IOException e) { failed++; pool.failed = true; }
                    if (!pool.failed) {
                        List<JSONObject> l = new ArrayList<JSONObject>();
                        addRows(l, pool, user, rarity);
                        rows.put(key(pool), l);
                        double mine = 0;
                        for (Core.Entry e : pool.ranking) if (e.user.equals(user)) mine = pool.whole ? e.value : -1;
                        reads.put(key(pool), new JSONObject().put("at", System.currentTimeMillis()).put("depth", rarity).put("fought", fought).put("mine", mine));
                        pool.ranking = null; // read and no longer needed
                    }
                    if (System.currentTimeMillis() - shown > 1500) { shown = System.currentTimeMillis(); save(); }
                    if (progress != null) progress.at(i + 1, need.size(), pool);
                }
            } finally { save(); } // whatever was read is kept, even if the load is cut short
            if (failed == 0) { p.edit().putLong("snipesAt", now).apply(); return ""; }
            if (failed == need.size()) return "Could not read the prizes. Try again in a minute.";
            return failed + " of " + need.size() + " prize lists could not be read, so some prizes are missing. Tap Refresh to try again.";
        }
    }

    private static String key(Core.Pool pool) { return pool.whole ? "b" + pool.battle.id : "r" + pool.battle.roundId; }

    private static void addRows(List<JSONObject> rows, Core.Pool pool, String user, int rarity) throws org.json.JSONException {
        String held = Core.held(pool.ranking, user);
        if (held != null) rows.add(row(pool, held, 0));
        for (Core.Prize z : Core.prizes(pool.ranking, user, rarity, Long.MAX_VALUE, pool.whole)) rows.add(row(pool, z.code, z.extra));
    }

    private static JSONObject row(Core.Pool pool, String code, long extra) throws org.json.JSONException {
        return new JSONObject().put("k", key(pool)).put("i", code).put("d", extra).put("w", pool.whole).put("c", pool.closesAt())
                .put("t", pool.battle.attacker + " vs " + pool.battle.defender).put("l", pool.battle.link());
    }

    /** One check in the background. */
    static void run(Context c) {
        PowerManager.WakeLock wl = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lootalerts:scan");
        wl.acquire(90000);
        try {
            synchronized (LOCK) {
                useKey(prefs(c));
                scan(c, false, new Core(Core.remember(Core.NET)), null, System.currentTimeMillis());
            }
        } finally { if (wl.isHeld()) wl.release(); }
    }

    /** Finds rounds to alert about. battles is null unless a refresh has just read them, at now. */
    private static void scan(Context c, boolean fromUser, Core core, List<Core.Battle> battles, long now) {
        SharedPreferences p = prefs(c);
        String user = p.getString("userId", null);
        if (user == null) {
            p.edit().putString("status", "Enter your name in the game to start.").apply();
            return;
        }
        final long started = System.currentTimeMillis();
        long lead = p.getInt("lead", 20) * MIN;
        long next = now + MAX_GAP;
        String status;
        // Set a fallback first, so one failed or interrupted check never stops the alerts.
        if (on(c)) schedule(c, now + 5 * MIN);
        try {
            if (battles == null) { battles = core.battles(countries(c, core, now), now); saveBattles(p, battles, now); }
            Core.Own own = own(p, core, user);
            JSONObject alerted = new JSONObject(p.getString("alerted", "{}"));
            int minRarity = p.getInt("rarity", 2);
            Core.Player me = player(p);
            boolean fresh = false;
            long max = 0;
            boolean quiet = quiet(p, now);
            int found = 0, failed = 0;
            for (Core.Battle b : battles) {
                boolean due = b.closesAt - now <= lead;
                List<Core.Prize> prizes = null;
                boolean done = alerted.has(b.roundId);
                boolean alert = due && on(c) && !done;
                if (alert && System.currentTimeMillis() - started < 40000) {
                    try {
                        if (!fresh) { // stats once per check, and only when a round needs them
                            fresh = true;
                            if (!fromUser) try { me = refreshPlayer(c, core, user, now); }
                            catch (Exception e) { if (me == null || !user.equals(me.id)) { fresh = false; throw e; } }
                            if (me == null) throw new java.io.IOException("Stats not loaded");
                            max = (long) (p.getInt("hits", 5) * me.perHit());
                        }
                        prizes = Core.prizes(core.ranking(b, false, user, minRarity, own), user, minRarity, max, false);
                        if (b.battleMayEnd)
                            prizes.addAll(Core.prizes(core.ranking(b, true, user, minRarity, own), user, minRarity, max, true));
                    } catch (Exception e) { failed++; next = Math.min(next, now + 3 * MIN); }
                } else if (alert) next = Math.min(next, now + 2 * MIN);
                if (prizes != null) {
                    if (!prizes.isEmpty() && !quiet) { notifyBattle(c, b, prizes, me); found++; }
                    alerted.put(b.roundId, now);
                }
                if (!due) next = Math.min(next, b.closesAt - lead);
            }
            Iterator<String> it = alerted.keys();
            while (it.hasNext()) if (now - alerted.optLong(it.next()) > 24 * 60 * MIN) it.remove();
            status = battles.size() + " battles checked at " + time(now)
                    + (failed > 0 ? ". " + failed + " could not be read, retrying soon" : "")
                    + (found > 0 ? ". " + found + (found == 1 ? " alert sent" : " alerts sent") : "");
            p.edit().putString("alerted", alerted.toString()).apply();
        } catch (Exception e) {
            next = now + 5 * MIN;
            status = "Check failed at " + time(now) + ": " + (e.getMessage() == null ? "no connection" : e.getMessage());
        }
        p.edit().putString("status", status).apply();
        if (on(c)) schedule(c, Math.max(next, System.currentTimeMillis() + MIN));
    }

    static SharedPreferences growth(Context c) { return c.getSharedPreferences("growth", Context.MODE_PRIVATE); }
    static JSONArray history(Context c) {
        try { return new JSONArray(growth(c).getString(prefs(c).getString("userId", ""), "[]")); }
        catch (org.json.JSONException e) { return new JSONArray(); }
    }

    static Core.Player player(SharedPreferences p) { return Core.Player.load(p.getString("player", "")); }

    static Core.Player refreshPlayer(Context c, Core core, String id, long now) throws Exception {
        Core.Player me = core.player(id, now);
        SharedPreferences p = prefs(c);
        p.edit().putString("player", me.save().toString()).apply();
        if (me.grown[Core.WORTH] > 0) synchronized (Scanner.class) { // the growth history, kept only on this phone
            SharedPreferences g = growth(c);
            g.edit().putString(id, Core.addReading(new JSONArray(g.getString(id, "[]")), now, me.grown).toString()).apply();
        }
        return me;
    }

    private static Map<String, String> countries(Context c, Core core, long now) throws Exception {
        SharedPreferences p = prefs(c);
        Map<String, String> m = new HashMap<String, String>();
        String saved = p.getString("countries", null);
        if (saved != null && now - p.getLong("countriesAt", 0) < 7L * 24 * 60 * MIN) {
            JSONObject o = new JSONObject(saved);
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); m.put(k, o.getString(k)); }
            return m;
        }
        m = core.countries();
        if (!m.isEmpty()) p.edit().putString("countries", new JSONObject(m).toString()).putLong("countriesAt", now).apply();
        return m;
    }

    static boolean quiet(SharedPreferences p, long now) {
        int q = p.getInt("quiet", 0);
        if (q == 0) return false;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        int h = cal.get(Calendar.HOUR_OF_DAY);
        int from = new int[]{0, 23, 0, 1}[q];
        return ((h - from + 24) % 24) < 8;
    }

    static String describe(List<Core.Prize> prizes, Core.Player me) {
        if (prizes.isEmpty()) return "No better prize within your hit limit";
        StringBuilder s = new StringBuilder();
        for (Core.Prize x : prizes) {
            if (s.length() > 0) s.append('\n');
            s.append(x.label()).append(": ").append(me.hitsText(x.extra)).append(" (").append(String.format("%,d", x.extra)).append(" damage)");
            if (x.wholeBattle) s.append(", if the battle ends");
        }
        return s.toString();
    }

    static String time(long t) { return DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(t)); }

    // ---- notifications ----
    static void channel(Context c) {
        try { // Android 8 classes, reached by name because the build kit is older
            Class<?> k = Class.forName("android.app.NotificationChannel");
            Object ch = k.getConstructor(String.class, CharSequence.class, int.class)
                    .newInstance(CHANNEL, "Battles closing soon", 4);
            k.getMethod("enableVibration", boolean.class).invoke(ch, true);
            NotificationManager.class.getMethod("createNotificationChannel", k).invoke(manager(c), ch);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static NotificationManager manager(Context c) { return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); }

    static Notification.Builder builder(Context c) {
        try {
            return (Notification.Builder) Notification.Builder.class
                    .getConstructor(Context.class, String.class).newInstance(c, CHANNEL);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static void notifyBattle(Context c, Core.Battle b, List<Core.Prize> prizes, Core.Player me) {
        Core.Prize first = prizes.get(0);
        long mins = Math.max(1, (b.closesAt - System.currentTimeMillis()) / MIN);
        show(c, b.roundId.hashCode(), first.label() + ": " + me.hitsText(first.extra),
                b.attacker + " vs " + b.defender + ", closes in about " + mins + " min (" + time(b.closesAt) + ")",
                describe(prizes, me) + "\n" + healthText(me, b.closesAt), b.link(), Math.max(MIN, b.closesAt - System.currentTimeMillis() + 10 * MIN));
    }

    static String healthText(Core.Player me, long closesAt) {
        int n = me.hitsAt(closesAt);
        return n < 1 ? "You won't have the health for a hit by then without food." : "You'll have health for about " + n + (n == 1 ? " hit" : " hits") + " by then.";
    }

    static void show(Context c, int id, String title, String text, String more, String link, long ttl) {
        channel(c);
        Intent open = new Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder n = builder(c).setSmallIcon(R.drawable.ic_stat).setColor(0xFFF0B64B)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text + "\n" + more))
                .setContentIntent(pi).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER);
        try { Notification.Builder.class.getMethod("setTimeoutAfter", long.class).invoke(n, ttl); } catch (Exception ignored) { }
        manager(c).notify(id, n.build());
    }

    // ---- timing ----
    static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, long at) {
        prefs(c).edit().putLong("next", at).apply();
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c)); }
        catch (SecurityException e) { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(c)); }
    }

    static void start(Context c) {
        backup(c);
        schedule(c, System.currentTimeMillis() + 5000);
    }

    static void backup(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        js.schedule(new JobInfo.Builder(1, new ComponentName(c, BackupJob.class))
                .setPeriodic(15 * MIN).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
    }

    static void stop(Context c) {
        ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).cancel(1); // the background load has its own switch
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(alarm(c));
    }
}
