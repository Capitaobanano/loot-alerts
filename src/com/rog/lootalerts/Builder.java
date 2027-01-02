package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Finds the skills and gear that suit a goal best. Nothing here touches the screen or the network. */
final class Builder {
    private Builder() { }

    static final int ATTACK = 0, PRECISION = 1, CRIT = 2, CRIT_DAMAGE = 3, ARMOR = 4, DODGE = 5, HEALTH = 6, LOOT = 7, HUNGER = 8, ENERGY = 9, PRODUCTION = 10, MANAGEMENT = 11, COMPANIES = 12, SKILLS = 13;
    static final String[] NAMES = {"Attack", "Precision", "Crit", "Crit damage", "Armor", "Dodge", "Health", "Loot", "Hunger", "Energy", "Production", "Management", "Companies"};
    private static final String[] KEYS = {"attack", "precision", "criticalChance", "criticalDamages", "armor", "dodge", "health", "lootChance", "hunger", "energy", "production", "management", "companies"};
    private static final double[] BASE = {100, 50, 10, 100, 0, 0, 100, 5, 4, 100, 30, 0, 2}, STEP = {25, 5, 5, 20, 6, 4, 10, 2, 1, 10, 3, 1, 1};
    static final String[] SLOTS = {"Weapon", "Helmet", "Chest", "Gloves", "Pants", "Boots"};
    static final String[] AMMO = {"", "lightAmmo", "ammo", "heavyAmmo"}, FOOD = {"bread", "steak", "cookedFish"};
    private static final double[] AMMO_BONUS = {0, 0.1, 0.2, 0.4}, FOOD_HEALS = {0.1, 0.15, 0.2};
    static final int PROFIT = 0, BUDGET = 1, DAMAGE = 2;
    static final int ALL = 0, MADE = 1, WAR = 2; // everything, only work and factories, only fighting
    /** Share of the listed chance of a case that real fights gave. */
    private static final double REAL_DROPS = 0.85;
    /** Elite cases a hit gave, whatever the Loot skill. */
    private static final double ELITE = 0.0036;
    /** Coins of bounty for a million damage, on average. Many fights pay none. */
    static final double BOUNTY = 14;
    /** What the gear prizes of one fight were worth, by damage in millions: about 170 finished fights of January 2027, and the smallest from one player's log. */
    private static final double[][] PRIZES = {{0.002, 11.6}, {0.02, 35}, {0.15, 67}, {1.63, 203}, {2.53, 243}, {4.92, 404}, {7, 557}};

    static int cost(int level) { return level * (level + 1) / 2; }

    /** One piece, new. */
    static final class Piece {
        String code; int slot, rarity, a, b; // a and b: its stats
        double price, wear; // coins for each durability point, after the scraps left at the end
        Piece(String code, int a, int b, double price, double scrap) {
            this.code = code; this.a = a; this.b = b; this.price = price;
            slot = Core.slot(code); rarity = Core.rarity(code);
            wear = Math.max(0, price - Core.SCRAPS[rarity] / 3.0 * scrap) / 100;
        }
    }

    /** A player's points and what their country and rank add. */
    static final class Fighter {
        String id = "", name = "";
        int level, points, masteries; // masteries: points too, one for each level past 50
        int[] skill = new int[SKILLS], mastery = new int[SKILLS];
        double[] free = new double[SKILLS]; // what the alliance's resources add
        double rank; // percent
        List<Piece> worn = new ArrayList<Piece>();
        String ammo = "";
        double[] sites = {}; // what each factory earns a day with its staff, best first
        double crew, fresh;  // crew: coins a day for each level of Management. fresh: what one more factory would earn a day, before building it
        double build = 90, fit;    // build: coins for each factory owned that the next one costs. fit: coins to equip a new one
        boolean guessed;     // the staff is not known, so these are typical figures

        /** What the factories earn a day with this many levels in Companies: two run without any. New ones are paid off over 90 days. */
        double factories(int companies) {
            double v = 0;
            for (int i = 0; i < 2 + companies; i++) v += i < sites.length ? sites[i] : Math.max(0, fresh - (build * (i + 1) + fit) / 90);
            return v;
        }

