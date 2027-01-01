package com.rog.lootalerts;

import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The damage bonus a player has in a battle, for each side, in percent. The game does not publish it as one number, so it is
 * added up from what it does publish: the headquarters of the player's unit, alliance, defensive pacts, orders, bunkers and
 * bases, and whether a region is cut off from its capital. Checked in January 2027 against 56 hits of other players: 53 were
 * within 15% of this, and single hits vary by about 10% anyway.
 */
final class Bonus {
    private Bonus() { }

    static final int OWN = 20, ALLIANCE = 20, PACT = 10, CUT_OFF = -25, LEVEL = 5;
    /** An alliance above this share of the world's development gives less, 4 points for each point of share. */
    static final double SHARE = 10;
    static int order(String priority) { return priority.equals("high") ? 15 : priority.equals("low") ? 5 : 10; }

    /** What binds the player's country to others: {c: country, pacts: [ids], mates: [alliance members], al: percent}. */
    static JSONObject ties(JSONArray lands, String country) throws JSONException {
        JSONObject me = null;
        for (int i = 0; i < lands.length(); i++) if (lands.getJSONObject(i).optString("_id").equals(country)) me = lands.getJSONObject(i);
        JSONObject out = new JSONObject().put("c", country);
        JSONArray mates = new JSONArray(), pacts = me == null ? null : me.optJSONArray("defensivePacts");
        String alliance = me == null ? "" : me.optString("allianceId");
        double all = 0, ours = 0;
        for (int i = 0; i < lands.length(); i++) {
            JSONObject c = lands.getJSONObject(i);
            double size = c.optDouble("currentDevelopment", 0);
            all += size;
            if (alliance.isEmpty() || me.isNull("allianceId") || !alliance.equals(c.optString("allianceId"))) continue;
            ours += size;
            mates.put(c.optString("_id"));
        }
        double share = all > 0 ? ours / all * 100 : 0;
        return out.put("pacts", pacts == null ? new JSONArray() : pacts).put("mates", mates).put("al", Math.max(0, ALLIANCE - 4 * Math.max(0, share - SHARE)));
    }

    /** Regions that matter: {id: [bunker level, base level, 1 if cut off, owner]}. The others are left out. */
    static JSONObject places(JSONObject regions) throws JSONException {
        JSONObject out = new JSONObject();
        java.util.Iterator<String> it = regions.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject r = regions.optJSONObject(id), up = r == null ? null : r.optJSONObject("activeUpgradeLevels");
            if (r == null) continue;
            int bunker = up == null ? 0 : up.optInt("bunker"), base = up == null ? 0 : up.optInt("base"), cut = r.optBoolean("isLinkedToCapital", true) ? 0 : 1;
            if (bunker + base + cut > 0) out.put(id, new JSONArray().put(bunker).put(base).put(cut));
        }
        return out;
    }

    /** The player's unit: {id, hq: percent, type}. */
    static JSONObject unit(String id, JSONObject mu) throws JSONException {
        JSONObject up = mu == null ? null : mu.optJSONObject("activeUpgradeLevels");
        String type = mu == null || mu.isNull("type") ? "" : mu.optString("type");
        return new JSONObject().put("id", id).put("type", type).put("hq", (up == null ? 0 : up.optInt("headquarters")) * LEVEL * (type.equals("privateMercenary") ? 2 : 1));
    }

    private static boolean in(JSONArray ids, String id) { for (int i = 0; ids != null && i < ids.length(); i++) if (id.equals(ids.optString(i))) return true; return false; }

    /** The bonus for one side. byCountry and byUnit: percent of an order for that side from the player's country or unit, or 0. */
    static double of(Core.Battle b, boolean attacks, JSONObject ties, JSONObject unit, JSONObject places, int byCountry, int byUnit) {
        String side = attacks ? b.attCountry : b.defCountry, type = unit.optString("type");
        boolean army = type.equals("stateArmy"), hired = type.equals("privateMercenary");
        boolean own = !side.isEmpty() && side.equals(ties.optString("c")), mate = in(ties.optJSONArray("mates"), side), pact = in(ties.optJSONArray("pacts"), side), friend = own || mate || pact;
        double v = unit.optDouble("hq", 0) + byCountry * (army ? 2 : 1) + byUnit * (hired ? 2 : 1);
        if (own) v += OWN; else { if (mate) v += ties.optDouble("al", 0); if (pact) v += PACT; }
        if (army) v += friend ? 5 : -5;
        JSONArray place = places.optJSONArray(attacks ? b.attRegion : b.defRegion);
        if (place != null) {
            if (friend) v += place.optInt(attacks ? 1 : 0) * LEVEL; // others get nothing from it
            if (place.optInt(2) == 1) v += CUT_OFF;
        }
        return v;
    }

    /** The player in each battle: the same build with the bonus of the better side. */
    static final class Field {
        private final Core.Player me; private final JSONObject all; private final double usual;
        private final Map<String, Core.Player> seen = new HashMap<String, Core.Player>();
        Field(Core.Player me, JSONObject all, double usual) { this.me = me; this.all = all; this.usual = usual; }

        static String battle(String link) { return link.startsWith(Core.LINK) ? link.substring(Core.LINK.length()) : link; }
        /** Percent for the better side, or what the unit gives everywhere if the battle is not known. */
        double best(String link) { JSONArray a = all.optJSONArray(battle(link)); return a == null ? usual : Math.max(a.optDouble(0), a.optDouble(1)); }
        Core.Player at(String link) {
            String id = battle(link);
            Core.Player p = seen.get(id);
            if (p == null) { p = me.with(best(link)); seen.put(id, p); }
            return p;
        }
        /** "+20%", or with the side if one is better. title: "Attacker vs Defender". */
        String says(String link, String title) {
            JSONArray a = all.optJSONArray(battle(link));
            if (a == null) return "";
            double x = a.optDouble(0), y = a.optDouble(1), v = Math.max(x, y);
            int at = title.indexOf(" vs ");
            String n = (v > 0 ? "+" : "") + Math.round(v) + "%";
            return Math.abs(x - y) < 0.5 || at < 0 ? v == 0 ? "" : n : n + " for " + (x > y ? title.substring(0, at) : title.substring(at + 4));
        }
    }
}
