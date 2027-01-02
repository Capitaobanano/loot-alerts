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
    static final String CHANNEL = "closing", OTHER = "other";
    static final long MIN = 60000L;
    static final long MAX_GAP = 30 * MIN;
    private static final Object LOCK = new Object();

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("loot", Context.MODE_PRIVATE); }
    static boolean on(Context c) { return prefs(c).getBoolean("on", true); }

    static void useKey(SharedPreferences p) {
        String k = p.getString("apiKey", null);
        if (k == null ? Core.apiKey != null : !k.equals(Core.apiKey)) { Core.apiKey = k; Core.keyRefused = false; }
    }

    /** The saved sales, read from text only when they changed. Never change what this returns. */
    private static final class Read { final String text; final JSONObject json; Read(String t, JSONObject j) { text = t; json = j; } }
    private static volatile Read salesRead;
    static JSONObject sale(SharedPreferences p, String code) {
        JSONObject one = sales(p).optJSONObject(code);
        return one == null || System.currentTimeMillis() - one.optLong("at") > 7L * 24 * 60 * MIN ? null : one;
    }
    /** All of them, by piece. Empty without a key. */
    static JSONObject sales(SharedPreferences p) {
        if (!p.contains("apiKey")) return new JSONObject();
        String text = p.getString("sales", "{}");
        Read r = salesRead;
        if (r == null || !r.text.equals(text)) {
            try { r = new Read(text, new JSONObject(text)); } catch (org.json.JSONException e) { return new JSONObject(); }
            salesRead = r;
        }
        return r.json;
    }

    /** Sales a day of a piece of gear, or -1 if not read. */
    static double salesPerDay(SharedPreferences p, String code) { JSONObject one = sale(p, code); return one == null ? -1 : one.optDouble("d", -1); }

    /** Recent sale price of a piece of gear when new, or 0 if there is none from the last week. */
    static double salePrice(SharedPreferences p, String code) { JSONObject one = sale(p, code); return one == null ? 0 : one.optDouble("v", 0); }

    /** Sale price of a used piece: {price or 0 if unknown, 1 if it comes from real sales in much the same condition}. */
    static double[] usedPrice(SharedPreferences p, String code, double condition, double scrap) {
        JSONObject one = sale(p, code);
        double v = one == null ? 0 : Core.priceAt(one.optJSONArray("p"), condition);
        if (v > 0) return new double[]{v, 1};
        double fresh = salePrice(p, code);
        return new double[]{Core.usedPrice(Core.rarity(code), condition, fresh > 0 ? fresh : gearPrice(p, Core.rarity(code)), scrap), 0};
    }

    /** Sales of new pieces with the same or similar stats, or null if there are too few or the stats are not known. */
    static Core.Market market(SharedPreferences p, JSONObject piece) {
        JSONObject one = sale(p, piece.optString("i"));
        return one == null ? null : Core.market(one.optJSONArray("p"), piece.optJSONArray("st"));
    }
    /** What a piece the player has is worth when new, by its stats if possible. */
    static Core.Priced priced(final SharedPreferences p) { return new Core.Priced() { public double of(JSONObject piece) {
        Core.Market m = market(p, piece);
        return m != null ? m.price : worth(p, piece.optString("i"));
    } }; }

    /** What a new piece is worth. A prize with no known price is ranked as at least the rarity below it. */
    static double worth(SharedPreferences p, String code) {
        double sold = salePrice(p, code);
        if (sold > 0) return sold;
        double v = 0;
        for (int k = Core.rarity(code); k >= 2 && v == 0; k--) v = gearPrice(p, k);
        return v;
    }
    static Core.Worth worths(final SharedPreferences p) { return new Core.Worth() { public double of(String code) { return worth(p, code); } }; }

    static JSONObject json(SharedPreferences p, String key) {
        try { return new JSONObject(p.getString(key, "{}")); } catch (org.json.JSONException e) { return new JSONObject(); }
    }
    static JSONArray list(SharedPreferences p, String key) {
        try { return new JSONArray(p.getString(key, "[]")); } catch (org.json.JSONException e) { return new JSONArray(); }
    }
    static double price(SharedPreferences p, String code) { return json(p, "goods").optDouble(code, 0); }
    /** What scraps sell for at once: the best buy order, or the listing price if there is no recent one. */
    static double scrapNow(SharedPreferences p) {
        double bid = p.getFloat("scrapBid", 0), price = price(p, "scraps");
        return bid > 0 && (price <= 0 || Math.abs(bid / price - 1) < 0.2) ? bid : price;
    }
    /** Coins one hit costs now, in ammo and wear. */
    static double hitCost(SharedPreferences p, Core.Player me) { return Core.hitCost(json(p, "worn"), json(p, "goods"), me.dodge, worths(p)); }

    /** Gear price the player set for a rarity, or the market's. Older versions kept whole numbers. */
    static double gearPrice(SharedPreferences p, int rarity) { return gearPriceSet(p, rarity) ? setPrice(p, rarity) : marketPrice(p, rarity); }
    static boolean gearPriceSet(SharedPreferences p, int rarity) { return p.contains("gearPrice" + rarity) || p.getInt("gear" + rarity, 0) > 0; }
    /** The price as it was typed. Saved as a float, so it is rounded back to the market's three decimals. */
    static double setPrice(SharedPreferences p, int rarity) { return p.contains("gearPrice" + rarity) ? Math.round(p.getFloat("gearPrice" + rarity, 0) * 1000.0) / 1000.0 : p.getInt("gear" + rarity, 0); }
    /** The average of what the pieces of a rarity last sold for, or without an API key a usual price, and never less than its scraps. */
    static double marketPrice(SharedPreferences p, int rarity) {
        double sum = 0; int n = 0;
        for (String code : Core.pieces(rarity)) { double v = salePrice(p, code); if (v > 0) { sum += v; n++; } }
        return n > 0 ? sum / n : Math.max(Core.GEAR_PRICE[rarity], Core.SCRAPS[rarity] * scrapNow(p));
    }

    // ---- loading in the background ----
    static final int LOAD_OFF = 0, LOAD_WIFI = 1, LOAD_ANY = 2;
    static int loading(SharedPreferences p) { return p.getInt("load", LOAD_WIFI); }

    static final int LOAD_JOB = 2, FINISH_JOB = 3;

    /** Asks Android to run the background load about every 15 minutes, also after a restart. */
    static void planLoads(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        SharedPreferences p = prefs(c);
        int how = loading(p);
        if (how == LOAD_OFF) { js.cancel(LOAD_JOB); js.cancel(FINISH_JOB); p.edit().remove("planned").apply(); return; }
        boolean there = false;
        for (JobInfo j : js.getAllPendingJobs()) there |= j.getId() == LOAD_JOB;
        if (there && p.getInt("planned", -1) == how) return; // asking again would restart the 15 minutes
        js.schedule(new JobInfo.Builder(LOAD_JOB, new ComponentName(c, LoadJob.class)).setPeriodic(15 * MIN).setPersisted(true)
                .setRequiredNetworkType(how == LOAD_WIFI ? JobInfo.NETWORK_TYPE_UNMETERED : JobInfo.NETWORK_TYPE_ANY).build());
        p.edit().putInt("planned", how).apply();
    }

    /** Asks Android to finish what the worker was doing when the app was left. */
    static void finishLater(Context c) {
        int how = loading(prefs(c));
        if (how == LOAD_OFF) return;
        ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).schedule(new JobInfo.Builder(FINISH_JOB, new ComponentName(c, LoadJob.class))
                .setRequiredNetworkType(how == LOAD_WIFI ? JobInfo.NETWORK_TYPE_UNMETERED : JobInfo.NETWORK_TYPE_ANY).build());
    }

    /** The open battles, for the Battles tab. */
    static void saveBattles(SharedPreferences p, List<Core.Battle> battles, long now) throws org.json.JSONException {
        JSONArray list = new JSONArray();
        for (Core.Battle b : battles)
            list.put(new JSONObject().put("t", b.attacker + " vs " + b.defender).put("s", b.attPoints + " to " + b.defPoints)
                    .put("c", b.closesAt).put("l", b.link()).put("r", b.roundId).put("b", b.id).put("x", b.attCountry).put("y", b.defCountry)
                    .putOpt("w", b.bounty[0] >= 1 || b.bounty[2] >= 1 ? new JSONArray().put(b.bounty[0]).put(b.bounty[1]).put(b.bounty[2]).put(b.bounty[3]) : null));
        p.edit().putString("list", list.toString()).putLong("last", now).apply();
    }

    /** The player's country, its alliance and its defensive pacts, or null while they are not known. */
    static java.util.Set<String> friends(SharedPreferences p) {
        JSONObject t = json(p, "ties");
        if (t.optString("c").isEmpty()) return null;
        java.util.Set<String> out = new java.util.HashSet<String>();
        out.add(t.optString("c"));
        for (String k : new String[]{"mates", "pacts"}) { JSONArray a = t.optJSONArray(k); for (int i = 0; a != null && i < a.length(); i++) out.add(a.optString(i)); }
        return out;
    }

    // ---- what is within a few hits ----
    /** The most hits a prize may need to be worth reading, showing or an alert. */
    static int few(SharedPreferences p) { return p.getInt("hits", 3); }
    /** The most damage that is in one battle, on the better side. */
    static long reach(SharedPreferences p, Bonus.Field field, String link) { return field == null ? Long.MAX_VALUE : (long) Math.ceil(few(p) * field.at(link).perHit()); }
    /** Reads one prize list as far as it matters, from where the last reading found the prizes in reach. */
    static List<Core.Entry> list(Core core, SharedPreferences p, Core.Battle b, boolean whole, String user, int rarity, Core.Own own, Bonus.Field field) throws java.io.IOException, org.json.JSONException {
        JSONObject marks = json(p, "marks");
        List<Core.Entry> l = core.ranking(b, whole, user, rarity, own, reach(p, field, b.link()), marks);
        synchronized (MARKS) { // another check may have read other lists meanwhile
            String k = whole ? "b" + b.id : "r" + b.roundId;
            JSONObject all = json(p, "marks");
            if (marks.has(k)) all.put(k, marks.get(k)); else all.remove(k);
            p.edit().putString("marks", all.toString()).apply();
        }
        return l;
    }
    static final Object MARKS = new Object();

    // ---- battle bonuses ----
    /** What the player's unit gives in every battle, in percent. */
    static double unitBonus(SharedPreferences p) { return json(p, "unit").optDouble("hq", 0); }
    static Core.Player usual(SharedPreferences p, Core.Player me) { return me == null ? null : me.with(unitBonus(p)); }
    static Bonus.Field field(SharedPreferences p, Core.Player me) { return me == null ? null : new Bonus.Field(me, json(p, "bonus"), unitBonus(p)); }
    private static boolean named(JSONArray ids, String id) { for (int i = 0; !id.isEmpty() && ids != null && i < ids.length(); i++) if (id.equals(ids.optString(i))) return true; return false; }

    /** Reads what the bonuses are made of, each thing when it is due. What fails keeps its last reading. */
    static void readBonuses(SharedPreferences p, Core core, List<Core.Battle> battles, Core.Player me, long now) throws Exception {
        if (me == null) return;
        Exception bad = null;
        if (!json(p, "unit").optString("id").equals(me.unit) || now - p.getLong("unitAt", 0) > 180 * MIN) try {
            p.edit().putString("unit", Bonus.unit(me.unit, me.unit.isEmpty() ? null : core.unit(me.unit)).toString()).putLong("unitAt", now).apply();
        } catch (Exception e) { bad = e; }
        if (!json(p, "ties").optString("c").equals(me.country) || now - p.getLong("tiesAt", 0) > 12 * 60 * MIN) try {
            p.edit().putString("ties", Bonus.ties(core.lands(), me.country).toString()).putLong("tiesAt", now).apply();
        } catch (Exception e) { bad = e; }
        if (now - p.getLong("placesAt", 0) > 180 * MIN) try {
            p.edit().putString("places", Bonus.places(core.regions()).toString()).putLong("placesAt", now).apply();
        } catch (Exception e) { bad = e; }
        JSONObject old = json(p, "orders"), orders = new JSONObject();
        for (Core.Battle b : battles) for (int s = 0; s < 2; s++) {
            if (!named(b.orders[2 * s], me.country) && !named(b.orders[2 * s + 1], me.unit)) continue;
            String k = b.id + (s == 0 ? "a" : "d");
            JSONArray was = old.optJSONArray(k);
            if (was == null || now - was.optLong(2) > 60 * MIN) try {
                int[] v = core.orders(b.id, s == 0, me.country, me.unit);
                was = new JSONArray().put(v[0]).put(v[1]).put(now);
            } catch (Exception e) { bad = e; }
            if (was != null) orders.put(k, was);
        }
        p.edit().putString("orders", orders.toString()).apply();
        addBonuses(p, battles, me);
        if (bad != null) throw bad;
    }
    /** Adds up the bonuses from what is saved: {battle: [for the attacker, for the defender]}. */
    static void addBonuses(SharedPreferences p, List<Core.Battle> battles, Core.Player me) throws org.json.JSONException {
        if (me == null || !p.contains("ties") || !p.contains("unit")) return;
        JSONObject ties = json(p, "ties"), unit = json(p, "unit"), places = json(p, "places"), orders = json(p, "orders"), out = new JSONObject();
        for (Core.Battle b : battles) {
            JSONArray two = new JSONArray();
            for (int s = 0; s < 2; s++) {
                JSONArray o = orders.optJSONArray(b.id + (s == 0 ? "a" : "d")); // an order whose level is not read yet counts as a medium one
                int land = named(b.orders[2 * s], me.country) ? o == null ? 10 : o.optInt(0) : 0, mu = named(b.orders[2 * s + 1], me.unit) ? o == null ? 10 : o.optInt(1) : 0;
                two.put(Bonus.of(b, s == 0, ties, unit, places, land, mu));
            }
            out.put(b.id, two);
        }
        p.edit().putString("bonus", out.toString()).apply();
    }

    /** The player's damage in a battle, remembered until they fight again, or for an hour at most. */
    static Core.Own own(final Context c, final Core core, final String user) {
        final SharedPreferences p = prefs(c);
        final double fought = fought(p);
        return new Core.Own() { public double damage(String battleId) throws java.io.IOException, org.json.JSONException {
            synchronized (OWN) {
                long now = System.currentTimeMillis();
                JSONObject o = json(p, "own");
                if (!user.equals(o.optString("user")) || o.optDouble("fought", -2) != fought || now - o.optLong("at") > 60 * MIN)
                    o = new JSONObject().put("user", user).put("fought", fought).put("at", now).put("b", new JSONObject());
                JSONObject b = o.getJSONObject("b");
                if (b.has(battleId)) return b.getDouble(battleId);
                JSONObject f = core.fight(battleId, user);
                double v = f.getDouble("dmg");
                b.put(battleId, v);
                p.edit().putString("own", o.toString()).apply();
                if (v > 0) noteFight(c, user, battleId, f);
                return v;
            }
        } };
    }
    private static final Object OWN = new Object();
    static double fought(SharedPreferences p) { Core.Player me = player(p); return me == null ? -1 : me.fought; }

    // ---- profit log ----
    /** What the player did and has, kept apart from the settings: "fights:", "items:", "gone:" and "past:", each with the player's id. */
    static SharedPreferences log(Context c) { return c.getSharedPreferences("log", Context.MODE_PRIVATE); }
    static final Object LOG = new Object();

    static void noteFight(Context c, String user, String battleId, JSONObject read) throws org.json.JSONException {
        SharedPreferences p = prefs(c), g = log(c);
        Core.Player me = player(p);
        if (me == null) return;
        long now = System.currentTimeMillis();
        synchronized (LOG) {
            JSONObject all = json(g, "fights:" + user), before = all.optJSONObject(battleId);
            JSONObject o = Core.addFight(before, read, hitCost(p, me), me.healthPerHit(), now);
            if (before != null && before.has("ended")) o.put("ended", before.getLong("ended"));
            if (o.optString("t").isEmpty()) {
                JSONArray open = list(p, "list");
                for (int i = 0; i < open.length(); i++) if (battleId.equals(open.getJSONObject(i).optString("b"))) o.put("t", open.getJSONObject(i).getString("t"));
            }
            JSONArray running = list(p, "list"); // hits in a battle read only after it ended may be from another build
            for (int i = 0; i < running.length(); i++) if (battleId.equals(running.getJSONObject(i).optString("b"))) Core.predict(o, before, field(p, me).at(running.getJSONObject(i).optString("l")).perHit());
            all.put(battleId, o);
            while (all.length() > 400) { // the oldest go first
                String old = null; long t = Long.MAX_VALUE;
                Iterator<String> it = all.keys();
                while (it.hasNext()) { String k = it.next(); long at = all.getJSONObject(k).optLong("at"); if (at < t) { t = at; old = k; } }
                all.remove(old);
            }
            g.edit().putString("fights:" + user, all.toString()).apply();
        }
    }

    /** Keeps in the log what the app last showed about a list of prizes: the piece held and how safe it looked, or null if none. */
    private static void expect(Context c, String user, String battleId, String k, String code, int risk) throws org.json.JSONException {
        synchronized (LOG) {
            JSONObject all = json(log(c), "fights:" + user), o = all.optJSONObject(battleId);
            if (o == null) return;
            JSONObject pr = o.has("pr") ? o.getJSONObject("pr") : new JSONObject(), was = pr.optJSONObject(k);
            if (code == null ? was == null : was != null && was.optString("i").equals(code) && was.optInt("r") == risk) return;
            if (code == null) pr.remove(k); else pr.put(k, new JSONObject().put("i", code).put("r", risk));
            o.put("pr", pr);
            log(c).edit().putString("fights:" + user, all.toString()).apply();
        }
    }

    /** Reads again the battles the player fought in: now and then while they run, and twice after they end, because prizes come then. */
    static void followFights(Context c, Core core, String user, List<Core.Battle> battles, long now) throws Exception {
        java.util.Set<String> open = new java.util.HashSet<String>();
        for (Core.Battle b : battles) open.add(b.id);
        JSONObject all = json(log(c), "fights:" + user);
        Iterator<String> it = all.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject o = all.getJSONObject(id);
            boolean bare = false; // read before the app kept stats
            JSONArray loot = o.optJSONArray("loot");
            for (int i = 0; loot != null && i < loot.length(); i++) bare |= !loot.getJSONObject(i).has("st");
            if (o.optBoolean("done") && !bare) continue;
            boolean ended = !open.contains(id);
            if (!ended && now - o.optLong("read") < 60 * MIN) continue;
            if (ended && o.has("ended") && now - o.getLong("ended") < 2 * MIN) continue;
            JSONObject f = core.fight(id, user);
            if (f.getDouble("dmg") <= 0) continue;
            noteFight(c, user, id, f);
            if (ended) synchronized (LOG) {
                JSONObject a = json(log(c), "fights:" + user);
                if (o.has("ended")) a.getJSONObject(id).put("done", true); else a.getJSONObject(id).put("ended", now);
                log(c).edit().putString("fights:" + user, a.toString()).apply();
            }
        }
    }

    // ---- the player's gear ----
    /**
     * Every piece the app knows of: {k: key, i: code, s: condition, from}. from is "worn", "added" by hand, "past" for
     * the records an API key opens, or "loot" for battle prizes when there is no key.
     */
    static List<JSONObject> gear(Context c) {
        SharedPreferences p = prefs(c), g = log(c);
        String user = p.getString("userId", "");
        List<JSONObject> out = new ArrayList<JSONObject>(), found = new ArrayList<JSONObject>();
        try {
            JSONObject worn = json(p, "worn"), gone = json(g, "gone:" + user);
            JSONObject past = json(g, "past:" + user);
            boolean full = p.contains("apiKey") && past.has("items");
            if (full) { JSONArray a = past.getJSONArray("items"); for (int i = 0; i < a.length(); i++) found.add(a.getJSONObject(i).put("from", "past")); }
            else {
                JSONObject fights = json(g, "fights:" + user);
                Iterator<String> it = fights.keys();
                while (it.hasNext()) {
                    JSONArray a = fights.getJSONObject(it.next()).optJSONArray("loot");
                    for (int i = 0; a != null && i < a.length(); i++) { JSONObject o = a.getJSONObject(i); found.add(o.put("k", o.getString("id")).put("from", "loot")); }
                }
            }
            for (String slot : new String[]{"weapon", "helmet", "chest", "gloves", "pants", "boots"}) {
                JSONObject o = worn.optJSONObject(slot);
                if (o == null || !Core.isGear(o.optString("code"))) continue;
                JSONObject w = new JSONObject().put("id", o.optString("_id")).put("k", "worn " + slot).put("i", o.getString("code")).put("s", Core.condition(o)).put("from", "worn");
                out.add(w);
                if (full) Core.take(found, w); // the records list worn gear too
                else for (Iterator<JSONObject> f = found.iterator(); f.hasNext();) if (w.getString("id").equals(f.next().optString("id"))) f.remove();
            }
            JSONArray mine = list(g, "items:" + user);
            for (int i = mine.length() - 1; i >= 0; i--) out.add(mine.getJSONObject(i).put("from", "added"));
            for (JSONObject o : found) if (!gone.has(o.getString("k"))) out.add(o);
        } catch (org.json.JSONException ignored) { }
        return out;
    }
    static void addGear(Context c, String code, int condition, JSONArray stats) {
        String key = "items:" + prefs(c).getString("userId", "");
        synchronized (LOG) { try {
            JSONArray a = list(log(c), key);
            a.put(new JSONObject().put("k", "m" + System.currentTimeMillis() + "/" + a.length()).put("i", code).put("s", condition).put("st", stats));
            log(c).edit().putString(key, a.toString()).apply();
        } catch (org.json.JSONException ignored) { } }
    }
    /** Takes a piece off the list. Found pieces are remembered as gone, so they do not come back. */
    static void dropGear(Context c, JSONObject item) {
        String user = prefs(c).getString("userId", "");
        synchronized (LOG) { try {
            if (item.optString("from").equals("added")) {
                JSONArray a = list(log(c), "items:" + user), left = new JSONArray();
                for (int i = 0; i < a.length(); i++) if (!a.getJSONObject(i).getString("k").equals(item.getString("k"))) left.put(a.getJSONObject(i));
                log(c).edit().putString("items:" + user, left.toString()).apply();
            } else log(c).edit().putString("gone:" + user, json(log(c), "gone:" + user).put(item.getString("k"), 1).toString()).apply();
        } catch (org.json.JSONException ignored) { } }
    }

    /** Portuguese or English: what was chosen in Settings, or else the phone's own language. */
    static void language(SharedPreferences p) { Lang.pt = p.getInt("language", "pt".equals(java.util.Locale.getDefault().getLanguage()) ? 1 : 0) == 1; }

    /** Follows another player from now on. What was read for the last one goes. */
    static void become(SharedPreferences p, String id, String name) {
        p.edit().putString("userId", id).putString("name", name)
                .remove("player").remove("alerted").remove("looked").remove("list").remove("snipes").remove("reads").remove("snipesAt").remove("factories").remove("factoriesAt").remove("own")
                .remove("holds").remove("watched").remove("toldFull").remove("worn").remove("wornAt").remove("pools").putBoolean("pastWanted", true).apply();
    }

    // ---- weekly league ----
    /** {week, rivals: [{id, name}], ask: [names to look up], lost: [names not found], data: {id: {p, week, at, r: readings, gear}}}. A new week starts empty, because the groups change. */
    static JSONObject league(Context c) {
        JSONObject o = json(log(c), "league:" + prefs(c).getString("userId", ""));
        return o.optLong("week") == Core.weekStart(System.currentTimeMillis()) ? o : new JSONObject();
    }
    static void saveLeague(Context c, JSONObject o) throws org.json.JSONException {
        log(c).edit().putString("league:" + prefs(c).getString("userId", ""), o.put("week", Core.weekStart(System.currentTimeMillis())).toString()).apply();
    }
    static void leagueNames(Context c, List<String> names) {
        synchronized (LOG) { try {
            JSONObject o = league(c);
            JSONArray keep = new JSONArray(), ask = new JSONArray(), was = o.optJSONArray("rivals");
            for (String n : names) {
                boolean known = false;
                for (int i = 0; was != null && i < was.length() && !known; i++) if (was.getJSONObject(i).getString("name").equalsIgnoreCase(n)) { keep.put(was.getJSONObject(i)); known = true; }
                if (!known) ask.put(n);
            }
            o.remove("lost");
            saveLeague(c, o.put("rivals", keep).put("ask", ask));
        } catch (org.json.JSONException ignored) { } }
    }

    /** The group as far as it is known, best first, with the player in it. */
    static List<Core.Rival> group(Context c, Core.Player me, long now) {
        List<Core.Rival> out = new ArrayList<Core.Rival>();
        JSONObject o = league(c), data = o.optJSONObject("data");
        JSONArray rivals = o.optJSONArray("rivals");
        Core.Rival m = new Core.Rival();
        m.me = true; m.id = me.id; m.name = me.name; m.p = me; m.week = me.week; m.at = me.at;
        JSONObject mine = data == null ? null : data.optJSONObject(me.id);
        m.pace = Core.pace(mine == null ? null : mine.optJSONArray("r"), m.week, now, me.created);
        out.add(m);
        for (int i = 0; rivals != null && i < rivals.length(); i++) {
            JSONObject one = rivals.optJSONObject(i), d = data == null ? null : data.optJSONObject(one.optString("id"));
            if (d == null || one.optString("id").equals(me.id)) continue;
            Core.Rival r = new Core.Rival();
            r.id = one.optString("id"); r.name = one.optString("name"); r.week = d.optDouble("week", 0); r.at = d.optLong("at");
            r.p = d.optJSONObject("p") == null ? null : Core.Player.load(d.optJSONObject("p").toString());
            r.gear = d.optJSONObject("gear");
            r.pace = Core.pace(d.optJSONArray("r"), r.week, now, r.p == null ? 0 : r.p.created);
            out.add(r);
        }
        Core.rank(out);
        return out;
    }

    /** Tells once when the player drops a paying place, and once for each player who is on pace to pass. */
    static void leagueAlerts(Context c, long now) throws org.json.JSONException {
        SharedPreferences p = prefs(c);
        Core.Player me = player(p);
        if (me == null || !p.getBoolean("league", true) || quiet(p, now)) return;
        List<Core.Rival> group = group(c, me, now);
        if (group.size() < 2) return;
        long end = Core.weekStart(now) + 7 * Core.DAY;
        int place = Core.place(group);
        Core.Rival mine = null;
        for (Core.Rival r : group) if (r.me) mine = r;
        synchronized (LOG) {
            JSONObject o = league(c), told = o.optJSONObject("told") == null ? new JSONObject() : o.getJSONObject("told");
            int before = told.optInt("place", 0), size = told.optInt("size", 0);
            if (before > 0 && size == group.size() && place > before && before <= 8)
                show(c, CHANNEL, 31, "You dropped to place " + place + " in the league", "To be " + before + (before == 1 ? "st" : before == 2 ? "nd" : before == 3 ? "rd" : "th") + " again: " + me.needText(Core.forPlace(group, before, Core.NOW, now, end)) + ".", healthText(me, now), null, 12 * 60 * MIN);
            else if (place <= 8 && mine.week > 0) for (Core.Rival r : group) {
                if (r.me || told.has(r.id) || Core.threat(mine, r, now, end) != Core.DANGER) continue;
                told.put(r.id, 1);
                show(c, CHANNEL, 32, r.name + " may pass you in the league", "At both paces, " + day(Core.meet(mine, r, now, end)) + ".", "They are " + Core.need(Math.round(mine.week - r.week)) + " damage behind your place " + place + ".", null, 12 * 60 * MIN);
                break; // one at a time
            }
            saveLeague(c, o.put("told", told.put("place", place).put("size", group.size())));
        }
    }
    static String day(long t) { return new java.text.SimpleDateFormat("EEEE", Lang.locale()).format(new java.util.Date(t)) + " at about " + time(t); }

    // ---- prizes the player holds ----
    static final Object HOLDS = new Object();
    static String key(Core.Pool pool) { return pool.whole ? "b" + pool.battle.id : "r" + pool.battle.roundId; }

    /** Notes the prize held in a list that was just read down to a rarity, and says so if a better one was lost. */
    static void seen(Context c, Core.Pool pool, String user, int depth, Core.Own own) throws org.json.JSONException {
        SharedPreferences p = prefs(c);
        for (Core.Entry e : pool.ranking) if (e.user.equals(user)) { // puts the battle in the profit log
            try { own.damage(pool.battle.id); } catch (java.io.IOException ignored) { } // the next reading will do it
            break;
        }
        String k = key(pool), code = Core.held(pool.ranking, user);
        long now = System.currentTimeMillis(), closes = pool.closesAt();
        synchronized (HOLDS) {
            JSONObject all = json(p, "holds"), old = all.optJSONObject(k);
            boolean gone = old != null && old.optBoolean("gone"); // lost before, and kept on the screen until the list closes
            int before = old == null || gone ? 0 : Core.rarity(old.optString("i")), held = Core.rarity(code);
            if (gone && held == 0) { // what it takes to win it back changes
                if (depth > Core.rarity(old.optString("i"))) return;
                old.put("back", back(pool, user, Core.rarity(old.optString("i")))).put("at", now);
                p.edit().putString("holds", all.toString()).apply();
                return;
            }
            if (held == 0 && before == 0) return;
            if (held < before && depth > before) return; // not read far enough down to be sure
            Core.Player me = player(p);
            if (me != null) me = field(p, me).at(pool.battle.link());
            if (held > 0) {
                JSONObject g = depth <= held ? Core.guard(pool.ranking, user, now, closes, me == null ? 0 : 3 * me.perHit(), gone ? null : old)
                        : before == held ? new JSONObject(old.toString()) : new JSONObject(); // not read far enough down
                for (Core.Entry e : pool.ranking) if (e.user.equals(user)) g.put("mine", e.value);
                g.put("i", code).put("at", now).put("w", pool.whole).put("t", pool.battle.attacker + " vs " + pool.battle.defender).put("l", pool.battle.link());
                boolean told = before == held && old.optBoolean("told") && g.optInt("risk") != Core.SAFE;
                boolean there = told && visible(c, ("slip" + k).hashCode());
                if (g.optInt("risk") == Core.DANGER && (!told && held >= before && !quiet(p, now) || there) && me != null && p.getBoolean("slip", true) && closes > now) {
                    told = true;
                    post(c, CHANNEL, ("slip" + k).hashCode(), "Your " + Core.RARITY[held] + " " + Core.itemName(code) + " is in danger",
                            "At this pace you lose it at about " + time(g.optLong("lost")) + ".",
                            pool.battle.attacker + " vs " + pool.battle.defender + (pool.whole ? ", whole battle" : ", this round") + ", closes " + time(closes) + " at the earliest\n"
                            + safer(g, me) + "\n" + healthText(me, closes), pool.battle.link(), Math.max(MIN, closes - now + 5 * MIN), there);
                }
                if (held < before) g.put("was", old.optString("i")).put("wasAt", now);
                else if (!gone && old != null && held < Core.rarity(old.optString("was"))) g.put("was", old.optString("was")).put("wasAt", old.optLong("wasAt"));
                else { g.remove("was"); g.remove("wasAt"); }
                all.put(k, g.put("told", told));
                expect(c, user, pool.battle.id, k, code, g.optInt("risk"));
            } else {
                all.put(k, new JSONObject().put("gone", true).put("mine", old.optDouble("mine", 0)).put("i", old.optString("i")).put("at", now).put("lostAt", now).put("back", back(pool, user, before))
                        .put("w", pool.whole).put("t", pool.battle.attacker + " vs " + pool.battle.defender).put("l", pool.battle.link()));
                expect(c, user, pool.battle.id, k, null, 0);
            }
            p.edit().putString("holds", all.toString()).apply();
            if (held >= before || me == null || !p.getBoolean("slip", true) || closes < now || quiet(p, now)) return;
            Core.Prize back = null;
            for (Core.Prize z : Core.prizes(pool.ranking, user, before, Long.MAX_VALUE, pool.whole)) if (back == null || z.extra < back.extra) back = z;
            String lost = Core.RARITY[before] + " " + Core.itemName(old.optString("i"));
            show(c, CHANNEL, ("slip" + k).hashCode(), "You lost the " + lost, back == null ? "No prize that good is left in reach." : back.label() + " again: " + me.needText(back.extra) + ".",
                    pool.battle.attacker + " vs " + pool.battle.defender + (pool.whole ? ", whole battle" : ", this round") + ", closes " + time(closes) + " at the earliest\n" + healthText(me, closes),
                    pool.battle.link(), Math.max(MIN, closes - now + 5 * MIN));
        }
    }

    /** Damage that wins a prize at least that rare again, or 0 if the list shows none in reach. */
    private static long back(Core.Pool pool, String user, int rarity) {
        long least = 0;
        for (Core.Prize z : Core.prizes(pool.ranking, user, rarity, Long.MAX_VALUE, pool.whole)) if (z.extra > 0 && (least == 0 || z.extra < least)) least = z.extra;
        return least;
    }

    /** The saved prizes and those lost, for the lists on the screen and the plan. */
    static JSONArray prizes(SharedPreferences p) {
        try { return Core.withLost(list(p, "snipes"), json(p, "holds"), list(p, "pools")); } catch (org.json.JSONException e) { return new JSONArray(); }
    }

    /** What it takes to be safer, or how things stand if the player is first. */
    static String safer(JSONObject g, Core.Player me) {
        int n = g.optInt("upN");
        return n == 0 ? "You are first." : me.needText(g.optLong("up")) + " would move you up " + n + (n == 1 ? " place." : " places.");
    }

    /** Checks held prizes in battles closing within the hour, and battles the player has just fought in. Returns when to look again. */
    private static long watch(Context c, Core core, List<Core.Battle> battles, String user, long now, long until) throws Exception {
        SharedPreferences p = prefs(c);
        long next = Long.MAX_VALUE;
        double fought = fought(p);
        boolean fresh = fought >= 0 && (long) fought != p.getLong("watched", -1);
        Core.Own own = own(c, core, user);
        JSONObject holds = json(p, "holds"), kept = new JSONObject();
        boolean all = true;
        Bonus.Field field = field(p, player(p));
        for (Core.Pool pool : Core.pools(battles, 0)) {
            String k = key(pool);
            JSONObject h = holds.optJSONObject(k);
            long left = pool.closesAt() - now;
            if (h != null) kept.put(k, h);
            boolean bare = h != null && !h.has("cush") && !h.optBoolean("gone"); // never read far enough down to say how safe it is
            if (left > 60 * MIN && !bare) { if (h != null) next = Math.min(next, pool.closesAt() - 60 * MIN); continue; }
            boolean look = bare || h != null && now - h.optLong("at") >= Core.watchEvery(left) - 20000;
            if (System.currentTimeMillis() > until) { all = false; if (h != null) next = Math.min(next, now + MIN); continue; }
            if (h == null && fresh) look = own.damage(pool.battle.id) > 0;
            if (look) {
                int depth = h == null ? 2 : Core.rarity(h.optString("i"));
                pool.ranking = list(core, p, pool.battle, pool.whole, user, depth, own, field);
                seen(c, pool, user, depth, own);
                pool.ranking = null;
            }
            if (h != null || look) next = Math.min(next, now + Core.watchEvery(left));
        }
        synchronized (HOLDS) { // forget closed lists
            JSONObject o = json(p, "holds"), out = new JSONObject();
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); if (kept.has(k) || o.getJSONObject(k).optLong("at") >= now) out.put(k, o.get(k)); }
            p.edit().putString("holds", out.toString()).apply();
        }
        if (fresh && all) p.edit().putLong("watched", (long) fought).apply();
        return next;
    }

    // ---- bars, storage and prices ----
    /** Tells once when a bar is about to fill or a factory's storage is. Returns when to look again. */
    private static long fullSoon(Context c, Core core, String user, long now) throws Exception {
        SharedPreferences p = prefs(c);
        long next = Long.MAX_VALUE;
        JSONObject told = json(p, "toldFull");
        boolean quiet = quiet(p, now);
        Core.Player me = player(p);
        if (p.getBoolean("barsFull", true) && me != null) {
            String title = "", more = "";
            boolean full = true;
            for (int i = 0; i < Core.BARS.length; i++) {
                if (me.bars[i] == null) continue;
                long at = me.fullAt(i);
                if (at - now > 30 * MIN) { told.remove("bar" + i); next = Math.min(next, at - 30 * MIN + 5000); continue; }
                if (quiet || told.has("bar" + i)) continue;
                told.put("bar" + i, 1);
                full &= at <= now;
                title += (title.isEmpty() ? "" : " and ") + (title.isEmpty() ? Core.BARS[i][1] : Core.BARS[i][1].toLowerCase());
                more += (more.isEmpty() ? "" : "\n") + Core.BARS[i][1] + (at <= now ? " is full" : " fills at " + time(at)) + ". After that you lose " + Core.exact(me.bars[i][2]) + " an hour.";
            }
            if (!title.isEmpty()) show(c, OTHER, 11, title + (title.contains(" and ") ? " are" : " is") + (full ? " full" : " almost full"), more.split("\n")[0], more, null, 120 * MIN);
        }
        if (p.getBoolean("storageFull", true)) {
            for (int read = 0; read < 2; read++) {
                JSONArray a = list(p, "factories");
                String more = "";
                int n = 0;
                JSONObject mark = new JSONObject(told.toString());
                for (int i = 0; i < a.length(); i++) {
                    Core.Factory f = Core.Factory.parse(a.getJSONObject(i), now);
                    long at = f.fullAt();
                    String k = "store" + i;
                    if (at - now > 120 * MIN) { mark.remove(k); if (at != Long.MAX_VALUE) next = Math.min(next, at - 120 * MIN + 5000); continue; }
                    if (quiet || mark.has(k)) continue;
                    mark.put(k, 1); n++;
                    more += (n == 1 ? "" : "\n") + f.name + " (" + Core.goodName(f.item).toLowerCase() + ")" + (at <= now ? " is full and its engine has stopped" : " fills by " + time(at));
                }
                if (n > 0 && now - p.getLong("factoriesAt", 0) > 5 * MIN && read == 0) { // make sure before saying so
                    p.edit().putString("factories", core.factories(user, now).toString()).putLong("factoriesAt", now).apply();
                    continue;
                }
                told = mark;
                if (n > 0) show(c, OTHER, 12, n == 1 ? "A factory's storage is nearly full" : n + " factories are nearly full", more.split("\n")[0], more, null, 6 * 60 * MIN);
                break;
            }
        }
        p.edit().putString("toldFull", told.toString()).apply();
        return next;
    }

    /** Every open prize the player does not hold yet, inside the filters of the Snipes tab, for the planner. */
    static List<Core.Aim> aims(SharedPreferences p, long now) {
        int rarity = p.getInt("filterRarity", 2), within = p.getInt("filterCloses", 60), most = p.getInt("filterDamage", 0);
        JSONArray a = prizes(p);
        JSONObject holds = json(p, "holds");
        Bonus.Field field = field(p, player(p));
        List<JSONObject> open = new ArrayList<JSONObject>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            long left = o.optLong("c") - now;
            if (left <= 0 || within > 0 && left > within * MIN || !Core.open(o, holds) || o.optLong("d") > reach(p, field, o.optString("l"))) continue;
            if (Core.rarity(o.optString("i")) >= rarity && (most == 0 || o.optLong("d") <= most)) open.add(o);
        }
        return aims(p, open, holds);
    }
    static List<Core.Aim> aims(SharedPreferences p, List<JSONObject> open, JSONObject holds) {
        List<Core.Aim> aims = new ArrayList<Core.Aim>();
        Bonus.Field bonuses = new Bonus.Field(null, json(p, "bonus"), unitBonus(p));
        for (JSONObject o : open) {
            Core.Aim a = new Core.Aim();
            a.battle = o.optString("l"); a.whole = o.optBoolean("w"); a.damage = o.optLong("d"); a.closes = o.optLong("c"); a.row = o;
            a.worth = gain(p, o, holds); a.bonus = bonuses.best(a.battle);
            aims.add(a);
        }
        return aims;
    }

    /** What winning a prize adds. It replaces the one the player holds in the same list. */
    static double gain(SharedPreferences p, JSONObject row, JSONObject holds) {
        String have = Core.heldBeside(row, holds);
        return worth(p, row.optString("i")) - (have.isEmpty() ? 0 : worth(p, have));
    }

    /** Open bounties, best for the player first. */
    static List<Bounty.Offer> bounties(SharedPreferences p, Core.Player me, long now) {
        return Bounty.offers(list(p, "list"), me, json(p, "bonus"), unitBonus(p), friends(p), Bounty.cases(me, price(p, "case1"), price(p, "case2")), hitCost(p, me), now);
    }
    /** Says once when a bounty makes the player's hits pay for themselves. */
    private static void bountyAlerts(Context c, SharedPreferences p, Core.Player me, long now) throws Exception {
        if (me == null || json(p, "goods").length() == 0) return;
        JSONObject told = json(p, "bountyTold");
        for (Bounty.Offer o : bounties(p, me, now)) {
            String k = o.battle + (o.attacks ? "a" : "d");
            if (!o.worth() || told.has(k)) continue;
            told.put(k, now);
            show(c, OTHER, ("bounty" + k).hashCode(), "Bounty for " + o.side, number(o.rate) + " for 1,000 damage, " + Math.round(o.pool) + " coins left.",
                    "Your " + o.now + " hits would bring about " + Math.round(o.take()) + " coins from it. " + o.title + ".", o.link, 60 * MIN);
        }
        Iterator<String> it = told.keys();
        while (it.hasNext()) if (now - told.optLong(it.next()) > 24 * 60 * MIN) it.remove();
        p.edit().putString("bountyTold", told.toString()).apply();
    }

    /** Saves the prices, and a short history of them: each hour of the last day, and four times a day for 30 days. */
    static void keepPrices(SharedPreferences p, JSONObject prices, long now) throws org.json.JSONException {
        JSONObject all = json(p, "trend"), items = json(p, "recipes");
        Iterator<String> it = (items.length() > 0 ? items : prices).keys();
        while (it.hasNext()) {
            String k = it.next();
            double v = prices.optDouble(k, 0);
            if (v > 0) all.put(k, Core.history(all.optJSONArray(k), v, now));
        }
        p.edit().putString("goods", prices.toString()).putLong("goodsAt", now).putString("trend", all.toString()).apply();
    }

    static final Object ALERTS = new Object();
    static boolean watchesPrices(SharedPreferences p) { return p.getBoolean("flip", true) || list(p, "priceAlerts").length() > 0; }

    /** The player's price alerts, and finished goods that start or stop beating their raw material for the player's factories. */
    private static void priceAlerts(Context c, long now) throws Exception {
        SharedPreferences p = prefs(c);
        if (quiet(p, now)) return; // left armed, so they ring in the morning if still true
        JSONObject prices = json(p, "goods");
        synchronized (ALERTS) {
            JSONArray a = list(p, "priceAlerts");
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String code = o.getString("i");
                double v = prices.optDouble(code, 0);
                if (Core.rings(o, v)) show(c, OTHER, ("price" + code + o.getBoolean("up")).hashCode(), Core.goodName(code) + " is at " + String.format(java.util.Locale.ENGLISH, "%.4f", v),
                        "You asked to know when it goes " + (o.getBoolean("up") ? "above " : "below ") + number(o.getDouble("v")) + ".", "Read at " + time(p.getLong("goodsAt", now)) + ".", null, 12 * 60 * MIN);
            }
            p.edit().putString("priceAlerts", a.toString()).apply();
        }
        if (!p.getBoolean("flip", true)) return;
        java.util.Set<String> made = new java.util.HashSet<String>();
        JSONArray f = list(p, "factories");
        for (int i = 0; i < f.length(); i++) made.add(f.getJSONObject(i).optString("itemCode"));
        JSONObject was = json(p, "sides");
        for (Core.Good g : Core.goods(json(p, "recipes"), prices)) {
            if (g.raw || g.from == null || !made.contains(g.from) && !made.contains(g.code)) continue;
            int before = was.optInt(g.code), side = Core.side(g.ratio(), before);
            was.put(g.code, side);
            if (before == 0 || side == before) continue;
            String a = Core.goodName(g.code), b = Core.goodName(g.from).toLowerCase();
            show(c, OTHER, ("side" + g.code).hashCode(), side > 0 ? a + " now beats " + b : Core.goodName(g.from) + " now beats " + a.toLowerCase(),
                    "Per work: " + a.toLowerCase() + " " + String.format(java.util.Locale.ENGLISH, "%.4f", g.perWork()) + ", " + b + " " + String.format(java.util.Locale.ENGLISH, "%.4f", g.rawRate) + ".",
                    "Changing a factory costs " + Core.CHANGE_CONCRETE + " concrete, about " + String.format(java.util.Locale.ENGLISH, "%.0f", Core.CHANGE_CONCRETE * prices.optDouble("concrete", 0)) + " coins.", null, 12 * 60 * MIN);
        }
        p.edit().putString("sides", was.toString()).apply();
    }
    static String number(double v) { return new java.text.DecimalFormat("0.####", new java.text.DecimalFormatSymbols(java.util.Locale.ENGLISH)).format(v); }

    /** One check in the background. */
    static void run(Context c) {
        PowerManager.WakeLock wl = ((PowerManager) c.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lootalerts:scan");
        wl.acquire(90000);
        try {
            useKey(prefs(c));
            scan(c, new Core(Core.remember(Core.NET)), null, System.currentTimeMillis());
            Widget.update(c);
        } finally { if (wl.isHeld()) wl.release(); }
    }

    /** Whether any kind of alert is on, so checks are needed. */
    static boolean any(Context c) {
        SharedPreferences p = prefs(c);
        return on(c) || p.getBoolean("slip", true) || p.getBoolean("league", true) && league(c).optJSONArray("rivals") != null || p.getBoolean("barsFull", true) || p.getBoolean("storageFull", true) || p.getBoolean("bounty", true) || watchesPrices(p);
    }

    /** Every alert. battles is null unless the worker has just read them, at now. */
    static void scan(Context c, Core core, List<Core.Battle> battles, long now) { synchronized (LOCK) { scanNow(c, core, battles, now); } }

    private static void scanNow(Context c, Core core, List<Core.Battle> battles, long now) {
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
        if (any(c)) schedule(c, now + 5 * MIN);
        try {
            Core.Player me = player(p);
            if (me == null || !user.equals(me.id) || me.country.isEmpty() || now - me.at > MIN) try { me = refreshPlayer(c, core, user, now); }
            catch (Exception e) { if (me == null || !user.equals(me.id)) throw e; }
            if (battles == null) { battles = core.battles(countries(c, core, now), now); saveBattles(p, battles, now); }
            Core.Own own = own(c, core, user);
            JSONObject alerted = json(p, "alerted"), looked = json(p, "looked"); // rounds that had their alert, and when the others were last read
            int minRarity = p.getInt("rarity", 2);
            addBonuses(p, battles, me);
            Bonus.Field field = field(p, me);
            boolean quiet = quiet(p, now);
            int found = 0, failed = 0;
            boolean changed = Math.abs(me.perHit() - p.getFloat("toldHit", 0)) > 1; // another build than in the alerts on the screen
            for (Core.Battle b : battles) {
                if (!on(c)) break;
                Core.Player here = field.at(b.link());
                long max = (long) Math.ceil(few(p) * here.perHit());
                if (alerted.has(b.roundId) && visible(c, b.roundId.hashCode())) { // keeps its text right while it is there
                    next = Math.min(next, now + Core.AGAIN);
                    if ((changed || Core.lookAgain(looked.optLong(b.roundId), now)) && System.currentTimeMillis() - started < 30000) try {
                        List<Core.Entry> round = list(core, p, b, false, user, minRarity, own, field), whole = b.battleMayEnd ? list(core, p, b, true, user, minRarity, own, field) : null;
                        List<Core.Prize> now2 = Core.stillOpen(round, whole, user, minRarity, max);
                        if (now2.isEmpty()) manager(c).cancel(b.roundId.hashCode()); // nothing better left to win there
                        else notifyBattle(c, b, now2, here, true);
                        looked.put(b.roundId, now);
                    } catch (Exception e) { failed++; }
                }
                boolean due = b.closesAt - now <= lead;
                List<Core.Prize> prizes = null;
                boolean open = due && !quiet && !alerted.has(b.roundId), alert = open && Core.lookAgain(looked.optLong(b.roundId), now);
                if (open) next = Math.min(next, now + Core.AGAIN); // until one is in reach or the round is over
                if (alert && System.currentTimeMillis() - started < 30000) {
                    try {
                        prizes = Core.prizes(list(core, p, b, false, user, minRarity, own, field), user, minRarity, max, false);
                        if (b.battleMayEnd)
                            prizes.addAll(Core.prizes(list(core, p, b, true, user, minRarity, own, field), user, minRarity, max, true));
                    } catch (Exception e) { failed++; next = Math.min(next, now + 3 * MIN); }
                } else if (alert) next = Math.min(next, now + 2 * MIN);
                if (prizes != null) {
                    if (!prizes.isEmpty()) { notifyBattle(c, b, prizes, here, false); found++; alerted.put(b.roundId, now); }
                    looked.put(b.roundId, now);
                }
                if (!due) next = Math.min(next, b.closesAt - lead);
            }
            Iterator<String> it = alerted.keys();
            while (it.hasNext()) if (now - alerted.optLong(it.next()) > 24 * 60 * MIN) it.remove();
            it = looked.keys();
            while (it.hasNext()) if (now - looked.optLong(it.next()) > 60 * MIN) it.remove();
            p.edit().putFloat("toldHit", (float) me.perHit()).putString("alerted", alerted.toString()).putString("looked", looked.toString()).apply();
            // The other alerts do not stop each other when one cannot be read.
            if (p.getBoolean("slip", true)) try { next = Math.min(next, watch(c, core, battles, user, now, started + 45000)); }
            catch (Exception e) { failed++; next = Math.min(next, now + 3 * MIN); }
            try { next = Math.min(next, fullSoon(c, core, user, now)); } catch (Exception e) { failed++; }
            if (p.getBoolean("bounty", true) && !quiet) try { bountyAlerts(c, p, me, now); } catch (Exception e) { failed++; }
            if (watchesPrices(p)) try {
                if (now - p.getLong("goodsAt", 0) > 15 * MIN) keepPrices(p, core.prices(), now);
                priceAlerts(c, now);
            } catch (Exception e) { failed++; }
            status = battles.size() + " battles checked at " + time(now)
                    + (failed > 0 ? ". " + failed + " could not be read, retrying soon" : "")
                    + (found > 0 ? ". " + found + (found == 1 ? " alert sent" : " alerts sent") : "");
        } catch (Exception e) {
            next = now + 5 * MIN;
            status = "Check failed at " + time(now) + ": " + (e.getMessage() == null ? "no connection" : e.getMessage());
        }
        p.edit().putString("status", status).apply();
        if (any(c)) schedule(c, Math.max(next, System.currentTimeMillis() + MIN));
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

    static Map<String, String> countries(Context c, Core core, long now) throws Exception {
        SharedPreferences p = prefs(c);
        Map<String, String> m = new HashMap<String, String>();
        String saved = p.getString("countries", null);
        if (saved != null && now - p.getLong("countriesAt", 0) < 7L * 24 * 60 * MIN) {
            JSONObject o = new JSONObject(saved);
            Iterator<String> it = o.keys();
            while (it.hasNext()) { String k = it.next(); m.put(k, o.getString(k)); }
            return m;
        }
        m = Core.names(core.lands());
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
            s.append(x.label()).append(": ").append(me.needText(x.extra));
            if (x.wholeBattle) s.append(", if the battle ends");
        }
        return s.toString();
    }

    static String time(long t) { return DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(t)); }

    // ---- notifications ----
    static void channel(Context c) {
        try { // Android 8 classes, reached by name because the build kit is older
            Class<?> k = Class.forName("android.app.NotificationChannel");
            Object ch = k.getConstructor(String.class, CharSequence.class, int.class).newInstance(CHANNEL, Lang.tr("Battles and prizes"), 4);
            k.getMethod("enableVibration", boolean.class).invoke(ch, true);
            java.lang.reflect.Method add = NotificationManager.class.getMethod("createNotificationChannel", k);
            add.invoke(manager(c), ch);
            add.invoke(manager(c), k.getConstructor(String.class, CharSequence.class, int.class).newInstance(OTHER, Lang.tr("Bars, storage and prices"), 3));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static NotificationManager manager(Context c) { return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); }

    static Notification.Builder builder(Context c, String channel) {
        try {
            return (Notification.Builder) Notification.Builder.class
                    .getConstructor(Context.class, String.class).newInstance(c, channel);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    static void notifyBattle(Context c, Core.Battle b, List<Core.Prize> prizes, Core.Player me, boolean quiet) {
        Core.Prize first = prizes.get(0);
        long mins = Math.max(1, (b.closesAt - System.currentTimeMillis()) / MIN);
        post(c, CHANNEL, b.roundId.hashCode(), first.label() + ": " + me.needText(first.extra),
                b.attacker + " vs " + b.defender + ", closes in about " + mins + " min (" + time(b.closesAt) + ")",
                describe(prizes, me) + "\n" + healthText(me, b.closesAt), b.link(), Math.max(MIN, b.closesAt - System.currentTimeMillis() + 10 * MIN), quiet);
    }

    static String healthText(Core.Player me, long closesAt) {
        int n = me.hitsAt(closesAt);
        return n < 1 ? "You won't have the health for a hit by then without food." : "You'll have health for about " + n + (n == 1 ? " hit" : " hits") + " by then, roughly " + Core.need(Math.round(me.damageAt(closesAt))) + " damage.";
    }

    /** Tapping it opens the link, or the app if there is none. */
    static void show(Context c, String channel, int id, String title, String text, String more, String link, long ttl) { post(c, channel, id, title, text, more, link, ttl, false); }

    /** Whether an alert is still on the screen. */
    static boolean visible(Context c, int id) {
        try { for (android.service.notification.StatusBarNotification n : manager(c).getActiveNotifications()) if (n.getId() == id) return true; }
        catch (RuntimeException ignored) { } // some phones refuse; the alert then just keeps its text
        return false;
    }

    /** quiet: changes the text of an alert that is already there, without a sound. */
    static void post(Context c, String channel, int id, String title, String text, String more, String link, long ttl, boolean quiet) {
        language(prefs(c));
        title = Lang.tr(title); text = Lang.tr(text); more = Lang.tr(more);
        channel(c);
        Intent open = (link == null ? new Intent(c, MainActivity.class) : new Intent(Intent.ACTION_VIEW, Uri.parse(link))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder n = builder(c, channel).setSmallIcon(R.drawable.ic_stat).setColor(0xFFF0B64B)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text + "\n" + more))
                .setContentIntent(pi).setAutoCancel(true).setOnlyAlertOnce(quiet).setCategory(Notification.CATEGORY_REMINDER);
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