        static Fighter parse(JSONObject u, JSONObject gear, Shop shop) throws JSONException {
            Fighter f = new Fighter();
            JSONObject s = u.getJSONObject("skills"), lv = u.optJSONObject("leveling");
            f.id = u.optString("_id"); f.name = u.optString("username");
            f.level = lv == null ? 0 : lv.optInt("level");
            int used = 0, high = 0;
            for (int i = 0; i < SKILLS; i++) {
                JSONObject o = s.optJSONObject(KEYS[i]);
                if (o == null) continue;
                f.skill[i] = o.optInt("level"); f.mastery[i] = o.optInt("mastery"); f.free[i] = o.optDouble("strategic", 0);
                used += cost(f.skill[i]); high += cost(f.mastery[i]);
            }
            int all = lv == null ? 0 : lv.optInt("totalSkillPoints");
            f.points = all > 0 ? Math.max(used, all) : used;
            f.masteries = Math.max(high, f.level - 50);
            JSONObject a = s.optJSONObject("attack");
            f.rank = a == null ? 0 : a.optDouble("militaryRankPercent", 0);
            if (gear != null) for (String k : new String[]{"weapon", "helmet", "chest", "gloves", "pants", "boots"}) {
                JSONObject g = gear.optJSONObject(k);
                if (g == null) continue;
                JSONArray st = Core.stats(g);
                if (st.length() == 0) continue;
                String code = g.optString("code");
                f.worn.add(shop.piece(code, st.optInt(0), st.optInt(1)));
            }
            if (gear != null && !gear.isNull("ammo")) f.ammo = gear.optString("ammo");
            return f;
        }
        JSONObject save() throws JSONException {
            JSONArray l = new JSONArray(), m = new JSONArray(), e = new JSONArray(), w = new JSONArray();
            for (int i = 0; i < SKILLS; i++) { l.put(skill[i]); m.put(mastery[i]); e.put(free[i]); }
            for (Piece q : worn) w.put(new JSONArray().put(q.code).put(q.a).put(q.b));
            return new JSONObject().put("id", id).put("n", name).put("lv", level).put("p", points).put("mp", masteries).put("v", 2).put("l", l).put("m", m).put("f", e).put("r", rank).put("w", w).put("a", ammo);
        }
        static Fighter load(JSONObject o, Shop shop) {
            if (o == null || o.optInt("v") < 2) return null; // older copies lack the factories
            Fighter f = new Fighter();
            f.id = o.optString("id"); f.name = o.optString("n"); f.level = o.optInt("lv"); f.points = o.optInt("p"); f.masteries = o.optInt("mp"); f.rank = o.optDouble("r", 0); f.ammo = o.optString("a");
            JSONArray l = o.optJSONArray("l"), m = o.optJSONArray("m"), e = o.optJSONArray("f"), w = o.optJSONArray("w");
            for (int i = 0; i < SKILLS; i++) { f.skill[i] = l.optInt(i); f.mastery[i] = m == null ? 0 : m.optInt(i); f.free[i] = e == null ? 0 : e.optDouble(i, 0); }
            for (int i = 0; w != null && i < w.length(); i++) { JSONArray q = w.optJSONArray(i); f.worn.add(shop.piece(q.optString(0), q.optInt(1), q.optInt(2))); }
            return f;
        }
    }

    // ---- prices ----
    /** Typical new pieces on 2 January 2027, for when no sales are known: code:stat(/crit)/price. */
    private static final String TYPICAL = "knife:34/5/1.8,39/5/2.2;gun:55/8/4.3,60/10/4.4;rifle:82/15/13,86/14/13.5,89/13/13.3;sniper:105/17/44,115/20/60.3,120/18/58;"
        + "tank:154/34/162.7,161/27/142.9,169/26/150.9,168/32/169;jet:221/47/420,249/47/430,282/48/480;helmet1:1/1.5,8/1.5,15/1.5;helmet2:16/4.3,23/4.3,30/4.5;"
        + "helmet3:31/13,41/13,50/17.7;helmet4:73/48,80/57.5,90/74.4;helmet5:92/117.8,101/120.8,110/147.3;helmet6:128/346,135/355,142/373;gloves1:1/1.4,3/1.5,5/1.5;"
        + "gloves2:6/4.3,8/4.3,10/5;gloves3:11/13,13/13.1,15/18.2;gloves4:21/42.8,23/49.9,25/62.5;gloves5:31/146,34/159.6,40/192.4;gloves6:52/389,55/406,60/454.5;"
        + "chest1:1/1.4,3/1.5,5/1.5;chest2:6/4.3,8/4.3,10/4.4;chest3:11/12.9,13/13.3,15/16.2;chest4:22/45.4,26/53.9,30/71.9;chest5:38/119,43/136.8,50/154.8;"
        + "chest6:62/350,68/350,69/355;pants1:1/1.4,3/1.5,5/1.5;pants2:6/4.3,8/4.3,10/4.3;pants3:11/13,13/13.7,15/18.4;pants4:21/45.7,26/57.8,30/71.4;"
        + "pants5:37/119,44/136,50/157.8;pants6:61/350,68/355,70/383;boots1:1/1.4,3/1.5,5/1.5;boots2:6/4.3,8/4.3,10/4.3;boots3:11/13,13/13,15/17.5;"
        + "boots4:21/47.1,23/54,25/68;boots5:32/157.2,35/177.6,40/217;boots6:52/430,56/481.9,60/579.5";
    private static final String[] GOODS = {"lightAmmo", "ammo", "heavyAmmo", "bread", "steak", "cookedFish", "cocain", "case1", "case2", "scraps"};
    private static final double[] GOODS_PRICE = {0.206, 0.8, 3.0, 1.55, 4, 8.4, 34, 3.7, 27, 0.236};

