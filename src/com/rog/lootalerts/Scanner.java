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

    /** Gear price the player set for a rarity, or the starting one. */
    static int gearPrice(SharedPreferences p, int rarity) { return p.getInt("gear" + rarity, Core.GEAR_PRICE[rarity]); }

    /** Reads goods prices, and the recipes once a day, for the Economy tab. Returns a problem to show, or "". */
    static String economy(Context c) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis();
        try {
            Core core = new Core(Core.NET);
            if (!p.contains("recipes") || now - p.getLong("recipesAt", 0) > 24 * 60 * MIN)
                p.edit().putString("recipes", core.recipes().toString()).putLong("recipesAt", now).apply();
            p.edit().putString("goods", core.prices().toString()).putLong("goodsAt", now).apply();
            return "";
        } catch (Exception e) {
            return "Could not load prices: " + (e.getMessage() == null ? "no connection" : e.getMessage());
        }
    }

    /** Every prize in every open battle, saved for the Snipes tab. Returns a problem to show, or "". */
    static String snipes(Context c, Core.Progress progress) {
        SharedPreferences p = prefs(c);
        String user = p.getString("userId", null);
        if (user == null) return "";
        try {
            long now = System.currentTimeMillis();
            Core core = new Core(Core.NET);
            int within = p.getInt("filterCloses", 60);
            List<Core.Pool> pools = core.pools(core.battles(countries(c, core, now), now), user, within == 0 ? 0 : now + within * MIN, progress);
            List<JSONObject> rows = new ArrayList<JSONObject>();
            int failed = 0;
            for (Core.Pool pool : pools) {
                if (pool.failed) { failed++; continue; }
                String held = Core.held(pool.ranking, user);
                if (held != null) rows.add(row(pool, held, 0));
                for (Core.Prize z : Core.prizes(pool.ranking, user, 2, Long.MAX_VALUE, pool.whole)) rows.add(row(pool, z.code, z.extra));
            }
            JSONArray out = new JSONArray();
            for (JSONObject o : rows) out.put(o);
            if (!pools.isEmpty() && failed == pools.size()) return "Could not read the prizes. Try again in a minute.";
            p.edit().putString("snipes", out.toString()).putLong("snipesAt", now).putInt("snipesWithin", within).apply();
            return failed == 0 ? "" : failed + " of " + pools.size() + " prize lists could not be read, so some prizes are missing.";
        } catch (Exception e) {
            return "Could not load the prizes: " + (e.getMessage() == null ? "no connection" : e.getMessage());
        }
    }

    private static JSONObject row(Core.Pool pool, String code, long extra) throws org.json.JSONException {
        return new JSONObject().put("i", code).put("d", extra).put("w", pool.whole).put("c", pool.closesAt())
                .put("t", pool.battle.attacker + " vs " + pool.battle.defender).put("l", pool.battle.link());
    }

    /** One full check. Returns a short status line. */
    static String run(Context c, boolean fromUser) {
        PowerManager.WakeLock wl = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lootalerts:scan");
        wl.acquire(90000);
        try {
            synchronized (LOCK) { return scan(c, fromUser); }
        } finally { if (wl.isHeld()) wl.release(); }
    }

    private static String scan(Context c, boolean fromUser) {
        SharedPreferences p = prefs(c);
        String user = p.getString("userId", null);
        if (user == null) {
            p.edit().putString("status", "Enter your name in the game to start.").apply();
            return "";
        }
        long now = System.currentTimeMillis();
        long lead = p.getInt("lead", 20) * MIN;
        long next = now + MAX_GAP;
        String status;
        // Set a fallback first, so one failed or interrupted check never stops the alerts.
        if (on(c)) schedule(c, now + 5 * MIN);
        try {
            Core core = new Core(Core.NET);
            List<Core.Battle> battles = core.battles(countries(c, core, now), now);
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
                boolean look = due || (fromUser && b.closesAt - now <= 60 * MIN);
                List<Core.Prize> prizes = null;
                boolean done = alerted.has(b.roundId);
                if (look && (fromUser || !done) && System.currentTimeMillis() - now < 40000) {
                    try {
                        if (!fresh) { // stats once per check, and only when a round needs them
                            fresh = true;
                            try { me = refreshPlayer(c, core, user, now); }
                            catch (Exception e) { if (me == null || !user.equals(me.id)) { fresh = false; throw e; } }
                            max = (long) (p.getInt("hits", 5) * me.perHit());
                        }
                        prizes = Core.prizes(core.ranking("roundId", b.roundId, user, 5), user, minRarity, max, false);
                        if (b.battleMayEnd)
                            prizes.addAll(Core.prizes(core.ranking("battleId", b.id, user, 5), user, minRarity, max, true));
                    } catch (Exception e) { failed++; next = Math.min(next, now + 3 * MIN); }
                } else if (due && !done) next = Math.min(next, now + 2 * MIN);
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
            if (fromUser && !fresh) try { refreshPlayer(c, core, user, now); } catch (Exception ignored) { }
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
        if (on(c)) schedule(c, Math.max(next, now + MIN));
        return status;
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
