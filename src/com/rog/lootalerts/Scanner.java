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
     * A refresh while the app is open. Quick things come first, so the screen fills at once, then the prize lists,
     * soonest to close first. Everything shares one set of answers, so nothing is asked for twice.
     * Returns {problem with snipes, problem with prices, problem with factories}, "" for none.
     */
    static String[] refresh(Context c, Core.Progress progress, Ready ready) {
        SharedPreferences p = prefs(c);
        useKey(p);
        String user = p.getString("userId", null);
        String[] bad = {"", "", ""};
        if (user == null) return bad;
        Core core = new Core(Core.remember(Core.patient(Core.NET, progress)));
        long now = System.currentTimeMillis();
        try { refreshPlayer(c, core, user, now); } catch (Exception ignored) { } // the saved stats still work
        try { p.edit().putString("goods", core.prices().toString()).putLong("goodsAt", now).apply(); }
        catch (Exception e) { bad[1] = "Could not load prices: " + why(e); }
        try { p.edit().putString("worn", core.worn(user).toString()).apply(); } catch (Exception ignored) { }
        ready.ready();
        List<Core.Battle> battles = null;
        try {
            now = System.currentTimeMillis();
            battles = core.battles(countries(c, core, now), now);
            bad[0] = snipes(p, core, battles, user, now, progress);
        } catch (Exception e) { bad[0] = "Could not load the prizes: " + why(e); }
        ready.ready();
        final long read = now;
        now = System.currentTimeMillis();
        try {
            if (!p.contains("recipes") || now - p.getLong("recipesAt", 0) > 24 * 60 * MIN)
                p.edit().putString("recipes", core.recipes().toString()).putLong("recipesAt", now).apply();
        } catch (Exception e) { bad[1] = "Could not load recipes: " + why(e); }
        try { p.edit().putString("factories", core.factories(user, now).toString()).apply(); }
        catch (Exception e) { bad[2] = "Could not load your factories: " + why(e); }
        ready.ready();
        if (battles != null) synchronized (LOCK) { scan(c, true, core, battles, read); }
        ready.ready();
        if (p.contains("apiKey") && !Core.keyRefused) try { // last, because the list already works without it
            java.util.Set<String> codes = new java.util.TreeSet<String>();
            JSONArray rows = new JSONArray(p.getString("snipes", "[]"));
            for (int i = 0; i < rows.length(); i++) codes.add(rows.getJSONObject(i).getString("i"));
            readSales(p, core, codes);
        } catch (org.json.JSONException ignored) { }
        return bad;
    }

    /** The player's damage in a battle, remembered until they fight again, or for 15 minutes at most. */
    private static Core.Own own(final SharedPreferences p, final Core core, final String user) {
        final Core.Player me = player(p);
        final double fought = me == null ? -1 : me.fought;
        return new Core.Own() { public double damage(String battleId) throws java.io.IOException, org.json.JSONException {
            long now = System.currentTimeMillis();
            JSONObject o = new JSONObject(p.getString("own", "{}"));
            if (!user.equals(o.optString("user")) || o.optDouble("fought", -2) != fought || now - o.optLong("at") > 15 * MIN)
                o = new JSONObject().put("user", user).put("fought", fought).put("at", now).put("b", new JSONObject());
            JSONObject b = o.getJSONObject("b");
            if (b.has(battleId)) return b.getDouble(battleId);
            double v = core.battleDamage(battleId, user);
            b.put(battleId, v);
            p.edit().putString("own", o.toString()).apply();
            return v;
        } };
    }

    /** Prizes in the open battles, saved for the Snipes tab. Returns a problem to show, or "". */
    private static String snipes(final SharedPreferences p, Core core, List<Core.Battle> battles, final String user, long now, final Core.Progress progress) throws Exception {
        int within = p.getInt("filterCloses", 60);
        final int rarity = p.getInt("filterRarity", 2);
        final List<JSONObject> rows = new ArrayList<JSONObject>();
        final java.util.Set<String> seen = new java.util.HashSet<String>();
        final JSONArray before = new JSONArray(p.getString("snipes", "[]"));
        List<Core.Pool> pools = core.pools(battles, user, within == 0 ? 0 : now + within * MIN, rarity, own(p, core, user), new Core.Progress() {
            private long shown = System.currentTimeMillis();
            public void at(int done, int total, Core.Pool pool) {
                try {
                    if (!pool.failed) addRows(rows, pool, user, rarity);
                    seen.add(key(pool));
                    pool.ranking = null; // read and no longer needed
                    if (done < total && System.currentTimeMillis() - shown > 1500) { // show what is ready so far
                        shown = System.currentTimeMillis();
                        save(p, rows, before, seen);
                    }
                } catch (org.json.JSONException ignored) { }
                progress.at(done, total, pool);
            }
            public void waiting(int seconds) { progress.waiting(seconds); }
        });
        int failed = 0;
        for (Core.Pool pool : pools) if (pool.failed) failed++;
        if (!pools.isEmpty() && failed == pools.size()) return "Could not read the prizes. Try again in a minute.";
        save(p, rows, null, null);
        p.edit().putLong("snipesAt", now).putInt("snipesWithin", within).putInt("snipesRarity", rarity).apply();
        return failed == 0 ? "" : failed + " of " + pools.size() + " prize lists could not be read, so some prizes are missing. Tap Refresh to try again.";
    }

    private static String key(Core.Pool pool) { return pool.whole ? "b" + pool.battle.id : "r" + pool.battle.roundId; }

    private static void addRows(List<JSONObject> rows, Core.Pool pool, String user, int rarity) throws org.json.JSONException {
        String held = Core.held(pool.ranking, user);
        if (held != null) rows.add(row(pool, held, 0));
        for (Core.Prize z : Core.prizes(pool.ranking, user, rarity, Long.MAX_VALUE, pool.whole)) rows.add(row(pool, z.code, z.extra));
    }

    /** Saves the rows read so far. Lists not reached yet keep their earlier rows, if any. */
    private static void save(SharedPreferences p, List<JSONObject> rows, JSONArray before, java.util.Set<String> seen) {
        JSONArray out = new JSONArray();
        for (JSONObject o : rows) out.put(o);
        if (before != null) for (int i = 0; i < before.length(); i++) {
            JSONObject o = before.optJSONObject(i);
            if (o != null && o.has("k") && !seen.contains(o.optString("k"))) out.put(o);
        }
        p.edit().putString("snipes", out.toString()).apply();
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

    /** Finds rounds to alert about and fills the Battles tab. battles is null unless a refresh has just read them, at now. */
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
            if (battles == null) battles = core.battles(countries(c, core, now), now);
            int read = p.getInt("snipesWithin", 60), shownRarity = p.getInt("snipesRarity", 2);
            Core.Own own = own(p, core, user);
            JSONObject alerted = new JSONObject(p.getString("alerted", "{}"));
            int minRarity = p.getInt("rarity", 2);
            Core.Player me = player(p);
            boolean fresh = false;
            long max = 0;
            boolean quiet = quiet(p, now);
            JSONArray list = new JSONArray(), old = new JSONArray(p.getString("list", "[]"));
            Map<String, Object> known = new HashMap<String, Object>(); // prizes already read for the same round
            for (int i = 0; i < old.length(); i++) known.put(old.getJSONObject(i).optString("r"), old.getJSONObject(i).opt("p"));
            int found = 0, failed = 0;
            for (Core.Battle b : battles) {
                boolean due = b.closesAt - now <= lead;
                List<Core.Prize> prizes = null;
                boolean done = alerted.has(b.roundId);
                // In a refresh, show the lists it has just read. Read others only when an alert may be due.
                boolean ready = fromUser && (read == 0 || b.closesAt - now <= read * MIN);
                boolean alert = due && on(c) && !done;
                int depth = alert ? minRarity : Math.max(minRarity, shownRarity);
                if ((ready || alert) && System.currentTimeMillis() - started < 40000) {
                    try {
                        if (!fresh) { // stats once per check, and only when a round needs them
                            fresh = true;
                            if (!fromUser) try { me = refreshPlayer(c, core, user, now); }
                            catch (Exception e) { if (me == null || !user.equals(me.id)) { fresh = false; throw e; } }
                            if (me == null) throw new java.io.IOException("Stats not loaded");
                            max = (long) (p.getInt("hits", 5) * me.perHit());
                        }
                        prizes = Core.prizes(core.ranking(b, false, user, depth, own), user, depth, max, false);
                        if (b.battleMayEnd && (alert || read == 0 || b.battleClosesAt - now <= read * MIN))
                            prizes.addAll(Core.prizes(core.ranking(b, true, user, depth, own), user, depth, max, true));
                        if (!alert && depth > minRarity && prizes.isEmpty()) prizes = null; // commoner prizes were not read
                    } catch (Exception e) { failed++; next = Math.min(next, now + 3 * MIN); }
                } else if (due && !done && on(c)) next = Math.min(next, now + 2 * MIN);
                if (due && prizes != null && !done) {
                    if (!prizes.isEmpty() && on(c) && !quiet) { notifyBattle(c, b, prizes, me); found++; }
                    if (on(c)) alerted.put(b.roundId, now);
                }
                if (!due) next = Math.min(next, b.closesAt - lead);
                list.put(new JSONObject().put("t", b.attacker + " vs " + b.defender)
                        .put("s", b.attPoints + " to " + b.defPoints).put("c", b.closesAt).put("l", b.link())
                        .put("r", b.roundId)
                        .put("p", prizes != null ? describe(prizes, me) : known.get(b.roundId) != null ? known.get(b.roundId) : JSONObject.NULL));
            }
            Iterator<String> it = alerted.keys();
            while (it.hasNext()) if (now - alerted.optLong(it.next()) > 24 * 60 * MIN) it.remove();
            status = battles.size() + " battles checked at " + time(now)
                    + (failed > 0 ? ". " + failed + " could not be read, retrying soon" : "")
                    + (found > 0 ? ". " + found + (found == 1 ? " alert sent" : " alerts sent") : "");
            p.edit().putString("alerted", alerted.toString()).putString("list", list.toString()).putLong("last", now).apply();
        } catch (Exception e) {
            next = now + 5 * MIN;
            status = "Check failed at " + time(now) + ": " + (e.getMessage() == null ? "no connection" : e.getMessage());
        }
        p.edit().putString("status", status).apply();
        if (on(c)) schedule(c, Math.max(next, System.currentTimeMillis() + MIN));
    }

    static Core.Player player(SharedPreferences p) { return Core.Player.load(p.getString("player", "")); }

    static Core.Player refreshPlayer(Context c, Core core, String id, long now) throws Exception {
        Core.Player me = core.player(id, now);
        prefs(c).edit().putString("player", me.save().toString()).apply();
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
        ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).cancelAll();
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(alarm(c));
    }
}