    /** What everything costs. */
    static final class Shop {
        final Map<String, Double> goods = new HashMap<String, Double>();
        final List<List<Piece>> slots = new ArrayList<List<Piece>>(); // worth considering, by slot
        final Map<String, List<Piece>> codes = new HashMap<String, List<Piece>>(); // every stat seen, by piece
        double work, bounty = BOUNTY; // coins for a point of Production, and for a million damage
        boolean typical; // true if some prices are the built-in ones

        /** sales: {code: {p: [[condition, price x 1000, stat, stat], ...]}}, newest first. prices: of goods. */
        Shop(JSONObject prices, JSONObject sales, double work) {
            this.work = work;
            for (int i = 0; i < GOODS.length; i++) { double v = prices == null ? 0 : prices.optDouble(GOODS[i], 0); goods.put(GOODS[i], v > 0 ? v : GOODS_PRICE[i]); }
            for (int i = 0; i < 6; i++) slots.add(new ArrayList<Piece>());
            for (String one : TYPICAL.split(";")) {
                String code = one.substring(0, one.indexOf(':'));
                List<Piece> seen = new ArrayList<Piece>();
                JSONObject o = sales == null ? null : sales.optJSONObject(code);
                JSONArray q = o == null ? null : o.optJSONArray("p");
                int stats = Core.STATS[Core.slot(code)].length;
                Map<String, List<Double>> by = new HashMap<String, List<Double>>();
                List<String> order = new ArrayList<String>();
                for (int i = 0; q != null && i < q.length(); i++) {
                    JSONArray r = q.optJSONArray(i);
                    if (r == null || r.optInt(0) < 100 || r.length() < 2 + stats) continue;
                    String k = r.optInt(2) + "/" + (stats > 1 ? r.optInt(3) : 0);
                    if (!by.containsKey(k)) { by.put(k, new ArrayList<Double>()); order.add(k); }
                    if (by.get(k).size() < 7) by.get(k).add(r.optDouble(1) / 1000);
                }
                for (String k : order) {
                    List<Double> v = by.get(k);
                    Collections.sort(v);
                    seen.add(new Piece(code, Integer.parseInt(k.substring(0, k.indexOf('/'))), Integer.parseInt(k.substring(k.indexOf('/') + 1)), v.get(v.size() / 2), scrap()));
                }
                if (seen.size() < 3) {
                    typical = true; seen.clear();
                    for (String t : one.substring(one.indexOf(':') + 1).split(",")) {
                        String[] w = t.split("/");
                        seen.add(new Piece(code, Integer.parseInt(w[0]), w.length > 2 ? Integer.parseInt(w[1]) : 0, Double.parseDouble(w[w.length - 1]), scrap()));
                    }
                }
                codes.put(code, seen);
                for (Piece x : seen) {
                    boolean beaten = false;
                    for (Piece y : seen) beaten |= y != x && y.a >= x.a && y.b >= x.b && y.wear <= x.wear && (y.a > x.a || y.b > x.b || y.wear < x.wear);
                    if (!beaten) slots.get(x.slot).add(x);
                }
            }
        }
        double scrap() { return goods.get("scraps"); }
        double of(String code) { Double v = goods.get(code); return v == null ? 0 : v; }
        /** A piece with these stats, at the price of the ones most like it. */
        Piece piece(String code, int a, int b) {
            double best = 1e18, price = 0;
            List<Piece> all = codes.get(code);
            if (all != null) for (Piece q : all) {
                double d = Math.abs(q.a - a) + 3 * Math.abs(q.b - b);
                if (d < best) { best = d; price = q.price; }
            }
            return new Piece(code, a, b, price, scrap());
        }
    }

