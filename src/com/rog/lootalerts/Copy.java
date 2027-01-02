package com.rog.lootalerts;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A copy of the player's settings and records, to take to another device. The API key is never in it.
 * What is read from a copy is checked, because anyone could have made the file.
 */
final class Copy {
    static final String[] SWITCHES = {"on", "slip", "league", "barsFull", "storageFull", "flip", "bounty"};
    /** Whole numbers, each with the lowest and highest value the app can use. */
    static final Object[][] NUMBERS = {
            {"hits", 1, 999}, {"lead", 10, 60}, {"quiet", 0, 3}, {"rarity", 2, 6},
            {"filterRarity", 2, 6}, {"filterCloses", 0, 60}, {"filterSort", 0, 2}, {"filterDamage", 0, 999999999}, {"planHealth", 0, 9999},
            {"gear2", 0, 999999}, {"gear3", 0, 999999}, {"gear4", 0, 999999}, {"gear5", 0, 999999}, {"gear6", 0, 999999},
            {"logDays", -1, 30}, {"diaryDays", 0, 30}, {"booksView", 0, 3}, {"graph", 0, 4}, {"graphDays", 0, 30}, {"graphLine", 0, 1}, {"logLine", 0, 1}, {"simple", 0, 1}, {"trTier", 0, 4}, {"battlesAll", 0, 1},
            {"bKind", 0, 1}, {"bEco", 0, 20}, {"bWar", 0, 20}, {"bWhat", 0, 2}, {"bRare", 3, 6}, {"bPill", 0, 2}, {"bKeep", 0, 1}};
    static final String[] TRAINER = {"trProd", "trBonus", "trPay", "trHappy", "trLuck", "trAge", "trWith", "trLeft", "gearPrice2", "gearPrice3", "gearPrice4", "gearPrice5", "gearPrice6"};

    static final String[] LEAGUE = {"leagueLevel", "leagueFirst"}; // what was typed for this week's group

    static JSONObject make(Context c, long now) throws JSONException {
        SharedPreferences p = Scanner.prefs(c), g = Scanner.log(c);
        String user = p.getString("userId", "");
        JSONObject s = new JSONObject();
        for (String k : SWITCHES) if (p.contains(k)) s.put(k, p.getBoolean(k, true));
        for (Object[] n : NUMBERS) if (p.contains((String) n[0])) s.put((String) n[0], p.getInt((String) n[0], 0));
        for (String k : TRAINER) if (p.contains(k)) s.put(k, Math.round(p.getFloat(k, 0) * 1000.0) / 1000.0);
        if (p.contains("cookie")) s.put("cookie", true); // asked once is enough, whatever the device
        long week = Core.weekStart(now);
        for (String k : LEAGUE) if (p.getLong(k + "At", 0) == week) s.put(k, p.getInt(k, 0));
        return new JSONObject().put("app", "Loot Alerts").put("copy", 1).put("at", now).put("user", user).put("name", p.getString("name", "")).put("settings", s)
                .put("prices", Scanner.list(p, "priceAlerts")).put("growth", Scanner.history(c))
                .put("fights", Scanner.json(g, "fights:" + user)).put("items", Scanner.list(g, "items:" + user)).put("gone", Scanner.json(g, "gone:" + user)).put("staff", Scanner.list(g, "staff:" + user))
                .put("league", new JSONObject().put("week", week).put("rivals", names(c)));
    }

    /** This week's rivals by name. The other device reads their figures itself. */
    private static JSONArray names(Context c) throws JSONException {
        JSONArray out = new JSONArray();
        for (String n : Core.rivalNames(Scanner.league(c), Scanner.league(c).optLong("week"))) out.put(new JSONObject().put("name", n));
        return out;
    }

    /** The copy in a file's text. Fails if it is anything else. */
    static JSONObject read(String text) throws JSONException {
        JSONObject o = new JSONObject(text);
        if (!o.optString("app").equals("Loot Alerts") || o.optInt("copy") != 1) throw new JSONException("Not a copy from Loot Alerts");
        if (!o.optString("user").matches("[0-9a-f]{24}") || o.optString("name").isEmpty() || o.optString("name").length() > 60) throw new JSONException("No player in this copy");
        return o;
    }

    /** Settings are replaced. History, battles and gear are added to what is already here. */
    static void use(Context c, JSONObject o, long now) throws JSONException {
        SharedPreferences p = Scanner.prefs(c), g = Scanner.log(c), h = Scanner.growth(c);
        String user = o.getString("user");
        if (!user.equals(p.getString("userId", ""))) Scanner.become(p, user, o.getString("name"));
        SharedPreferences.Editor e = p.edit();
        JSONObject s = o.optJSONObject("settings"), league = o.optJSONObject("league");
        if (s == null) s = new JSONObject();
        for (String k : SWITCHES) if (s.has(k)) e.putBoolean(k, s.optBoolean(k, true));
        for (Object[] n : NUMBERS) {
            int low = (Integer) n[1], v = s.optInt((String) n[0], low - 1);
            if (v >= low && v <= (Integer) n[2]) e.putInt((String) n[0], v);
        }
        for (String k : TRAINER) { double v = s.optDouble(k, -1); if (v >= 0 && v < 100000) e.putFloat(k, (float) v); }
        if (league != null && league.optLong("week") == Core.weekStart(now)) for (String k : LEAGUE) { int v = s.optInt(k); if (v > 0 && v < 100000) e.putInt(k, v).putLong(k + "At", Core.weekStart(now)); }
        if (s.optBoolean("cookie") && !p.contains("cookie")) e.putString("cookie", "closed");
        JSONArray prices = Core.goodPrices(o.optJSONArray("prices"));
        if (prices.length() > 0) e.putString("priceAlerts", prices.toString());
        e.remove("alerted").remove("looked").apply();
        synchronized (Scanner.class) { h.edit().putString(user, Core.mergeReadings(Scanner.history(c), o.optJSONArray("growth"), now).toString()).apply(); }
        synchronized (Scanner.LOG) {
            JSONObject gone = Scanner.json(g, "gone:" + user), more = o.optJSONObject("gone");
            java.util.Iterator<String> it = more == null ? new JSONObject().keys() : more.keys();
            while (it.hasNext()) { String k = it.next(); if (k.length() <= 60 && gone.length() < 2000) gone.put(k, 1); }
            g.edit().putString("fights:" + user, Core.mergeFights(Scanner.json(g, "fights:" + user), o.optJSONObject("fights")).toString())
                    .putString("items:" + user, Core.mergeItems(Scanner.list(g, "items:" + user), o.optJSONArray("items")).toString())
                    .putString("gone:" + user, gone.toString()).apply();
            JSONArray people = o.optJSONArray("staff"), good = new JSONArray();
            for (int i = 0; people != null && i < Math.min(60, people.length()); i++) { JSONObject one = people.optJSONObject(i) == null ? null : Trainer.clean(people.optJSONObject(i)); if (one != null) good.put(one); }
            if (good.length() > 0) g.edit().putString("staff:" + user, good.toString()).apply();
            java.util.List<String> names = Core.rivalNames(league, Core.weekStart(now));
            if (!names.isEmpty()) Scanner.leagueNames(c, names); // looked up again, so nothing else in the file is trusted
        }
    }
}
