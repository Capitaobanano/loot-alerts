package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Open bounties, and what they pay this player. They come with the list of battles, so they cost no extra request. */
final class Bounty {
    private Bounty() { }

    /** One side of a battle that pays for damage. */
    static final class Offer {
        String battle, link, title, side; boolean attacks, against; // against: the other side is the player's country or a friend
        double pool, rate, bonus; long closes;     // rate: coins for 1,000 damage
        double perHit, pays, cases, cost; int now; // damage and coins of a hit, and the hits there is health for
        double net() { return pays + cases - cost; }
        /** Hits that empty the pool, if nobody else takes from it. */
        int most() { return (int) Math.ceil(pool / Math.max(1e-9, pays)); }
        /** Coins the bounty pays for the health there is now. */
        double take() { return Math.min(pool, now * pays); }
        /** The hits pay for themselves, and the bounty is a good part of the reason. */
        boolean worth() { return !against && net() >= 0 && pays >= 0.25 * cost && take() >= 3; }
    }

    /** What a hit brings in cases on average: 85% of the listed chance came out in real fights, and 0.36% of hits gave an elite case. */
    static double cases(Core.Player me, double plain, double elite) {
        return Math.min(100, me.loot) / 100 * Math.min(1, me.precision) * 0.85 * plain + 0.0036 * elite;
    }

    /** list: the saved battles. friends: the player's country and its friends, or null. Best for the player first. */
    static List<Offer> offers(JSONArray list, Core.Player me, JSONObject bonus, double usual, java.util.Set<String> friends, double cases, double cost, long now) {
        List<Offer> out = new ArrayList<Offer>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.optJSONObject(i);
            JSONArray w = o == null ? null : o.optJSONArray("w"), b = o == null ? null : bonus.optJSONArray(o.optString("b"));
            if (w == null || o.optLong("c") < now - 10 * 60000) continue;
            String t = o.optString("t");
            int at = t.indexOf(" vs ");
            for (int s = 0; s < 2; s++) {
                double pool = w.optDouble(2 * s, 0), rate = w.optDouble(2 * s + 1, 0);
                if (pool < 1 || rate <= 0) continue;
                Offer f = new Offer();
                f.battle = o.optString("b"); f.link = o.optString("l"); f.title = t; f.attacks = s == 0; f.pool = pool; f.rate = rate; f.closes = o.optLong("c");
                f.side = at < 0 ? t : s == 0 ? t.substring(0, at) : t.substring(at + 4);
                f.against = friends != null && friends.contains(o.optString(s == 0 ? "y" : "x"));
                f.bonus = b == null ? usual : b.optDouble(s, usual);
                Core.Player here = me.with(f.bonus);
                f.perHit = here.perHit(); f.pays = f.perHit / 1000 * rate; f.cases = cases; f.cost = cost; f.now = me.hitsAt(now);
                out.add(f);
            }
        }
        Collections.sort(out, new Comparator<Offer>() { public int compare(Offer a, Offer b) { return a.against != b.against ? (a.against ? 1 : -1) : Double.compare(b.pays, a.pays); } });
        return out;
    }

    /** Contracts being auctioned to units, cut down to what the app shows. */
    static JSONArray contracts(JSONObject page, long now) throws JSONException {
        JSONArray items = page.optJSONArray("items"), out = new JSONArray();
        for (int i = 0; items != null && i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            long ends = o == null ? 0 : Core.parseTime(o.optString("expiresAt"));
            if (ends <= now) continue;
            Object b = o.opt("battle");
            double k = o.optDouble("currentPerK", 0);
            out.put(new JSONObject().put("b", b instanceof JSONObject ? ((JSONObject) b).optString("_id") : String.valueOf(b)).put("a", !"defender".equals(o.optString("forCountrySide")))
                    .put("d", o.optDouble("minimumDamage", 0)).put("k", k > 0 ? k : o.optDouble("initialPerK", 0)).put("m", o.optDouble("budget", 0)).put("e", ends).put("p", o.optBoolean("professionalsOnly")));
        }
        return out;
    }
}