    // ---- one build ----
    static final class Plan {
        int[] skill = new int[SKILLS], mastery = new int[SKILLS];
        Piece[] gear = new Piece[6]; // null: nothing in that slot
        int ammo = 1, food; boolean pill, rest; // rest: no fighting at all
        Plan copy() {
            Plan q = new Plan();
            q.skill = skill.clone(); q.mastery = mastery.clone(); q.gear = gear.clone(); q.ammo = ammo; q.food = food; q.pill = pill; q.rest = rest;
            return q;
        }
    }
    /** What a day of it gives. */
    static final class Day { double damage, hits, perHit, gear, ammo, food, pill, cases, caseCoins, prizes, bounty, work, meals, factories; double out() { return gear + ammo + food + pill; } double in() { return caseCoins + prizes + bounty + work + factories; } double left() { return in() - out(); } double war() { return caseCoins + prizes + bounty - out(); }
        double of(int part) { return part == MADE ? work + factories : part == WAR ? war() : left(); }
        /** Coins for a thousand damage that a bounty must pay before the fighting costs nothing. */
        double even() { return damage <= 0 ? 0 : (out() - caseCoins - prizes) / damage * 1000; } }

    /** What the prizes of one fight are worth on average, by damage. */
    static double prize(double damage) {
        double m = damage / 1e6;
        if (m <= 0) return 0;
        int i = 1;
        while (i < PRIZES.length - 1 && m > PRIZES[i][0]) i++;
        double[] a = PRIZES[i - 1], b = PRIZES[i];
        double slope = Math.log(b[1] / a[1]) / Math.log(b[0] / a[0]);
        return a[1] * Math.pow(m / a[0], slope);
    }

    private static double value(Fighter f, Plan q, int i) { return BASE[i] + STEP[i] * (q.skill[i] + q.mastery[i]) + f.free[i]; }

    /**
     * A day of fighting. With a pill: full bars, its eight hours, and no hits in the penalty after it. Without: a day's
     * refill of both bars. battle: the bonuses of the battle in percent. fights: how many battles the damage is spread over.
     */
    static Day day(Fighter f, Plan q, Shop shop, double battle, double fights) {
        Day d = new Day();
        d.work = 0.24 * value(f, q, ENERGY) * value(f, q, PRODUCTION) * shop.work;
        d.factories = f.factories(q.skill[COMPANIES]) + f.crew * (q.skill[MANAGEMENT] + q.mastery[MANAGEMENT] - f.skill[MANAGEMENT] - f.mastery[MANAGEMENT]);
        if (q.rest) return d;
        Piece w = q.gear[0], he = q.gear[1], ch = q.gear[2], gl = q.gear[3], pa = q.gear[4], bo = q.gear[5];
        double precise = value(f, q, PRECISION) + (gl == null ? 0 : gl.a), over = Math.max(0, precise - 100);
        double sure = Math.min(100, precise) / 100, crit = Math.min(100, value(f, q, CRIT) + (w == null ? 0 : w.b)) / 100;
        double attack = value(f, q, ATTACK) + (w == null ? 0 : w.a) + 4 * over; // each point of Precision over 100 turns into 4 attack
        d.perHit = attack * (1 + AMMO_BONUS[q.ammo]) * (q.pill ? 1.6 : 1) * (1 + f.rank / 100) * (1 + battle / 100)
            * (sure * (1 + crit * (value(f, q, CRIT_DAMAGE) + (he == null ? 0 : he.a)) / 100) + (1 - sure) * 0.5);
        double armor = value(f, q, ARMOR) + (ch == null ? 0 : ch.a) + (pa == null ? 0 : pa.a), dodge = value(f, q, DODGE) + (bo == null ? 0 : bo.a);
        double taken = 40 / (armor + 40), struck = 40 / (dodge + 40), life = value(f, q, HEALTH), fill = q.pill ? 1.8 : 2.4;
        d.meals = fill * value(f, q, HUNGER);
        d.hits = (fill * life + d.meals * FOOD_HEALS[q.food] * life) / (10 * taken * struck);
        d.damage = d.hits * d.perHit;
        double wear = 0;
        for (int i = 1; i < 6; i++) if (q.gear[i] != null) wear += q.gear[i].wear;
        d.gear = d.hits * ((w == null ? 0 : w.wear) + struck * wear);
        d.ammo = q.ammo == 0 ? 0 : d.hits * shop.of(AMMO[q.ammo]);
        d.food = d.meals * shop.of(FOOD[q.food]);
        d.pill = q.pill ? shop.of("cocain") : 0;
        d.cases = d.hits * Math.min(100, value(f, q, LOOT)) / 100 * sure * REAL_DROPS;
        d.caseCoins = d.cases * shop.of("case1") + d.hits * ELITE * shop.of("case2");
        double n = Math.max(1, Math.min(fights, d.hits));
        d.prizes = n * prize(d.damage / n);
        d.bounty = d.damage / 1e6 * shop.bounty;
        return d;
    }

    // ---- the search ----
    /** What the player asks for. */
    static final class Wish {
        int part = ALL; // what the result counts
        boolean keep = true; // Companies stays as it is
        int goal = PROFIT, rarity = 4, pill; // pill: 0 whichever is better, 1 yes, 2 no
        double budget, battle = 50, fights = 2;
        boolean skills = true, gear = true; // what may change
    }
    private static final class Search {
        static final double LIMIT = -2;
        final Fighter f; final Shop shop; final Wish w; double rate; // what a million damage is worth; -1: damage is all that counts; LIMIT: the same, within the budget
        Search(Fighter f, Shop shop, Wish w) { this.f = f; this.shop = shop; this.w = w; }
        double score(Plan q) { Day d = day(f, q, shop, w.battle, w.fights); double v = d.of(w.part); if (rate == LIMIT) return v >= -w.budget ? d.damage / 1e6 : v - 1e6; return rate < 0 ? d.damage / 1e6 + v * 1e-7 : v + d.damage / 1e6 * rate; }
        boolean fixed(int i) { return i == COMPANIES && w.keep; }
        int spare(Plan q) { int s = f.points; for (int v : q.skill) s -= cost(v); return s; }
        int unspent(Plan q) { int s = f.masteries; for (int v : q.mastery) s -= cost(v); return s; }

        /** Improves it a step at a time until nothing helps. */
        Plan climb(Plan start) {
            Plan best = start;
            double top = score(best);
            for (int round = 0; round < 250; round++) {
                Plan next = null;
                double high = top + 1e-9;
                int free = spare(best);
                if (w.skills) {
                    for (int i = 0; i < SKILLS; i++) {
                        if (best.skill[i] >= 10 || fixed(i)) continue;
                        int need = best.skill[i] + 1 - free;
                        if (need <= 0) { Plan t = best.copy(); t.skill[i]++; double s = score(t); if (s > high) { high = s; next = t; } continue; }
                        for (int j = 0; j < SKILLS; j++) {
                            if (j == i || fixed(j)) continue;
                            int got = 0;
                            for (int x = 1; x <= best.skill[j]; x++) {
                                got += best.skill[j] - x + 1;
                                if (got >= need) { Plan t = best.copy(); t.skill[i]++; t.skill[j] -= x; double s = score(t); if (s > high) { high = s; next = t; } break; }
                                for (int k = j + 1; k < SKILLS; k++) if (k != i && !fixed(k) && best.skill[k] > 0 && got + best.skill[k] >= need) { Plan t = best.copy(); t.skill[i]++; t.skill[j] -= x; t.skill[k]--; double s = score(t); if (s > high) { high = s; next = t; } }
                            }
                        }
                    }
                    int left = unspent(best);
                    for (int i = 0; f.masteries > 0 && i < SKILLS; i++) for (int j = -1; j < SKILLS; j++) for (int k = j; k < SKILLS; k++) {
                        // one more for i, paid by j and k giving up one each (-1: nobody)
                        if (i == COMPANIES || j == i || k == i || j >= 0 && best.mastery[j] == 0 || k >= 0 && best.mastery[k] == 0) continue;
                        int got = left + (j < 0 ? 0 : best.mastery[j]) + (k < 0 || k == j ? 0 : best.mastery[k]);
                        if (got < best.mastery[i] + 1) continue;
                        Plan t = best.copy(); t.mastery[i]++; if (j >= 0) t.mastery[j]--; if (k >= 0 && k != j) t.mastery[k]--;
                        double s = score(t); if (s > high) { high = s; next = t; }
                    }
                }
                if (w.gear) {
                    for (int i = 0; i < 6; i++) {
                        for (Piece x : shop.slots.get(i)) if (x.rarity <= w.rarity && x != best.gear[i]) { Plan t = best.copy(); t.gear[i] = x; double s = score(t); if (s > high) { high = s; next = t; } }
                        if (best.gear[i] != null) { Plan t = best.copy(); t.gear[i] = null; double s = score(t); if (s > high) { high = s; next = t; } }
                    }
                }
                for (int i = 0; i < AMMO.length; i++) if (i != best.ammo) { Plan t = best.copy(); t.ammo = i; double s = score(t); if (s > high) { high = s; next = t; } }
                for (int i = 0; i < FOOD.length; i++) if (i != best.food) { Plan t = best.copy(); t.food = i; double s = score(t); if (s > high) { high = s; next = t; } }
                if (w.pill == 0) { Plan t = best.copy(); t.pill = !t.pill; double s = score(t); if (s > high) { high = s; next = t; } }
                if (next == null) break;
                best = next; top = high;
            }
            return best;
        }
        /** From several different starts, since one alone can get stuck. */
        Plan find(Plan now) {
            List<Plan> from = new ArrayList<Plan>();
            now = now.copy();
            if (w.gear) for (int i = 0; i < 6; i++) if (now.gear[i] != null && now.gear[i].rarity > w.rarity) now.gear[i] = null;
            from.add(now);
            int[][] shapes = {{6, 5, 6, 5, 5, 5, 5, 0, 5, 0, 0, 0, 0}, {2, 6, 1, 0, 6, 6, 6, 9, 6, 1, 1, 0, 0}, {1, 3, 1, 1, 2, 2, 2, 3, 1, 8, 8, 0, 3}};
            for (int n = 0; n < (w.skills ? shapes.length : 1); n++) for (int r = 1; r <= (w.gear ? w.rarity : 1); r += n == 0 ? 1 : 3) {
                Plan q = now.copy();
                if (w.skills) {
                    q.skill = shapes[n].clone();
                    if (w.keep) q.skill[COMPANIES] = now.skill[COMPANIES];
                    for (int i = 0; spare(q) < 0; i = (i + 1) % SKILLS) if (q.skill[i] > 0 && !fixed(i)) q.skill[i]--;
                }
                if (w.gear) for (int i = 0; i < 6; i++) { q.gear[i] = null; for (Piece x : shop.slots.get(i)) if (x.rarity == r && (q.gear[i] == null || x.a + 3 * x.b > q.gear[i].a + 3 * q.gear[i].b)) q.gear[i] = x; }
                from.add(q);
            }
            Plan best = null; double top = -1e18;
            for (Plan q : from) { Plan t = climb(q); double s = score(t); if (s > top) { top = s; best = t; } }
            return best;
        }
    }

    /** What the player has now: the gear they wear, and the pill if one is asked for. */
    static Plan now(Fighter f, Wish w) {
        Plan q = new Plan();
        q.skill = f.skill.clone(); q.mastery = f.mastery.clone();
        for (Piece x : f.worn) q.gear[x.slot] = x;
        for (int i = 0; i < AMMO.length; i++) if (AMMO[i].equals(f.ammo)) q.ammo = i;
        q.food = 2; q.pill = w.pill == 1;
        return q;
    }

    /** The best plan for the wish. */
    static Plan best(Fighter f, Shop shop, Wish w) {
        Search s = new Search(f, shop, w);
        Plan now = now(f, w);
        if (w.goal == PROFIT) { s.rate = 0; return s.find(now); }
        s.rate = -1;
        Plan most = s.find(now);
        if (w.goal == DAMAGE || day(f, most, shop, w.battle, w.fights).of(w.part) >= -w.budget) return most;
        // The most damage the budget allows: plans for several worths of a million damage, each then fitted to the budget.
        Plan good = null;
        int top = w.rarity;
        boolean both = w.skills && w.gear;
        for (w.rarity = w.gear ? Math.min(3, top) : top; w.rarity <= top; w.rarity++) for (int part = both ? 0 : 1; part < 2; part++) {
            double low = 0, high = 1200;
            for (int i = 0; i < 10; i++) {
                s.rate = i == 0 ? 0 : i == 1 ? 100 : (low + high) / 2;
                if (part == 0) w.skills = false; // the gear alone first: another way in
                Plan at = s.find(now);
                if (part == 0) w.skills = true;
                if (day(f, at, shop, w.battle, w.fights).of(w.part) >= -w.budget) low = Math.max(low, s.rate); else high = Math.min(high, s.rate);
                s.rate = Search.LIMIT;
                at = s.climb(at);
                if (good == null || s.score(at) > s.score(good)) good = at;
            }
        }
        w.rarity = top;
        return good;
    }

    /** Work and factories only: the points go to the four skills that make coins. */
    static Plan economy(Fighter f, Shop shop, Wish w) {
        Plan best = null; double top = -1e18;
        for (int c = w.keep ? f.skill[COMPANIES] : 0; c <= (w.keep ? f.skill[COMPANIES] : 10); c++) for (int g = 0; g <= 10; g++) for (int e = 0; e <= 10; e++) {
            int left = f.points - cost(c) - cost(g) - cost(e);
            if (left < 0) break;
            Plan q = now(f, w);
            Arrays.fill(q.skill, 0);
            q.rest = true;
            int p = 0;
            while (p < 10 && cost(p + 1) <= left) p++;
            q.skill[COMPANIES] = c; q.skill[MANAGEMENT] = g; q.skill[ENERGY] = e; q.skill[PRODUCTION] = p;
            double v = day(f, q, shop, 0, 1).of(MADE);
            if (v > top + 1e-9) { top = v; best = q; }
        }
        return best;
    }

    /**
     * The economy slider. 0: the most from work and factories, with no fighting. 1: the most damage that work, factories and
     * the fighting itself still pay for, so the day ends even. Between them, that share of the income may go into fighting.
     */
    static Plan economy(Fighter f, Shop shop, Wish w, double slide) {
        Plan rich = economy(f, shop, w);
        if (slide <= 0) return rich;
        w.part = ALL; w.goal = BUDGET;
        w.budget = -(1 - slide) * day(f, rich, shop, 0, 1).of(MADE);
        return best(f, shop, w);
    }

    /**
     * The war slider. 0: the most coins from fighting. 1: the most damage, whatever it costs. Between them, that share of the
     * way from the first result down to the second may be spent.
     */
    static Plan war(Fighter f, Shop shop, Wish w, double slide) {
        w.part = WAR; w.goal = slide >= 1 ? DAMAGE : PROFIT;
        Plan at = best(f, shop, w);
        if (slide <= 0 || slide >= 1) return at;
        double high = day(f, at, shop, w.battle, w.fights).war();
        w.goal = DAMAGE;
        double low = day(f, best(f, shop, w), shop, w.battle, w.fights).war();
        w.goal = BUDGET; w.budget = -(high + (low - high) * slide);
        return best(f, shop, w);
    }

    /** The best day at a level, in coins: {economy only, economy and fighting, fighting with the factories kept, points in war skills of the second}. */
    static double[] at(Fighter f, Shop shop, Wish w, int level) {
        Fighter g = new Fighter();
        g.points = 4 * level; g.free = f.free; g.rank = f.rank; g.sites = f.sites; g.crew = f.crew; g.fresh = f.fresh; g.build = f.build; g.fit = f.fit;
        Wish x = new Wish();
        x.battle = w.battle; x.fights = w.fights; x.rarity = w.rarity; x.pill = w.pill; x.keep = false;
        Plan rich = economy(g, shop, x);
        double made = day(g, rich, shop, 0, 1).left();
        g.skill[COMPANIES] = rich.skill[COMPANIES];
        Plan mix = best(g, shop, x);
        int spent = 0;
        for (int i = 0; i <= HUNGER; i++) spent += cost(mix.skill[i]);
        double both = Math.max(made, day(g, mix, shop, w.battle, w.fights).left());
        x.part = WAR; x.keep = true;
        g.skill[COMPANIES] = Math.min(rich.skill[COMPANIES], Math.max(0, g.sites.length - 2));
        g.skill[MANAGEMENT] = 0;
        Plan hard = best(g, shop, x);
        for (int i : new int[]{ENERGY, PRODUCTION, MANAGEMENT}) hard.skill[i] = 0;
        return new double[]{made, both, day(g, hard, shop, w.battle, w.fights).left(), spent};
    }

    // ---- countries ----
    private static final String[] RESOURCE = {"lithium", "diamonds", "rareEarths", "coal", "uranium", "gold"};
    private static final int[] RAISES = {ENERGY, HEALTH, PRODUCTION, PRECISION, LOOT, MANAGEMENT};
    /** What a country gives a player. */
    static final class Land { String id, name; int citizens, wars; double bonus; double[] free = new double[SKILLS]; boolean enemy, ours; Day day; }

    /**
     * Every country with enough citizens: the free skills of its alliance (one step for 1, 4 or 9 regions with the resource,
     * as in ten alliances of January 2027) and the average bonus in the five battles that suit it best now.
     */
    static List<Land> lands(JSONArray all, List<Core.Battle> battles, String mine, JSONObject unit, JSONObject places, int least) throws JSONException {
        Map<String, Map<String, Integer>> has = new HashMap<String, Map<String, Integer>>();
        JSONArray foes = null;
        for (int i = 0; i < all.length(); i++) {
            JSONObject c = all.getJSONObject(i), r = c.optJSONObject("strategicResources");
            if (c.optString("_id").equals(mine)) foes = c.optJSONArray("warsWith");
            r = r == null ? null : r.optJSONObject("resources");
            if (r == null) continue;
            Map<String, Integer> sum = has.get(club(c));
            if (sum == null) { sum = new HashMap<String, Integer>(); has.put(club(c), sum); }
            for (String k : RESOURCE) { JSONArray a = r.optJSONArray(k); if (a != null) sum.put(k, a.length() + (sum.containsKey(k) ? sum.get(k) : 0)); }
        }
        List<Land> out = new ArrayList<Land>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject c = all.getJSONObject(i), ranks = c.optJSONObject("rankings"), pop = ranks == null ? null : ranks.optJSONObject("countryActivePopulation");
            Land l = new Land();
            l.id = c.optString("_id"); l.name = c.optString("name"); l.citizens = pop == null ? 0 : pop.optInt("value");
            l.ours = l.id.equals(mine);
            if (l.citizens < least && !l.ours) continue;
            JSONArray w = c.optJSONArray("warsWith");
            l.wars = w == null ? 0 : w.length();
            for (int k = 0; foes != null && k < foes.length(); k++) l.enemy |= l.id.equals(foes.optString(k));
            Map<String, Integer> sum = has.get(club(c));
            for (int k = 0; sum != null && k < RESOURCE.length; k++) if (sum.containsKey(RESOURCE[k])) l.free[RAISES[k]] = STEP[RAISES[k]] * Math.floor(Math.sqrt(sum.get(RESOURCE[k])) + 1e-9);
            JSONObject ties = Bonus.ties(all, l.id);
            List<Double> v = new ArrayList<Double>();
            for (Core.Battle b : battles) v.add(Math.max(Bonus.of(b, true, ties, unit, places, named(b.orders[0], l.id) ? 10 : 0, 0), Bonus.of(b, false, ties, unit, places, named(b.orders[2], l.id) ? 10 : 0, 0)));
            Collections.sort(v, Collections.reverseOrder());
            int n = Math.min(5, v.size());
            for (int k = 0; k < n; k++) l.bonus += v.get(k) / n;
            out.add(l);
        }
        return out;
    }
    private static String club(JSONObject c) { return c.isNull("allianceId") || c.optString("allianceId").isEmpty() ? c.optString("_id") : c.optString("allianceId"); }
    private static boolean named(JSONArray a, String id) { for (int i = 0; a != null && i < a.length(); i++) if (id.equals(a.optString(i))) return true; return false; }

    /** The same skills and gear as a citizen of each country, best day first. */
    static void judge(List<Land> lands, Fighter f, Plan now, Shop shop, double fights) {
        double[] free = f.free;
        for (Land l : lands) { f.free = l.free; l.day = day(f, now, shop, l.bonus, fights); }
        f.free = free;
        Collections.sort(lands, new Comparator<Land>() { public int compare(Land a, Land b) { return Double.compare(b.day.left(), a.day.left()); } });
    }
}
