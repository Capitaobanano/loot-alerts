package com.rog.lootalerts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Game data and rules. No Android classes here, so it can be tested on a computer. */
final class Core {
    static final String API = "https://api2.warera.io/trpc/";
    static final String LINK = "https://app.warera.io/battle/";
    static final long TICK_MS = 120000L;
    static final int GOAL = 300;
    static final String[] RARITY = {"Any", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic"};

    interface Http { String get(String url) throws IOException; }

    static final class Battle {
        String id, roundId, attacker, defender;
        String attCountry = "", defCountry = "", attRegion = "", defRegion = ""; // ids
        JSONArray[] orders = new JSONArray[4]; // who gave orders: countries and units for the attacker, then for the defender
        int attPoints, defPoints;
        double[] bounty = new double[4]; // coins left and coins for 1,000 damage, for the attacker and then the defender
        long closesAt;          // earliest moment the round can end
        long battleClosesAt;    // earliest moment the whole battle can end
        boolean battleMayEnd;   // this round can also finish the whole battle
        String link() { return LINK + id; }
    }

    /** Damage in full, so it can be aimed at. From a million on it is rounded up, never down. */
    static String need(long damage) { return damage < 1000000 ? String.format(Locale.ENGLISH, "%,d", damage) : String.format(Locale.ENGLISH, "%.2fM", Math.ceil(damage / 1e4) / 100); }
    /** The same for tight places, rounded up from a thousand on. */
    static String brief(long damage) { return damage < 1000 ? String.valueOf(damage) : damage < 1000000 ? String.format(Locale.ENGLISH, "%.1fK", Math.ceil(damage / 1e2) / 10) : need(damage); }

    /** Health, energy and hunger as they are: one or two decimals, and never rounded up. */
    static String exact(double v) {
        String s = String.format(Locale.ENGLISH, "%.2f", Math.floor(v * 100 + 1e-6) / 100);
        return s.endsWith("0") ? s.substring(0, s.length() - 1) : s;
    }
    /** The most a bar can hold: whole numbers stay short. */
    static String most(double v) { return Math.abs(v - Math.rint(v)) < 0.005 ? String.valueOf(Math.round(v)) : exact(v); }

    static final class Entry { String user, code; double value; }

    static final class Prize {
        int rarity; String code; long extra; boolean wholeBattle;
        String label() { return RARITY[rarity] + " " + itemName(code); }
    }

    /** A player's public combat stats, and what they mean in hits. */
    static final class Player {
        String unit = ""; // the id of the military unit
        String id, name, country = ""; // the country's id, empty if not read yet
        int level;
        double attack, precision, crit, critDamage, armor, dodge, loot = 5, health, maxHealth, regen;
        double fought;  // all damage ever dealt: it only changes when the player fights
        double[][] bars = new double[BARS.length][]; // {now, most, refill an hour}, or null if unknown
        double[] grown = new double[GROWN.length]; // see GROWN
        JSONObject cases = new JSONObject(); // what the player's own cases gave: {case1: {common: 42, ...}, ...}
        double week; // damage in this week's ranking
        int manage, boss = 1; double work = 30; // level of Management, and the Production of one's own work
        long created; // when the account was made
        long at; // when the bars were read

        static Player parse(JSONObject u, long now) throws JSONException {
            JSONObject s = u.getJSONObject("skills");
            Player p = new Player();
            p.id = u.getString("_id");
            p.name = u.optString("username");
            p.country = u.optString("country");
            p.unit = u.isNull("mu") ? "" : u.optString("mu");
            JSONObject lv = u.optJSONObject("leveling");
            p.level = lv == null ? 0 : lv.optInt("level");
            p.attack = s.getJSONObject("attack").getDouble("total");
            p.precision = total(s, "precision") / 100; p.loot = total(s, "lootChance");
            p.crit = total(s, "criticalChance") / 100;
            p.critDamage = total(s, "criticalDamages") / 100;
            p.armor = capped(s, "armor");
            p.dodge = capped(s, "dodge");
            JSONObject h = s.getJSONObject("health");
            p.health = h.optDouble("currentBarValue", 0);
            p.maxHealth = h.optDouble("total", 100);
            p.regen = h.optDouble("hourlyBarRegen", p.maxHealth / 10);
            for (int i = 0; i < BARS.length; i++) {
                JSONObject o = s.optJSONObject(BARS[i][0]);
                if (o != null && o.has("currentBarValue") && o.optDouble("total", 0) > 0)
                    p.bars[i] = new double[]{o.optDouble("currentBarValue"), o.optDouble("total"), o.optDouble("hourlyBarRegen", o.optDouble("total") / 10)};
            }
            JSONObject st = u.optJSONObject("stats");
            p.fought = st == null ? 0 : st.optDouble("damagesCount", 0);
            p.created = parseTime(u.optString("createdAt"));
            JSONObject w = st == null ? null : st.optJSONObject("wealth"), ranks = u.optJSONObject("rankings");
            double[] g = p.grown;
            if (w != null) {
                g[WORTH] = w.optDouble("total", 0); g[MONEY] = w.optDouble("money", 0); g[COMPANIES] = w.optDouble("companies", 0);
                g[ITEMS] = w.optDouble("items", 0); g[GEAR] = w.optDouble("equipments", 0) + w.optDouble("weapons", 0);
            }
            g[DAMAGE] = p.fought;
            JSONObject wk = ranks == null ? null : ranks.optJSONObject("weeklyUserDamages");
            p.week = wk == null ? 0 : wk.optDouble("value", 0);
            JSONObject mg = s.optJSONObject("management");
            p.manage = mg == null ? 0 : mg.optInt("level");
            p.boss = mg == null ? 1 : mg.optInt("total", p.manage + 1); // with what the country adds
            p.work = s.has("production") ? total(s, "production") : 30;
            g[XP] = lv == null ? 0 : lv.optDouble("totalXp", 0);
            g[WORKS] = st == null ? 0 : st.optDouble("worksCount", 0);
            g[CASES] = opened(st, "case1") + opened(st, "case2");
            for (String k : new String[]{"case1", "case2"}) {
                JSONObject o = st == null ? null : st.optJSONObject(k);
                if (o != null && o.optJSONObject("byRarity") != null) p.cases.put(k, o.getJSONObject("byRarity"));
            }
            g[RANK_WORTH] = rank(ranks, "userWealth"); g[RANK_DAMAGE] = rank(ranks, "userDamages"); g[RANK_LEVEL] = rank(ranks, "userLevel");
            p.at = now; // the game keeps the bars up to date itself; "updatedAt" also moves for other reasons
            return p;
        }
        private static double opened(JSONObject st, String k) { JSONObject o = st == null ? null : st.optJSONObject(k); return o == null ? 0 : o.optDouble("openedCount", 0); }
        private static double rank(JSONObject ranks, String k) { JSONObject o = ranks == null ? null : ranks.optJSONObject(k); return o == null ? 0 : o.optDouble("rank", 0); }
        private static double total(JSONObject s, String k) { JSONObject o = s.optJSONObject(k); return o == null ? 0 : o.optDouble("total", 0); }
        private static double capped(JSONObject s, String k) {
            JSONObject o = s.optJSONObject(k);
            if (o == null) return 0;
            double t = o.optDouble("total", 0);
            return o.optDouble("totalAfterSoftCap", 100 * t / (t + 40)) / 100;
        }

        /** The same player with a damage bonus, in percent. */
        Player with(double bonus) {
            Player p = new Player();
            p.id = id; p.name = name; p.country = country; p.unit = unit; p.level = level;
            p.attack = attack * Math.max(0, 1 + bonus / 100); p.precision = precision; p.crit = crit; p.critDamage = critDamage; p.armor = armor; p.dodge = dodge; p.loot = loot;
            p.health = health; p.maxHealth = maxHealth; p.regen = regen; p.fought = fought; p.bars = bars; p.grown = grown; p.cases = cases; p.week = week; p.created = created; p.at = at;
            return p;
        }

        /** Average damage of one hit, before any battle bonus. A miss still deals half. */
        double perHit() {
            double hit = Math.min(1, precision);
            return attack * (hit * (1 + Math.min(1, crit) * critDamage) + (1 - hit) * 0.5);
        }
        double healthPerHit() { return 10 * (1 - armor) * (1 - dodge); }
        double healthAt(long t) { return Math.min(maxHealth, health + regen * hourMarks(at, t)); }
        double barAt(int i, long t) { return Math.min(bars[i][1], bars[i][0] + bars[i][2] * hourMarks(at, t)); }
        /** When a bar is full: from then on its refill is lost. */
        long fullAt(int i) { return fillsAt(bars[i][0], bars[i][1], bars[i][2], at); }
        int hitsAt(long t) { return (int) Math.floor(healthAt(t) / healthPerHit()); }
        int hitsFor(long damage) { return (int) Math.max(1, Math.ceil(damage / Math.max(1, perHit()))); }
        /** When there is health for so many hits in all, counting the refill. Now or earlier if there already is. */
        long readyAt(int hits) { return fillsAt(health, hits * healthPerHit(), regen, at); }
        /** Damage left with the health at a time, at the average hit. */
        double damageAt(long t) { return hitsAt(t) * perHit(); }
        /** Damage first, because it is exact, then what it means in average hits. */
        String needText(long damage) {
            int n = damage <= attack * 0.5 ? 1 : hitsFor(damage);
            return need(damage) + " damage (" + (damage <= attack * 0.5 ? "" : "about ") + n + (n == 1 ? " hit)" : " hits)");
        }
        /** How far one hit can be from the average. */
        String spread() {
            return "One hit does about " + need(Math.round(perHit())) + " on average: " + need(Math.round(attack * 0.5)) + " on a miss, " + need(Math.round(attack)) + " normally, " + need(Math.round(attack * (1 + critDamage))) + " with a crit.";
        }

        JSONObject save() throws JSONException {
            return new JSONObject().put("id", id).put("name", name).put("country", country).put("unit", unit).put("level", level).put("attack", attack)
                    .put("precision", precision).put("crit", crit).put("critDamage", critDamage).put("armor", armor)
                    .put("dodge", dodge).put("loot", loot).put("health", health).put("maxHealth", maxHealth).put("regen", regen).put("at", at)
                    .put("fought", fought).put("bars", saveBars()).put("created", created).put("grown", saveGrown()).put("cases", cases).put("week", week).put("manage", manage).put("boss", boss).put("work", work);
        }
        private JSONArray saveGrown() throws JSONException { JSONArray a = new JSONArray(); for (double v : grown) a.put(v); return a; }
        private JSONArray saveBars() throws JSONException {
            JSONArray a = new JSONArray();
            for (double[] b : bars) a.put(b == null ? JSONObject.NULL : new JSONArray().put(b[0]).put(b[1]).put(b[2]));
            return a;
        }
        static Player load(String json) {
            try {
                JSONObject o = new JSONObject(json);
                Player p = new Player();
                p.id = o.getString("id"); p.name = o.getString("name"); p.level = o.getInt("level");
                p.country = o.optString("country");
                p.unit = o.optString("unit");
                p.attack = o.getDouble("attack"); p.precision = o.getDouble("precision"); p.crit = o.getDouble("crit");
                p.critDamage = o.getDouble("critDamage"); p.armor = o.getDouble("armor"); p.dodge = o.getDouble("dodge"); p.loot = o.optDouble("loot", 5);
                p.health = o.getDouble("health"); p.maxHealth = o.getDouble("maxHealth"); p.regen = o.getDouble("regen"); p.at = o.getLong("at");
                p.fought = o.optDouble("fought", 0);
                p.created = o.optLong("created", 0);
                p.week = o.optDouble("week", 0);
                p.manage = o.optInt("manage", 0); p.boss = o.optInt("boss", p.manage + 1); p.work = o.optDouble("work", 30);
                if (o.optJSONObject("cases") != null) p.cases = o.getJSONObject("cases");
                JSONArray g = o.optJSONArray("grown");
                for (int i = 0; g != null && i < p.grown.length; i++) p.grown[i] = g.optDouble(i, 0);
                JSONArray a = o.optJSONArray("bars");
                for (int i = 0; a != null && i < BARS.length; i++) {
                    JSONArray b = a.optJSONArray(i);
                    if (b != null) p.bars[i] = new double[]{b.getDouble(0), b.getDouble(1), b.getDouble(2)};
                }
                return p;
            } catch (Exception e) { return null; }
        }
    }

    // ---- growth ----
    static final int WORTH = 0, MONEY = 1, COMPANIES = 2, ITEMS = 3, GEAR = 4, DAMAGE = 5, XP = 6, WORKS = 7, CASES = 8, RANK_WORTH = 9, RANK_DAMAGE = 10, RANK_LEVEL = 11;
    static final String[] GROWN = {"Net worth", "Money", "Factories", "Goods", "Gear", "Damage", "XP", "Works", "Cases opened", "Wealth rank", "Damage rank", "Level rank"};
    static final long DAY = 86400000L;

    /**
     * Adds a reading to the history: {time, figures...}, oldest first. Keeps one an hour for eight days and one a day
     * before that, so years of history stay small. The first reading is always kept.
     */
    static JSONArray addReading(JSONArray history, long at, double[] figures) throws JSONException {
        JSONArray now = new JSONArray().put(at);
        for (double v : figures) now.put(Math.round(v * 100) / 100.0);
        JSONArray all = new JSONArray(), out = new JSONArray();
        for (int i = 0; i < history.length(); i++) if (history.getJSONArray(i).getLong(0) < at) all.put(history.getJSONArray(i));
        all.put(now);
        for (int i = 0; i < all.length(); i++) {
            long t = all.getJSONArray(i).getLong(0), size = at - t > 8 * DAY ? DAY : HOUR;
            // keep the last reading of each hour or day
            if (i == 0 || i == all.length() - 1 || all.getJSONArray(i + 1).getLong(0) / size != t / size) out.put(all.getJSONArray(i));
        }
        return out;
    }

    /** One figure at a moment, read along a straight line between the readings around it. NaN outside the history. */
    static double figureAt(JSONArray history, int figure, long t) {
        JSONArray before = null;
        for (int i = 0; i < history.length(); i++) {
            JSONArray r = history.optJSONArray(i);
            long at = r.optLong(0);
            if (at == t) return r.optDouble(figure + 1, 0);
            if (at > t) {
                if (before == null) return Double.NaN;
                double a = before.optDouble(figure + 1, 0), b = r.optDouble(figure + 1, 0);
                return a + (b - a) * (t - before.optLong(0)) / (double) (at - before.optLong(0));
            }
            before = r;
        }
        return Double.NaN;
    }

    /** How much a figure changed between two moments, counting only the part the history covers. NaN if none. */
    static double change(JSONArray history, int figure, long from, long to) {
        int n = history.length();
        if (n < 2) return Double.NaN;
        from = Math.max(from, history.optJSONArray(0).optLong(0));
        to = Math.min(to, history.optJSONArray(n - 1).optLong(0));
        return to <= from ? Double.NaN : figureAt(history, figure, to) - figureAt(history, figure, from);
    }

    /** The game's name for each bar, and the name players see. */
    static final String[][] BARS = {{"health", "Health"}, {"energy", "Energy"}, {"hunger", "Hunger"}};
    static final long HOUR = 3600000L;

    /** Bars and factory engines are topped up once an hour, so what counts is how many full hours strike in between. */
    static long hourMarks(long from, long to) { return Math.max(0, to / HOUR - from / HOUR); }

    /** The hour at which something topped up hourly is full. */
    static long fillsAt(double now, double most, double anHour, long at) {
        if (now >= most - 1e-6) return at;
        if (!(anHour > 0)) return Long.MAX_VALUE;
        return (at / HOUR + (long) Math.ceil((most - now) / anHour - 1e-6)) * HOUR;
    }

    static int rarity(String code) {
        if (code == null || code.isEmpty()) return 0;
        char last = code.charAt(code.length() - 1);
        if (last >= '1' && last <= '6') return last - '0';
        if (code.equals("knife")) return 1;
        if (code.equals("gun")) return 2;
        if (code.equals("rifle")) return 3;
        if (code.equals("sniper")) return 4;
        if (code.equals("tank")) return 5;
        if (code.equals("jet")) return 6;
        return 0;
    }

    static String itemName(String code) {
        char last = code.charAt(code.length() - 1);
        return Character.isDigit(last) ? code.substring(0, code.length() - 1) : code;
    }

    /** Points for winning a tick: 1 at first, one more for every 100 points both sides have scored together, up to 6. */
    static int pointsPerTick(int bothSides) { return Math.min(6, bothSides / 100 + 1); }

    /** Fewest ticks in which a side with these points can win the round, if it wins every tick from now on. */
    static int ticksLeft(int side, int other) {
        int n = 0;
        while (side < GOAL) { side += pointsPerTick(side + other); n++; }
        return Math.max(1, n);
    }

    static long parseTime(String s) {
        if (s == null || s.length() < 19) return 0;
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(s.substring(0, 19)).getTime();
        } catch (java.text.ParseException e) { return 0; }
    }

    static List<Battle> parseBattles(JSONArray items, Map<String, String> countries, long now) {
        List<Battle> out = new ArrayList<Battle>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject b = items.optJSONObject(i);
            if (b == null || "tournament".equals(b.optString("type"))) continue;
            JSONObject r = b.optJSONObject("currentRound");
            JSONObject a = b.optJSONObject("attacker"), d = b.optJSONObject("defender");
            if (r == null || a == null || d == null || !r.optBoolean("isActive", true)) continue;
            JSONObject ra = r.optJSONObject("attacker"), rd = r.optJSONObject("defender");
            if (ra == null || rd == null) continue;
            Battle x = new Battle();
            x.id = b.optString("_id");
            x.roundId = r.optString("_id");
            if (x.id.isEmpty() || x.roundId.isEmpty()) continue;
            x.attCountry = a.optString("country"); x.defCountry = d.optString("country");
            x.attRegion = a.optString("region"); x.defRegion = d.optString("region");
            x.orders = new JSONArray[]{a.optJSONArray("countryOrders"), a.optJSONArray("muOrders"), d.optJSONArray("countryOrders"), d.optJSONArray("muOrders")};
            for (int k = 0; k < 2; k++) { JSONObject o = k == 0 ? a : d; x.bounty[2 * k] = Math.max(0, o.optDouble("moneyPool", 0)); x.bounty[2 * k + 1] = o.optDouble("moneyPer1kDamages", 0); }
            x.attacker = name(countries, a.optString("country"));
            x.defender = name(countries, d.optString("country"));
            x.attPoints = ra.optInt("points");
            x.defPoints = rd.optInt("points");
            JSONObject live = r.optJSONObject("live");
            long next = live == null ? 0 : parseTime(live.optString("nextTickAt"));
            if (next < now - TICK_MS) next = now + TICK_MS / 2;
            x.closesAt = next + (Math.min(ticksLeft(x.attPoints, x.defPoints), ticksLeft(x.defPoints, x.attPoints)) - 1) * TICK_MS;
            int need = b.optInt("roundsToWin", 2) - 1;
            int ta = ticksLeft(x.attPoints, x.defPoints) + Math.max(0, need - a.optInt("wonRoundsCount")) * ticksLeft(0, 0);
            int td = ticksLeft(x.defPoints, x.attPoints) + Math.max(0, need - d.optInt("wonRoundsCount")) * ticksLeft(0, 0);
            x.battleClosesAt = next + (Math.min(ta, td) - 1) * TICK_MS;
            x.battleMayEnd = a.optInt("wonRoundsCount") >= need || d.optInt("wonRoundsCount") >= need;
            out.add(x);
        }
        Collections.sort(out, new Comparator<Battle>() {
            public int compare(Battle p, Battle q) { return Long.compare(p.closesAt, q.closesAt); }
        });
        return out;
    }

    private static String name(Map<String, String> c, String id) {
        String n = c.get(id);
        return n == null ? "Unknown" : n;
    }

    /** Cheapest prize of each rarity that beats what the player already holds, cheapest first. */
    /** What an alert that is still on the screen should say: the prizes in reach, or else the better ones that no longer are. */
    static List<Prize> stillOpen(List<Entry> round, List<Entry> whole, String userId, int minRarity, long max) {
        for (long limit : new long[]{max, Long.MAX_VALUE}) {
            List<Prize> out = prizes(round, userId, minRarity, limit, false);
            if (whole != null) out.addAll(prizes(whole, userId, minRarity, limit, true));
            if (!out.isEmpty()) return out;
        }
        return new ArrayList<Prize>();
    }
    static List<Prize> prizes(List<Entry> ranking, String userId, int minRarity, long maxDamage, boolean wholeBattle) {
        double own = 0; int held = 0;
        for (Entry e : ranking) if (userId != null && userId.equals(e.user)) { own = e.value; held = rarity(e.code); }
        Prize[] best = new Prize[7];
        for (Entry e : ranking) {
            int r = rarity(e.code);
            if (r < Math.max(2, minRarity) || r <= held || e.value < own) continue;
            long extra = (long) Math.floor(e.value - own) + 1;
            if (extra > maxDamage) continue;
            if (best[r] == null || extra < best[r].extra) {
                Prize p = new Prize();
                p.rarity = r; p.code = e.code; p.extra = extra; p.wholeBattle = wholeBattle;
                best[r] = p;
            }
        }
        List<Prize> out = new ArrayList<Prize>();
        // A pricier prize is only worth listing if it is rarer than every cheaper one.
        long cheapest = Long.MAX_VALUE;
        for (int r = 6; r >= 2; r--) if (best[r] != null && best[r].extra < cheapest) { cheapest = best[r].extra; out.add(0, best[r]); }
        return out;
    }

    // ---- requests ----
    private final Http http;
    Core(Http http) { this.http = http; }

    private static String enc(String s) throws IOException { return URLEncoder.encode(s, "UTF-8").replace("+", "%20"); }

    Object call(String proc, JSONObject input) throws IOException, JSONException {
        JSONObject res = new JSONObject(http.get(API + proc + "?input=" + enc(input.toString())));
        JSONObject ok = res.optJSONObject("result");
        if (ok == null) throw new IOException("The game refused " + proc);
        return ok.get("data");
    }

    /** Every country as the game describes it. */
    JSONArray lands() throws IOException, JSONException {
        Object data = call("country.getAllCountries", new JSONObject());
        JSONArray out = new JSONArray();
        if (data instanceof JSONArray) {
            JSONArray a = (JSONArray) data;
            for (int i = 0; i < a.length(); i++) addCountry(out, a.optJSONObject(i));
        } else if (data instanceof JSONObject) {
            JSONObject o = (JSONObject) data;
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) addCountry(out, o.optJSONObject(it.next()));
        }
        return out;
    }
    private static void addCountry(JSONArray out, JSONObject c) { if (c != null && !c.optString("_id").isEmpty()) out.put(c); }
    /** Names by id. */
    static Map<String, String> names(JSONArray lands) {
        Map<String, String> m = new HashMap<String, String>();
        for (int i = 0; i < lands.length(); i++) m.put(lands.optJSONObject(i).optString("_id"), lands.optJSONObject(i).optString("name", "Unknown"));
        return m;
    }

    List<Battle> battles(Map<String, String> countries, long now) throws IOException, JSONException {
        JSONArray all = new JSONArray();
        String cur = null;
        for (int page = 0; page < 6; page++) {
            JSONObject in = new JSONObject().put("isActive", true).put("limit", 100);
            if (cur != null) in.put("cursor", cur);
            JSONObject d = (JSONObject) call("battle.getBattles", in);
            JSONArray items = d.getJSONArray("items");
            for (int i = 0; i < items.length(); i++) all.put(items.get(i));
            cur = d.isNull("nextCursor") ? null : d.optString("nextCursor", null);
            if (cur == null || cur.isEmpty() || items.length() == 0) break;
        }
        return parseBattles(all, countries, now);
    }

    /** Follows the game's own page order: a page is only asked for with the cursor the game just gave. */
    static JSONObject rankInput(String idKey, String id, String cursor) throws JSONException {
        JSONObject in = new JSONObject().put(idKey, id).put("side", "merged").put("type", "user")
                .put("dataType", "damage").put("limit", 100);
        if (cursor != null) in.put("cursor", cursor);
        return in;
    }

    static int addEntries(JSONObject data, List<Entry> out) {
        JSONArray items = data.optJSONArray("items");
        if (items == null) return 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null) continue;
            Entry e = new Entry();
            e.user = it.optString("user");
            e.value = it.optDouble("value", 0);
            JSONObject loot = it.optJSONObject("lootItem");
            e.code = loot == null ? null : loot.optString("code");
            out.add(e);
        }
        return items.length();
    }

    interface Progress {
        /** Called after each prize list, with the list just read. */
        void at(int done, int total, Pool read);
        /** Called when reading pauses for the game's request limit. */
        void waiting(int seconds);
    }

    /** The game's request limit is close. Nothing more may be sent for this long. */
    static final class LimitReached extends IOException {
        final long waitMs;
        LimitReached(long waitMs) { super("Waiting for the game's request limit to reset"); this.waitMs = waitMs; }
    }

    /** For long reads: waits out the request limit and retries a dropped connection, instead of skipping lists. */
    static Http patient(final Http http, final Progress progress) {
        return new Http() {
            public String get(String url) throws IOException {
                int drops = 0, waits = 0;
                while (true) {
                    long pause;
                    try { return http.get(url); }
                    catch (LimitReached e) {
                        if (++waits > 5) throw e;
                        pause = e.waitMs + 500;
                        if (progress != null) progress.waiting((int) (pause / 1000) + 1);
                    } catch (KeyNeeded e) { throw e; }
                    catch (NotFound e) { throw e; }
                    catch (IOException e) {
                        if (++drops > 2) throw e;
                        pause = 2000L * drops;
                    }
                    try { Thread.sleep(pause); } catch (InterruptedException e) { throw new IOException("Stopped"); }
                }
            }
        };
    }

    /** One place in a battle where prizes are handed out: a round, or the whole battle. */
    static final class Pool {
        Battle battle; boolean whole;
        List<Entry> ranking = new ArrayList<Entry>();
        boolean failed;
        long closesAt() { return whole ? battle.battleClosesAt : battle.closesAt; }
    }

    /** Gives the player's own damage in a whole battle, asking the game only when it has to. */
    interface Own { double damage(String battleId) throws IOException, JSONException; }

    /** Every open prize list closing in time, soonest first. closesBefore 0 means all of them. */
    static List<Pool> pools(List<Battle> battles, long closesBefore) {
        List<Pool> pools = new ArrayList<Pool>();
        for (Battle b : battles) for (int w = 0; w < 2; w++) {
            Pool p = new Pool(); p.battle = b; p.whole = w == 1;
            if (closesBefore == 0 || p.closesAt() <= closesBefore) pools.add(p);
        }
        Collections.sort(pools, new Comparator<Pool>() {
            public int compare(Pool p, Pool q) { return Long.compare(p.closesAt(), q.closesAt()); }
        });
        return pools;
    }

    /** Reads prize lists one after another. */
    void read(List<Pool> pools, String userId, int minRarity, Own own, Progress progress) throws JSONException {
        for (int i = 0; i < pools.size(); i++) {
            Pool p = pools.get(i);
            try { p.ranking = ranking(p.battle, p.whole, userId, minRarity, own); }
            catch (IOException e) { p.failed = true; }
            if (progress != null) progress.at(i + 1, pools.size(), p);
        }
    }

    /** How long a prize list stays good enough to show: five minutes in its last hour, and an hour before that. */
    static long goodFor(long closesIn) {
        long min = 60000L;
        return closesIn <= 60 * min ? AGAIN - 20000 : 60 * min;
    }

    /** Whether a round close to its end is looked at again for prizes in reach. Its earliest end can move back many times. */
    static boolean lookAgain(long looked, long now) { return now - looked >= AGAIN - 20000; }
    static final long AGAIN = 5 * 60000L;

    /** The prize the player holds in the list a saved prize comes from, or "". The holds are read more often than the lists. */
    static String heldBeside(JSONObject row, JSONObject holds) {
        JSONObject h = holds.optJSONObject(row.optString("k"));
        return h == null || h.optBoolean("gone") ? "" : h.optString("i");
    }
    /**
     * What each held or lost prize has cost in ammo and wear, from the battle log, or NaN if unknown. A round prize carries its
     * round's part of the battle's cost, by damage. A battle prize carries the rest; with both, the round's part is halved
     * between them, because the same hits won both. So the costs add up to what was spent, once.
     */
    static double[] heldCosts(List<JSONObject> held, JSONObject fights) {
        double[] out = new double[held.size()];
        for (int i = 0; i < out.length; i++) {
            JSONObject h = held.get(i), f = fight(fights, h);
            double cost = f == null ? 0 : f.optDouble("cost", 0);
            if (!(cost > 0)) { out[i] = Double.NaN; continue; }
            JSONObject other = null; // the other prize of the same battle
            for (JSONObject o : held) if (o != h && o.optString("l").equals(h.optString("l")) && o.optBoolean("w") != h.optBoolean("w")) other = o;
            if (h.optBoolean("w")) out[i] = other == null ? cost : cost - part(other, f) * cost / 2;
            else out[i] = part(h, f) * cost / (other == null ? 1 : 2);
        }
        return out;
    }
    private static JSONObject fight(JSONObject fights, JSONObject h) { String l = h.optString("l"); return fights.optJSONObject(l.substring(l.lastIndexOf("/") + 1)); }
    /** How much of the damage in a battle was dealt in the round of a prize. All of it if that was not read yet. */
    private static double part(JSONObject h, JSONObject f) { double all = f.optDouble("dmg", 0), mine = h.optDouble("mine", 0); return mine > 0 && all > 0 ? Math.min(1, mine / all) : 1; }

    /** The saved prizes, with those the player has lost and could win back where the list itself was not read again since. */
    static JSONArray withLost(JSONArray rows, JSONObject holds, JSONArray pools) throws JSONException {
        JSONArray out = new JSONArray();
        java.util.Set<String> there = new java.util.HashSet<String>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject o = rows.getJSONObject(i);
            out.put(o);
            if (o.optLong("d") > 0) there.add(o.optString("k") + rarity(o.optString("i")));
        }
        for (int i = 0; i < pools.length(); i++) {
            String k = pools.getJSONObject(i).optString("k");
            JSONObject h = holds.optJSONObject(k);
            if (h == null || !h.optBoolean("gone") || h.optLong("back") <= 0 || there.contains(k + rarity(h.optString("i")))) continue;
            out.put(new JSONObject().put("k", k).put("i", h.optString("i")).put("d", h.optLong("back")).put("w", h.optBoolean("w")).put("c", pools.getJSONObject(i).optLong("c")).put("t", h.optString("t")).put("l", h.optString("l")));
        }
        return out;
    }
    /** Whether a saved prize is still worth suggesting: not held, and rarer than what the player holds in the same list. */
    static boolean open(JSONObject row, JSONObject holds) { return row.optLong("d") > 0 && rarity(row.optString("i")) > rarity(heldBeside(row, holds)); }

    /** The prize the player already holds in a ranking, or null. */
    static String held(List<Entry> ranking, String userId) {
        for (Entry e : ranking) if (e.user.equals(userId)) return rarity(e.code) >= 2 ? e.code : null;
        return null;
    }

    /** Usual gear prices by rarity, in coins, for when no sale is known. */
    static final int[] GEAR_PRICE = {0, 0, 4, 14, 55, 135, 490};

    /** One thing a factory can make, with what it costs and earns. */
    static final class Good {
        String code, recipe = "", from; // from: the raw material, if there is only one
        double price, work, ingredients, rawRate;
        boolean raw;
        /** Coins earned per point of work when the ingredients are bought at market price. */
        double perWork() { return (price - ingredients) / work; }
        /** What one is worth divided by what it costs: ingredients plus work paid at the raw material's rate. */
        double ratio() { return price / breakEven(); }
        /** The sale price at which making this earns the same as making its raw material. */
        double breakEven() { return raw ? price : ingredients + work * rawRate; }
    }

    // ---- crafting ----
    /** Scraps and steel for a random craft, by rarity. Choosing the piece costs twice the steel. */
    static final int[] SCRAPS = {0, 6, 18, 54, 162, 486, 1458}, STEEL = {0, 1, 2, 4, 8, 16, 32};
    static final String[] WEAPONS = {null, "knife", "gun", "rifle", "sniper", "tank", "jet"};

    /** The six pieces a craft of this rarity can give, weapon first. */
    static String[] pieces(int r) { return new String[]{WEAPONS[r], "helmet" + r, "chest" + r, "gloves" + r, "pants" + r, "boots" + r}; }

    /** Average worth of a random craft: 30% a weapon, 14% each of the other five. */
    static double craftWorth(double[] worth) {
        double v = 0.30 * worth[0];
        for (int i = 1; i < 6; i++) v += 0.14 * worth[i];
        return v;
    }
    static double craftCost(int r, double scrap, double steel, boolean chosen) { return SCRAPS[r] * scrap + STEEL[r] * steel * (chosen ? 2 : 1); }

    // ---- cost of a hit ----
    /** What gear is worth, by code. */
    interface Worth { double of(String code); }

    /**
     * Coins one hit uses up: one round of ammo, plus 1% wear on the weapon, and on the rest unless the hit is dodged.
     * Gear that wears out is dismantled by the game for a third of its scraps, so the rest of its price is used up.
     */
    static double hitCost(JSONObject worn, JSONObject prices, double dodge, Worth worth) {
        if (worn == null) return 0;
        double cost = prices.optDouble(worn.optString("ammo"), 0), scrap = prices.optDouble("scraps", 0);
        for (String slot : new String[]{"weapon", "helmet", "chest", "gloves", "pants", "boots"}) {
            JSONObject o = worn.optJSONObject(slot);
            if (o == null) continue;
            String code = o.optString("code");
            double loss = Math.max(0, worth.of(code) - SCRAPS[rarity(code)] / 3 * scrap) / Math.max(1, o.optDouble("maxState", 100));
            cost += slot.equals("weapon") ? loss : loss * (1 - dodge);
        }
        return cost;
    }
    JSONObject worn(String userId) throws IOException, JSONException { return (JSONObject) call("inventory.fetchCurrentEquipment", new JSONObject().put("userId", userId)); }

    // ---- snipe planner ----
    /** A prize the player could go for. */
    static final class Aim {
        String battle; boolean whole; long damage, closes; double worth, bonus; JSONObject row; // bonus: percent in that battle
    }
    static final class Step {
        List<Aim> aims = new ArrayList<Aim>(); // two when the same hits win a round prize and a battle prize
        long damage, closes; int hits; double net;
    }
    static final class Plan { List<Step> steps = new ArrayList<Step>(); int hits; double net; }

    /**
     * The set of prizes that earns most for the health available. healthToSpend 0 uses the health the player will
     * have when each prize closes. Hits in a round also count for the whole battle, so both can be won at once.
     */
    static Plan plan(List<Aim> aims, Player me, double healthToSpend, double costPerHit) {
        Map<String, List<Aim>> byBattle = new java.util.LinkedHashMap<String, List<Aim>>();
        for (Aim a : aims) {
            if (!byBattle.containsKey(a.battle)) byBattle.put(a.battle, new ArrayList<Aim>());
            byBattle.get(a.battle).add(a);
        }
        List<List<Step>> groups = new ArrayList<List<Step>>();
        final int fixed = healthToSpend > 0 ? (int) Math.min(400, Math.floor(healthToSpend / me.healthPerHit() + 1e-9)) : -1;
        int most = 0;
        for (List<Aim> g : byBattle.values()) {
            List<Step> steps = new ArrayList<Step>();
            for (Aim a : g) {
                add(steps, me, costPerHit, a, null);
                if (!a.whole) for (Aim b : g) if (b.whole) add(steps, me, costPerHit, a, b);
            }
            if (steps.isEmpty()) continue;
            groups.add(steps);
            for (Step s : steps) most = Math.max(most, fixed >= 0 ? fixed : Math.min(400, me.hitsAt(s.closes)));
        }
        Collections.sort(groups, new Comparator<List<Step>>() {
            public int compare(List<Step> p, List<Step> q) { return Long.compare(first(p), first(q)); }
        });
        // best[u]: most coins with exactly u hits used so far. Each step must fit the hits available when it closes.
        double[] best = new double[most + 1];
        java.util.Arrays.fill(best, Double.NEGATIVE_INFINITY);
        best[0] = 0;
        int[][] pick = new int[groups.size()][most + 1];
        for (int g = 0; g < groups.size(); g++) {
            double[] next = best.clone();
            java.util.Arrays.fill(pick[g], -1);
            List<Step> steps = groups.get(g);
            for (int i = 0; i < steps.size(); i++) {
                Step s = steps.get(i);
                int cap = Math.min(most, fixed >= 0 ? fixed : me.hitsAt(s.closes));
                for (int u = s.hits; u <= cap; u++)
                    if (best[u - s.hits] + s.net > next[u] + 1e-9) { next[u] = best[u - s.hits] + s.net; pick[g][u] = i; }
            }
            best = next;
        }
        int u = 0;
        for (int i = 1; i <= most; i++) if (best[i] > best[u] + 1e-9) u = i;
        Plan out = new Plan();
        out.hits = u; out.net = best[u];
        for (int g = groups.size() - 1; g >= 0; g--) if (pick[g][u] >= 0) {
            Step s = groups.get(g).get(pick[g][u]);
            out.steps.add(s);
            u -= s.hits;
        }
        Collections.sort(out.steps, new Comparator<Step>() { public int compare(Step p, Step q) { return Long.compare(p.closes, q.closes); } });
        return out;
    }
    private static long first(List<Step> g) { long t = Long.MAX_VALUE; for (Step s : g) t = Math.min(t, s.closes); return t; }
    private static void add(List<Step> steps, Player me, double costPerHit, Aim a, Aim b) {
        Step s = new Step();
        s.aims.add(a);
        s.damage = a.damage; s.closes = a.closes; s.net = a.worth;
        if (b != null) { s.aims.add(b); s.damage = Math.max(a.damage, b.damage); s.closes = Math.min(a.closes, b.closes); s.net += b.worth; }
        s.hits = me.hitsFor((long) Math.ceil(s.damage / Math.max(0.01, 1 + a.bonus / 100)));
        s.net -= s.hits * costPerHit;
        if (s.net > 0) steps.add(s);
    }

    // ---- factories ----
    static final int STORAGE_PER_LEVEL = 200, CHANGE_CONCRETE = 5;

    static final class Factory {
        String name, item; int engine, storage; double stored; long at;
        double most() { return storage * STORAGE_PER_LEVEL; }
        double storedAt(long t) { return Math.min(most(), stored + engine * hourMarks(at, t)); }
        long fullAt() { return fillsAt(stored, most(), engine, at); }
        double perDay(Good g) { return g == null ? 0 : g.perWork() * engine * 24; }

        static Factory parse(JSONObject o, long at) {
            Factory f = new Factory();
            f.name = o.optString("name", "Factory"); f.item = o.optString("itemCode");
            f.stored = o.optDouble("production", 0); f.at = o.optLong("at", at);
            JSONObject up = o.optJSONObject("activeUpgradeLevels");
            f.engine = up == null ? 1 : up.optInt("automatedEngine", 1);
            f.storage = up == null ? 1 : Math.max(1, up.optInt("storage", 1));
            return f;
        }
    }

    /** The player's factories, cut down to what the app shows. */
    JSONArray factories(String userId, long now) throws IOException, JSONException {
        JSONArray ids = ((JSONObject) call("company.getCompanies", new JSONObject().put("userId", userId).put("perPage", 20))).optJSONArray("items"), out = new JSONArray();
        for (int i = 0; ids != null && i < ids.length(); i++) {
            JSONObject o = (JSONObject) call("company.getById", new JSONObject().put("companyId", ids.getString(i)));
            out.put(new JSONObject().put("name", o.optString("name")).put("itemCode", o.optString("itemCode")).put("concrete", o.optDouble("concreteInvested", 0))
                    .put("production", o.optDouble("production", 0)).putOpt("activeUpgradeLevels", o.optJSONObject("activeUpgradeLevels")).put("at", now));
        }
        return out;
    }

    /** Adds a price to its history of [hour, price x 100,000]: one for each hour of the last day, then one for each 6 hours of 30 days. */
    static JSONArray history(JSONArray was, double price, long now) throws JSONException {
        long hour = now / HOUR, slot = -1;
        JSONArray out = new JSONArray();
        for (int i = 0; was != null && i < was.length(); i++) {
            long t = was.getJSONArray(i).getLong(0);
            if (t >= hour || t < hour - 720) continue;
            if (t < hour - 26) { if (t / 6 == slot) continue; slot = t / 6; }
            out.put(was.getJSONArray(i));
        }
        return out.put(new JSONArray().put(hour).put(Math.round(price * 1e5)));
    }
    /** Percent a price moved in some hours, or NaN if there is no reading from about then. */
    static double move(JSONArray h, int hours) {
        if (h == null || h.length() < 2) return Double.NaN;
        JSONArray last = h.optJSONArray(h.length() - 1), best = null;
        long want = last.optLong(0) - hours;
        for (int i = 0; i < h.length() - 1; i++) if (best == null || Math.abs(h.optJSONArray(i).optLong(0) - want) < Math.abs(best.optLong(0) - want)) best = h.optJSONArray(i);
        return Math.abs(best.optLong(0) - want) > hours / 6 || best.optDouble(1) <= 0 ? Double.NaN : (last.optDouble(1) / best.optDouble(1) - 1) * 100;
    }

    static String goodName(String code) {
        if (code.equals("coca")) return "Mysterious plant";
        if (code.equals("cocain")) return "Pill";
        StringBuilder s = new StringBuilder();
        for (char ch : code.toCharArray()) { if (Character.isUpperCase(ch)) s.append(' '); s.append(Character.toLowerCase(ch)); }
        s.setCharAt(0, Character.toUpperCase(s.charAt(0)));
        return s.toString();
    }

    /** Joins the game's recipes with market prices, best earner first. */
    static List<Good> goods(JSONObject items, JSONObject prices) {
        Map<String, Good> all = new HashMap<String, Good>();
        List<Good> out = new ArrayList<Good>();
        java.util.Iterator<String> it = items.keys();
        while (it.hasNext()) {
            String code = it.next();
            JSONObject o = items.optJSONObject(code);
            double work = o == null ? 0 : o.optDouble("productionPoints", 0), price = prices.optDouble(code, 0);
            if (!(work > 0) || !(price > 0)) continue;
            Good g = new Good();
            g.code = code; g.work = work; g.price = price;
            g.raw = o.optJSONObject("productionNeeds") == null;
            all.put(code, g);
        }
        for (Good g : all.values()) {
            JSONObject needs = g.raw ? null : items.optJSONObject(g.code).optJSONObject("productionNeeds");
            boolean known = true;
            if (needs != null) {
                java.util.Iterator<String> n = needs.keys();
                double rawValue = 0, rawWork = 0;
                while (n.hasNext()) {
                    String code = n.next();
                    double amount = needs.optDouble(code, 0);
                    Good input = all.get(code);
                    if (input == null) { known = false; break; }
                    g.ingredients += amount * input.price;
                    g.from = needs.length() == 1 ? code : null;
                    rawValue += amount * input.price; rawWork += amount * input.work;
                    g.recipe += (g.recipe.isEmpty() ? "" : " + ") + (long) amount + " " + goodName(code).toLowerCase(Locale.ROOT);
                }
                if (rawWork > 0) g.rawRate = rawValue / rawWork;
            }
            if (known) out.add(g);
        }
        Collections.sort(out, new Comparator<Good>() {
            public int compare(Good p, Good q) { return Double.compare(q.perWork(), p.perWork()); }
        });
        return out;
    }

    /** The recipes and prices, cut down to what the Economy tab needs. */
    JSONObject recipes() throws IOException, JSONException {
        JSONObject items = ((JSONObject) call("gameConfig.getGameConfig", new JSONObject())).getJSONObject("items"), out = new JSONObject();
        java.util.Iterator<String> it = items.keys();
        while (it.hasNext()) {
            String code = it.next();
            JSONObject o = items.optJSONObject(code);
            if (o == null || !o.has("productionPoints")) continue;
            out.put(code, new JSONObject().put("productionPoints", o.get("productionPoints")).putOpt("productionNeeds", o.optJSONObject("productionNeeds")));
        }
        return out;
    }
    /** Steel each level of a factory upgrade takes: {kind: [0, level 1, level 2, ...]}. Asks the same as recipes(). */
    JSONObject upgradeCosts() throws IOException, JSONException {
        JSONObject all = ((JSONObject) call("gameConfig.getGameConfig", new JSONObject())).getJSONObject("upgradesConfig"), out = new JSONObject();
        for (String kind : Books.UPGRADES) {
            JSONObject levels = all.getJSONObject(kind).getJSONObject("levels");
            JSONArray a = new JSONArray().put(0);
            for (int k = 1; levels.has(String.valueOf(k)); k++) a.put(levels.getJSONObject(String.valueOf(k)).optDouble("steelCost", 0));
            out.put(kind, a);
        }
        return out;
    }
    JSONObject regions() throws IOException, JSONException { return (JSONObject) call("region.getRegionsObject", new JSONObject()); }
    JSONObject unit(String id) throws IOException, JSONException { Object d = call("mu.getById", new JSONObject().put("muId", id)); return d instanceof JSONObject ? (JSONObject) d : null; }
    /** Percent of the orders for one side from a country and from a unit: {country, unit}. */
    int[] orders(String battle, boolean attacks, String country, String unit) throws IOException, JSONException {
        Object d = call("battleOrder.getByBattle", new JSONObject().put("battleId", battle).put("side", attacks ? "attacker" : "defender"));
        int[] out = new int[2];
        for (int i = 0; d instanceof JSONArray && i < ((JSONArray) d).length(); i++) {
            JSONObject o = ((JSONArray) d).optJSONObject(i);
            if (o == null || !o.optBoolean("isActive", true)) continue;
            if (!o.isNull("country") && country.equals(o.optString("country"))) out[0] = Bonus.order(o.optString("priority"));
            if (!o.isNull("mu") && !unit.isEmpty() && unit.equals(o.optString("mu"))) out[1] = Bonus.order(o.optString("priority"));
        }
        return out;
    }
    JSONObject prices() throws IOException, JSONException { return (JSONObject) call("itemTrading.getPrices", new JSONObject()); }

    static final class Sales { double price, perDay; JSONArray points; List<Long> times = new ArrayList<Long>(); /* when each point was sold */ }
    static final int SALES_READ = 100;

    /** Recent market sales of one piece of gear. Needs an API key. */
    Sales sales(String code, long now) throws IOException, JSONException { return sales(code, 1, now); }

    /** More pages give more sales with the same stats to compare with. */
    Sales sales(String code, int pages, long now) throws IOException, JSONException {
        JSONArray items = ((JSONObject) call("transaction.getPaginatedTransactions",
                new JSONObject().put("limit", SALES_READ).put("itemCode", code).put("transactionType", "itemMarket"))).optJSONArray("items");
        Sales s = new Sales();
        s.price = middlePrice(items); // near-new pieces, like a prize or a fresh craft
        s.perDay = perDay(items, now);
        s.points = points(items, s.times);
        if (pages > 1 && items != null && items.length() >= SALES_READ) {
            List<JSONObject> more = new ArrayList<JSONObject>();
            records(null, "itemMarket", code, pages, more); // its first page is the one just read, remembered for the round
            JSONArray all = new JSONArray();
            for (JSONObject o : more) all.put(o);
            s.times.clear();
            s.points = points(all, s.times);
        }
        return s;
    }

    /** Sales a day, over the time the list covers. A short list is taken as at least one full day. */
    static double perDay(JSONArray sales, long now) {
        int n = 0; long oldest = now;
        for (int i = 0; sales != null && i < sales.length(); i++) {
            JSONObject o = sales.optJSONObject(i);
            long t = o == null ? 0 : parseTime(o.optString("createdAt"));
            if (t <= 0) continue;
            n++; oldest = Math.min(oldest, t);
        }
        return n == 0 ? 0 : n / Math.max((now - oldest) / (24.0 * HOUR), n < SALES_READ ? 1 : 1 / 24.0);
    }

    static double middlePrice(JSONArray sales) {
        List<Double> fresh = new ArrayList<Double>(), all = new ArrayList<Double>();
        for (int i = 0; sales != null && i < sales.length(); i++) {
            JSONObject s = sales.optJSONObject(i);
            if (s == null) continue;
            double each = s.optDouble("money", 0) / Math.max(1, s.optDouble("quantity", 1));
            if (!(each > 0)) continue;
            all.add(each);
            JSONObject item = s.optJSONObject("item");
            if (item != null && item.optDouble("state", 0) >= 0.9 * item.optDouble("maxState", 100)) fresh.add(each);
        }
        List<Double> use = fresh.size() >= 3 ? fresh : all;
        if (use.isEmpty()) return 0;
        Collections.sort(use);
        int n = use.size();
        return n % 2 == 1 ? use.get(n / 2) : (use.get(n / 2 - 1) + use.get(n / 2)) / 2;
    }

    /** Damage the player has dealt in a whole battle. 0 if none. */
    double battleDamage(String battleId, String userId) throws IOException, JSONException { return fight(battleId, userId).getDouble("dmg"); }

    /** What the player did and won in one battle, cut down to what the app keeps. "dmg" is 0 if they did not fight in it. */
    JSONObject fight(String battleId, String userId) throws IOException, JSONException {
        Object d;
        try { d = call("battleLootSummary.getByBattleAndUser", new JSONObject().put("battleId", battleId).put("userId", userId)); }
        catch (NotFound e) { d = null; } // the game's answer for a battle the player is not in
        return fight(d instanceof JSONObject ? (JSONObject) d : new JSONObject());
    }
    static JSONObject fight(JSONObject d) throws JSONException {
        JSONArray loot = new JSONArray(), all = d.optJSONArray("poolLoot");
        for (int i = 0; all != null && i < all.length(); i++) {
            JSONObject o = all.optJSONObject(i), item = o == null ? null : o.optJSONObject("item");
            if (item == null || !isGear(item.optString("code"))) continue;
            loot.put(new JSONObject().put("id", item.optString("_id")).put("i", item.optString("code")).put("s", condition(item)).put("st", stats(item)).put("w", "battle".equals(o.optString("pool"))));
        }
        return new JSONObject().put("dmg", d.optDouble("totalDmg", 0)).put("hits", d.optInt("hits", 0)).put("c1", d.optInt("case1Count", 0)).put("c2", d.optInt("case2Count", 0))
                .put("money", d.optDouble("totalMoneyFromBounty", 0) + d.optDouble("totalMoneyFromContract", 0)).put("loot", loot);
    }

    // ---- profit log ----
    /** What a set of battles cost and gave. */
    static final class Log {
        int battles, hits, empty; double damage, spent, emptySpent, gear, cases, money, health;
        int caseCount; int[] won = new int[7]; double[] coins = new double[7];
        double earned() { return gear + cases + money; }
        double net() { return earned() - spent; }
    }

    /**
     * Adds a new reading of a battle to what was saved before. Only the hits since then are charged, at what a hit
     * costs now, so changing gear later does not change old costs.
     */
    static JSONObject addFight(JSONObject before, JSONObject read, double eachHit, double healthPerHit, long now) throws JSONException {
        int more = Math.max(0, read.getInt("hits") - (before == null ? 0 : before.optInt("hits")));
        JSONObject o = new JSONObject(read.toString());
        o.put("cost", (before == null ? 0 : before.optDouble("cost", 0)) + more * eachHit);
        o.put("hp", (before == null ? 0 : before.optDouble("hp", 0)) + more * healthPerHit);
        o.put("at", before == null || more > 0 ? now : before.optLong("at", now)).put("t", before == null ? "" : before.optString("t")).put("read", now);
        for (String k : PREDICTED) if (before != null && before.has(k)) o.put(k, before.get(k));
        return o;
    }

    // ---- what the app predicted, beside what happened ----
    /** In a battle of the log: hits that had a prediction, the damage predicted and dealt with them, and {list: {i, r: how safe}} as last shown. */
    static final String[] PREDICTED = {"ph", "pd", "pa", "pr"};
    /** Notes what the hits since the last reading should have done. */
    static void predict(JSONObject o, JSONObject before, double perHit) throws JSONException {
        int more = o.optInt("hits") - (before == null ? 0 : before.optInt("hits"));
        double dealt = o.optDouble("dmg", 0) - (before == null ? 0 : before.optDouble("dmg", 0));
        if (more <= 0 || dealt <= 0 || !(perHit > 0)) return;
        o.put("ph", o.optInt("ph") + more).put("pd", o.optDouble("pd", 0) + more * perHit).put("pa", o.optDouble("pa", 0) + dealt);
    }
    static final class Record { int hits; double said, did; int[] shown = new int[4], came = new int[4]; }
    /** Prizes count only once their battle is over and its loot is read. A rarer one than shown counts as come. */
    static Record record(JSONObject fights, long from) {
        Record r = new Record();
        java.util.Iterator<String> it = fights.keys();
        while (it.hasNext()) {
            JSONObject o = fights.optJSONObject(it.next());
            if (o == null || o.optLong("at") < from) continue;
            r.hits += o.optInt("ph"); r.said += o.optDouble("pd", 0); r.did += o.optDouble("pa", 0);
            JSONObject all = o.optJSONObject("pr");
            if (all == null || !o.optBoolean("done")) continue;
            List<String> round = new ArrayList<String>(), whole = new ArrayList<String>();
            JSONArray loot = o.optJSONArray("loot");
            for (int i = 0; loot != null && i < loot.length(); i++) (loot.optJSONObject(i).optBoolean("w") ? whole : round).add(loot.optJSONObject(i).optString("i"));
            List<String> keys = new ArrayList<String>();
            java.util.Iterator<String> k = all.keys();
            while (k.hasNext()) keys.add(k.next());
            for (int pass = 0; pass < 2; pass++) for (java.util.Iterator<String> one = keys.iterator(); one.hasNext();) { // the same piece first, then a rarer one
                String key = one.next();
                JSONObject q = all.optJSONObject(key);
                int risk = Math.max(0, Math.min(3, q.optInt("r"))), at = -1;
                List<String> got = key.startsWith("b") ? whole : round;
                for (int i = 0; i < got.size() && at < 0; i++) if (pass == 0 ? got.get(i).equals(q.optString("i")) : rarity(got.get(i)) >= rarity(q.optString("i"))) at = i;
                if (pass == 0) r.shown[risk]++;
                if (at >= 0) { got.remove(at); r.came[risk]++; one.remove(); }
            }
        }
        return r;
    }

    /** What the battles of each stretch of time left, after ammo and wear. edges are the borders between them. */
    static double[] profits(JSONObject fights, long[] edges, Priced worth, double case1, double case2) throws JSONException {
        double[] out = new double[edges.length - 1];
        java.util.Iterator<String> it = fights.keys();
        while (it.hasNext()) {
            JSONObject o = fights.optJSONObject(it.next());
            long at = o == null ? 0 : o.optLong("at");
            for (int i = 0; i < out.length; i++) if (at >= edges[i] && (at < edges[i + 1] || i == out.length - 1))
                { out[i] += log(new JSONObject().put("x", o), 0, worth, case1, case2).net(); break; }
        }
        return out;
    }

    /** Prices one piece, stats included. */
    interface Priced { double of(JSONObject piece); }
    static Log log(JSONObject fights, long from, final Worth worth, double case1, double case2) {
        return log(fights, from, new Priced() { public double of(JSONObject piece) { return worth.of(piece.optString("i")); } }, case1, case2);
    }
    static Log log(JSONObject fights, long from, Priced worth, double case1, double case2) {
        Log l = new Log();
        java.util.Iterator<String> it = fights.keys();
        while (it.hasNext()) {
            JSONObject o = fights.optJSONObject(it.next());
            if (o == null || o.optLong("at") < from) continue;
            l.battles++; l.hits += o.optInt("hits"); l.damage += o.optDouble("dmg", 0); l.spent += o.optDouble("cost", 0); l.health += o.optDouble("hp", 0);
            l.money += o.optDouble("money", 0);
            int n = o.optInt("c1") + o.optInt("c2");
            l.caseCount += n; l.cases += o.optInt("c1") * case1 + o.optInt("c2") * case2;
            JSONArray loot = o.optJSONArray("loot");
            for (int i = 0; loot != null && i < loot.length(); i++) {
                String code = loot.optJSONObject(i).optString("i");
                double v = worth.of(loot.optJSONObject(i));
                l.won[rarity(code)]++; l.coins[rarity(code)] += v; l.gear += v;
            }
            if (n == 0 && (loot == null || loot.length() == 0)) { l.empty++; l.emptySpent += o.optDouble("cost", 0); }
        }
        return l;
    }

    // ---- scrap or sell ----
    static boolean isGear(String code) {
        int r = rarity(code);
        if (r > 0) for (String s : pieces(r)) if (s.equals(code)) return true;
        return false;
    }
    /** How much of a piece is left, from 100 for new down to 0. */
    static int condition(JSONObject item) { return (int) Math.max(0, Math.min(100, Math.round(100 * item.optDouble("state", 100) / Math.max(1, item.optDouble("maxState", 100))))); }

    /** Scraps for dismantling. A third at the end of its life and all of them when new; a straight line is assumed in between. */
    static double scrapsAt(int rarity, double condition) { return SCRAPS[rarity] * (1 + 2 * condition / 100) / 3; }

    /** What a kind of piece can differ in, by slot: weapon, helmet, chest, gloves, pants, boots. */
    static final String[][] STATS = {{"attack", "criticalChance"}, {"criticalDamages"}, {"armor"}, {"precision"}, {"armor"}, {"dodge"}};
    static int slot(String code) {
        String[] all = pieces(Math.max(1, rarity(code)));
        for (int i = 0; i < all.length; i++) if (all[i].equals(code)) return i;
        return 0;
    }
    /** The stats of a piece in the order of STATS, or empty if the record does not give them. */
    static JSONArray stats(JSONObject item) {
        JSONArray out = new JSONArray();
        JSONObject skills = item == null ? null : item.optJSONObject("skills");
        for (String k : STATS[slot(item == null ? "" : item.optString("code"))]) {
            if (skills == null || !skills.has(k)) return new JSONArray();
            out.put(skills.optInt(k));
        }
        return out;
    }
    static String statsText(String code, JSONArray st) {
        if (st == null || st.length() == 0) return "";
        int s = slot(code), v = st.optInt(0);
        return s == 0 ? v + " attack, " + st.optInt(1) + "% crit" : s == 1 ? v + "% crit damage" : s == 3 ? v + "% precision" : s == 5 ? v + "% dodge" : v + " armor";
    }

    /** What pieces with much the same stats sold for. */
    static final class Market { double price; boolean exact; List<double[]> sales = new ArrayList<double[]>(); /* {price, stat, stat} each, newest first */ }

    /**
     * Compares a new piece only with sales of new pieces that have its stats: the middle of the newest five. A single
     * such sale counts too, but exact is false. With none, it takes the five closest, no further than a quarter of the range
     * seen in the sales for each stat. null if there are not even three of those.
     */
    static Market market(JSONArray points, JSONArray stats) {
        if (points == null || stats == null || stats.length() == 0) return null;
        final int n = stats.length();
        List<double[]> all = new ArrayList<double[]>();
        double[] low = {1e9, 1e9}, high = {-1e9, -1e9};
        for (int i = 0; i < points.length(); i++) {
            JSONArray q = points.optJSONArray(i);
            if (q == null || q.optInt(0) < 100 || q.length() < 2 + n) continue;
            double[] d = {q.optDouble(1) / 1000, q.optDouble(2), n > 1 ? q.optDouble(3) : 0, 0};
            for (int k = 0; k < n; k++) { low[k] = Math.min(low[k], d[1 + k]); high[k] = Math.max(high[k], d[1 + k]); }
            all.add(d);
        }
        List<double[]> same = new ArrayList<double[]>(), near = new ArrayList<double[]>();
        for (double[] d : all) {
            for (int k = 0; k < n; k++) d[3] += Math.abs(d[1 + k] - stats.optInt(k)) / Math.max(1, high[k] - low[k]);
            if (d[3] == 0) same.add(d);
            if (d[3] <= 0.2501 * n) near.add(d);
        }
        Market m = new Market();
        m.exact = same.size() >= 2;
        if (same.isEmpty()) {
            if (near.size() < 3) return null;
            Collections.sort(near, new Comparator<double[]>() { public int compare(double[] p, double[] q) { return Double.compare(p[3], q[3]); } }); // keeps newest first among equals
        }
        List<double[]> from = same.isEmpty() ? near : same;
        m.sales.addAll(from.subList(0, Math.min(5, from.size())));
        List<Double> v = new ArrayList<Double>();
        for (double[] d : m.sales) v.add(d[0]);
        Collections.sort(v);
        int c = v.size();
        m.price = c % 2 == 1 ? v.get(c / 2) : (v.get(c / 2 - 1) + v.get(c / 2)) / 2;
        return m;
    }

    /** {condition, price, stats...} of each sale, newest first. */
    static JSONArray points(JSONArray sales) throws JSONException { return points(sales, null); }
    static JSONArray points(JSONArray sales, List<Long> times) throws JSONException {
        JSONArray out = new JSONArray();
        for (int i = 0; sales != null && i < sales.length(); i++) {
            JSONObject s = sales.optJSONObject(i), item = s == null ? null : s.optJSONObject("item");
            double each = s == null ? 0 : s.optDouble("money", 0) / Math.max(1, s.optDouble("quantity", 1));
            if (item == null || !item.has("state") || !(each > 0)) continue;
            JSONArray q = new JSONArray().put(condition(item)).put(Math.round(each * 1000)), st = stats(item.has("code") ? item : new JSONObject(item, new String[]{"skills"}).put("code", s.optString("itemCode")));
            for (int k = 0; k < st.length(); k++) q.put(st.get(k));
            out.put(q);
            if (times != null) times.add(parseTime(s.optString("createdAt")));
        }
        return out;
    }
    /** The middle price of sales in the same condition, or else in much the same, or 0 if there are fewer than three. */
    static double priceAt(JSONArray points, double condition) {
        for (int near = 0; points != null && near <= 20; near += 10) {
            List<Double> v = new ArrayList<Double>();
            for (int i = 0; i < points.length(); i++) {
                JSONArray q = points.optJSONArray(i);
                if (q != null && Math.abs(q.optDouble(0) - condition) <= near) v.add(q.optDouble(1) / 1000);
            }
            if (v.size() < 3) continue;
            Collections.sort(v);
            int n = v.size();
            return n % 2 == 1 ? v.get(n / 2) : (v.get(n / 2 - 1) + v.get(n / 2)) / 2;
        }
        return 0;
    }
    /** What a used piece might sell for when no such sales are known: between its last scraps and its price when new. */
    static double usedPrice(int rarity, double condition, double whenNew, double scrap) {
        double last = SCRAPS[rarity] / 3.0 * scrap;
        return whenNew <= 0 ? 0 : last + Math.max(0, whenNew - last) * condition / 100;
    }
    static final int UNKNOWN = 0, SELL = 1, SCRAP = 2, EITHER = 3;
    /** An estimated price has to differ by 15% before it decides anything, a real one by 5%. */
    static int verdict(double scrapped, double sold, boolean real) {
        double m = real ? 1.05 : 1.15;
        return sold <= 0 || scrapped <= 0 ? UNKNOWN : sold > scrapped * m ? SELL : sold < scrapped / m ? SCRAP : EITHER;
    }

    /** Sell whenever the market pays more than the scraps, scrap otherwise. UNKNOWN only when a price is missing. */
    static int sellOrScrap(double scrapped, double sold) { return sold <= 0 || scrapped <= 0 ? UNKNOWN : sold > scrapped ? SELL : SCRAP; }

    // ---- flipping ----
    /** What buyers offer for one now, or 0. The listing price of a good is a little more than that. */
    double bid(String code) throws IOException, JSONException {
        Object d = call("tradingOrder.getTopOrders", new JSONObject().put("itemCode", code));
        JSONArray buy = d instanceof JSONObject ? ((JSONObject) d).optJSONArray("buyOrders") : null;
        double best = 0;
        for (int i = 0; buy != null && i < buy.length(); i++) best = Math.max(best, buy.getJSONObject(i).optDouble("price", 0));
        return best;
    }

    /** Whether a new piece offered at a price is worth buying: as scraps, which always sell, or to sell on. */
    static final class Deal {
        static final int SKIP = 0, BUY = 1, MAYBE = 2; // MAYBE: only an estimated market price says so
        double scrapped, sold, value; boolean real; int does; Market market;
        double profit(double ask) { return value - ask; }
        boolean asScraps() { return scrapped >= sold; }
    }
    static Deal deal(int rarity, double scrap, Market m, double ask) {
        Deal d = new Deal();
        d.scrapped = SCRAPS[rarity] * scrap; d.market = m;
        if (m != null) { d.sold = m.price; d.real = m.exact; }
        d.value = Math.max(d.scrapped, d.sold);
        d.does = ask <= 0 || ask >= d.value ? Deal.SKIP : ask < d.scrapped || d.real ? Deal.BUY : Deal.MAYBE;
        return d;
    }

    /** For each sale what the piece was really worth if it went for less: {worth, 1 if as scraps}, or null. Only new pieces count. */
    static double[][] missed(String code, JSONArray points, double scrap) throws JSONException {
        Map<String, List<Integer>> alike = new HashMap<String, List<Integer>>();
        for (int i = 0; i < points.length(); i++) {
            JSONArray q = points.getJSONArray(i);
            if (q.optInt(0) < 100 || q.length() < 3) continue;
            String k = q.optInt(2) + "/" + q.optInt(3);
            if (!alike.containsKey(k)) alike.put(k, new ArrayList<Integer>());
            alike.get(k).add(i);
        }
        double[][] out = new double[points.length()][];
        double floor = SCRAPS[rarity(code)] * scrap;
        for (int i = 0; i < points.length(); i++) {
            JSONArray q = points.getJSONArray(i);
            if (q.optInt(0) < 100) continue;
            double price = q.optDouble(1) / 1000, sells = 0;
            List<Integer> same = q.length() < 3 ? null : alike.get(q.optInt(2) + "/" + q.optInt(3));
            if (same != null && same.size() >= 4) {
                List<Double> v = new ArrayList<Double>();
                for (int j : same) if (j != i) v.add(points.getJSONArray(j).optDouble(1) / 1000);
                Collections.sort(v);
                int c = v.size();
                sells = c % 2 == 1 ? v.get(c / 2) : (v.get(c / 2 - 1) + v.get(c / 2)) / 2;
            }
            boolean resale = price < sells * 0.95;
            if (price >= floor && !resale) continue;
            double worth = Math.max(floor, resale ? sells : 0);
            out[i] = new double[]{worth, worth == floor ? 1 : 0};
        }
        return out;
    }

    /** Common to epic: rarer pieces sell too seldom to say anything about the time of day. */
    static final int HOURLY = 4;
    /**
     * Adds newly read sales to what is known for each hour of the player's day: {last: {piece: read until}, rarity: 24 times
     * [milliseconds watched, sales, missed bargains, coins missed]}. A page reaches back some minutes or some days, so the
     * time it covers is counted too, and a busy hour is one with many bargains for the time watched.
     */
    static void hourly(JSONObject all, String code, JSONArray points, List<Long> times, double scrap, long now, int utc) throws JSONException {
        JSONObject last = all.optJSONObject("last");
        if (last == null) all.put("last", last = new JSONObject());
        long oldest = now, from = last.optLong(code);
        for (long t : times) if (t > 0) oldest = Math.min(oldest, t);
        last.put(code, now);
        if (points.length() == 0) return;
        from = Math.max(Math.max(from, now - 7 * DAY), points.length() >= SALES_READ || from == 0 ? oldest : 0);
        String r = String.valueOf(rarity(code));
        JSONArray day = all.optJSONArray(r);
        if (day == null) { day = new JSONArray(); for (int h = 0; h < 24; h++) day.put(new JSONArray("[0,0,0,0]")); all.put(r, day); }
        for (long t = from; t < now; ) {
            long end = Math.min(now, ((t + utc) / HOUR + 1) * HOUR - utc);
            add(day, t + utc, 0, end - t);
            t = end;
        }
        double[][] low = missed(code, points, scrap);
        for (int i = 0; i < points.length(); i++) {
            long t = times.get(i);
            if (t <= from || t > now) continue;
            add(day, t + utc, 1, 1);
            if (low[i] == null) continue;
            add(day, t + utc, 2, 1);
            add(day, t + utc, 3, low[i][0] - points.getJSONArray(i).optDouble(1) / 1000);
        }
    }
    private static void add(JSONArray day, long local, int what, double n) throws JSONException {
        JSONArray h = day.getJSONArray((int) (local / HOUR % 24));
        h.put(what, Math.round((h.optDouble(what) + n) * 1000) / 1000.0);
    }

    /** Missed bargains in one hour of each time of day, over every piece of a rarity (0: all of them). NaN: not watched yet. coins: their worth instead. */
    static double[] missedByHour(JSONObject all, int rarity, boolean coins) {
        double[] out = new double[24];
        for (int h = 0; h < 24; h++) {
            int known = 0;
            for (int r = 1; r <= HOURLY; r++) {
                if (rarity != 0 && rarity != r) continue;
                JSONArray day = all.optJSONArray(String.valueOf(r)), one = day == null ? null : day.optJSONArray(h);
                double ms = one == null ? 0 : one.optDouble(0);
                if (ms < 10 * 60000) continue;
                known++;
                out[h] += one.optDouble(coins ? 3 : 2) / ms * HOUR * 6; // ms adds up over the six pieces
            }
            if (known == 0) out[h] = Double.NaN;
        }
        return out;
    }

    /**
     * Sales of new pieces below what they were worth: under their scraps, or 5% under the middle price of at least three other
     * sales with the same stats. {n: how many, of: new pieces sold, hours, sum: profit missed, best: [[price, worth, scraps?, time, stats...]]}.
     */
    static JSONObject bargains(String code, JSONArray points, List<Long> times, double scrap, long now) throws JSONException {
        double[][] low = missed(code, points, scrap);
        int of = 0; long oldest = now; double sum = 0;
        List<JSONArray> found = new ArrayList<JSONArray>();
        for (int i = 0; i < points.length(); i++) {
            JSONArray q = points.getJSONArray(i);
            if (times.get(i) > 0) oldest = Math.min(oldest, times.get(i));
            if (q.optInt(0) >= 100) of++;
            if (low[i] == null) continue;
            double price = q.optDouble(1) / 1000, worth = low[i][0];
            sum += worth - price;
            JSONArray b = new JSONArray().put(price).put(worth).put((int) low[i][1]).put(times.get(i));
            for (int k = 2; k < q.length(); k++) b.put(q.get(k));
            found.add(b);
        }
        Collections.sort(found, new Comparator<JSONArray>() { public int compare(JSONArray a, JSONArray b) { return Double.compare(b.optDouble(1) - b.optDouble(0), a.optDouble(1) - a.optDouble(0)); } });
        JSONArray best = new JSONArray();
        for (int i = 0; i < Math.min(5, found.size()); i++) best.put(found.get(i));
        return new JSONObject().put("n", found.size()).put("of", of).put("hours", Math.max(0.1, (now - oldest) / (double) HOUR)).put("sum", sum).put("best", best);
    }

    /** What happens to gear and scraps in a flip: bought on the market, scrapped, and the scraps sold. Sales of goods are "trading" records. */
    static final String SCRAP_SALES = "trading";
    private static int step(JSONObject t) { String k = t.optString("transactionType"); return k.equals("itemMarket") ? 0 : k.equals("dismantleItem") ? 1 : 2; }

    /**
     * Follows gear that was bought, then scrapped, then sold as scraps, through the player's own records in the order they happened.
     * Only scraps from bought pieces count: a sale is taken from those first, oldest first, and never for more than there were at that time.
     * Pieces that were worn when scrapped are kept apart: they were bought to be used, and the game scraps them by itself in the end.
     * {done: [[code, paid, when scrapped, scraps, scraps sold, coins for them]], worn: the same for worn pieces, open: pieces bought and still there, openPaid: what they cost}.
     */
    static final int FLIPS = 4000; // the latest ones, which is what the app keeps
    static JSONObject flips(List<JSONObject> records, String userId) throws JSONException {
        List<JSONObject> order = new ArrayList<JSONObject>();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (JSONObject t : records) if (t.optString("transactionType").matches("itemMarket|dismantleItem|" + SCRAP_SALES) && (t.optString("_id").isEmpty() || seen.add(t.optString("_id")))) order.add(t);
        Collections.sort(order, new Comparator<JSONObject>() { public int compare(JSONObject p, JSONObject q) {
            int k = p.optString("createdAt").compareTo(q.optString("createdAt"));
            return k != 0 ? k : Integer.compare(step(p), step(q));
        } });
        List<JSONObject> bought = new ArrayList<JSONObject>();
        List<JSONArray> done = new ArrayList<JSONArray>(), worn = new ArrayList<JSONArray>();
        int other = 0, bare = 0, from = 0; // everything before this in done is sold
        for (JSONObject t : order) {
            int step = step(t);
            if (step == 2) {
                double left = t.optDouble("quantity", 0), each = left > 0 ? t.optDouble("money", 0) / left : 0;
                if (!t.optString("itemCode").equals("scraps") || !userId.equals(t.optString("sellerId")) || !(each > 0)) continue;
                for (int i = from; i < done.size() && left > 1e-9; i++) {
                    JSONArray f = done.get(i);
                    double n = Math.min(left, f.getDouble(3) - f.getDouble(4));
                    if (n > 0) { f.put(4, f.getDouble(4) + n); f.put(5, f.getDouble(5) + n * each); left -= n; }
                    if (i == from && f.getDouble(3) - f.getDouble(4) < 1e-9) from++;
                }
                continue;
            }
            List<JSONObject> gear = gearIn(t);
            if (gear.isEmpty()) { if (step == 1) bare++; continue; }
            if (step == 0 && userId.equals(t.optString("buyerId"))) { for (JSONObject g : gear) bought.add(g.put("paid", t.optDouble("money", 0) / gear.size())); continue; }
            if (step == 0 && !userId.equals(t.optString("sellerId"))) continue;
            double said = step == 1 && t.optString("itemCode").equals("scraps") ? t.optDouble("quantity", 0) / gear.size() : 0; // if the game says how many
            for (JSONObject g : gear) {
                JSONObject b = same(bought, g, step == 0);
                if (b == null) { if (step == 1) other++; continue; } // won or crafted, so not a flip
                bought.remove(b);
                if (step == 1) (g.optInt("s") >= 100 ? done : worn).add(new JSONArray().put(g.getString("i")).put(b.getDouble("paid")).put(parseTime(t.optString("createdAt")))
                        .put(said > 0 ? said : Math.round(scrapsAt(rarity(g.getString("i")), g.optDouble("s")))).put(0.0).put(0.0));
            }
        }
        JSONArray a = new JSONArray(), old = new JSONArray();
        for (int i = Math.max(0, done.size() - FLIPS); i < done.size(); i++) a.put(done.get(i));
        for (int i = Math.max(0, worn.size() - 300); i < worn.size(); i++) old.put(worn.get(i));
        double paid = 0;
        for (JSONObject b : bought) paid += b.getDouble("paid");
        return new JSONObject().put("done", a).put("worn", old).put("open", bought.size()).put("openPaid", paid).put("other", other).put("bare", bare).put("more", done.size() > FLIPS);
    }
    /** The bought piece itself. Without its id, or when sold, because the game gives it a new one then: one of the same kind, stats and condition. */
    private static JSONObject same(List<JSONObject> bought, JSONObject g, boolean sold) {
        String id = g.optString("id");
        for (JSONObject b : bought) if (!id.isEmpty() && id.equals(b.optString("id"))) return b;
        for (JSONObject b : bought) if ((sold || id.isEmpty() || b.optString("id").isEmpty()) && b.optString("i").equals(g.optString("i")) && b.optInt("s") == g.optInt("s") && String.valueOf(b.opt("st")).equals(String.valueOf(g.opt("st")))) return b;
        return null;
    }

    /** Flips added up, for one rarity or all of them (0), scrapped since a time. */
    static final class Flips {
        int n; double paid, scraps, sold, got, cost; // cost: what the scraps sold so far had cost
        double profit() { return got - cost; }
        double left() { return scraps - sold; }
    }
    static Flips sum(JSONArray done, int rarity, long since) {
        Flips s = new Flips();
        for (int i = 0; done != null && i < done.length(); i++) {
            JSONArray f = done.optJSONArray(i);
            if (rarity != 0 && rarity(f.optString(0)) != rarity || f.optLong(2) < since) continue;
            s.n++; s.paid += f.optDouble(1); s.scraps += f.optDouble(3); s.sold += f.optDouble(4); s.got += f.optDouble(5);
            if (f.optDouble(3) > 0) s.cost += f.optDouble(1) * f.optDouble(4) / f.optDouble(3);
        }
        return s;
    }

    /** The player's latest sales and purchases of scraps. */
    boolean scrapSales(String userId, int pages, List<JSONObject> out) throws IOException, JSONException { return records(userId, SCRAP_SALES, "scraps", pages, out); }

    /** The scrap calculator is only about spare pieces at full durability. Worn ones give fewer scraps and sell differently. */
    static boolean comparable(JSONObject piece) { return !"worn".equals(piece.optString("from")) && piece.optInt("s") >= 100; }

    /** One line of the scrap calculator. */
    static final class Piece {
        JSONObject item; int rarity, does; double scraps, scrapped, sold; boolean real; Market market;
        double gain() { return does == UNKNOWN ? 0 : Math.abs(sold - scrapped); }
    }
    static final int BY_RARITY = 1, BY_SCRAPS = 2, BY_MARKET = 3, BY_DO = 4;

    /** Keeps the pieces of a rarity (0 all, 5 legendary and up) and of a verdict (0 all), then sorts. by is one of the four above, negative for the other way round, or 0 for no sorting. */
    static List<Piece> sift(List<Piece> all, int rarity, int does, final int by) {
        List<Piece> out = new ArrayList<Piece>();
        for (Piece q : all) if ((rarity == 0 || (rarity == 5 ? q.rarity >= 5 : q.rarity == rarity)) && (does == 0 || q.does == does)) out.add(q);
        if (by != 0) Collections.sort(out, new Comparator<Piece>() { public int compare(Piece p, Piece q) {
            int k;
            if (Math.abs(by) == BY_DO) {
                if ((p.does == UNKNOWN) != (q.does == UNKNOWN)) return p.does == UNKNOWN ? 1 : -1; // no price: always last
                k = Integer.compare(p.does, q.does);
                if (k == 0) return Double.compare(q.gain(), p.gain()); // what matters most first, either way round
                return by > 0 ? k : -k;
            }
            if (Math.abs(by) == BY_MARKET && (p.sold <= 0) != (q.sold <= 0)) return p.sold <= 0 ? 1 : -1;
            k = Math.abs(by) == BY_RARITY ? Integer.compare(q.rarity, p.rarity) : Math.abs(by) == BY_SCRAPS ? Double.compare(q.scrapped, p.scrapped) : Double.compare(q.sold, p.sold);
            return by > 0 ? k : -k;
        } });
        return out;
    }

    /** Every piece of gear named inside a record, whatever its layout: {id, i: code, s: condition}. */
    static List<JSONObject> gearIn(JSONObject record) throws JSONException {
        List<JSONObject> out = new ArrayList<JSONObject>();
        gather(record, out);
        String code = record.optString("itemCode");
        if (out.isEmpty() && isGear(code)) for (int i = 0; i < Math.max(1, Math.min(50, record.optInt("quantity", 1))); i++) out.add(new JSONObject().put("id", "").put("i", code).put("s", 100));
        return out;
    }
    private static void gather(Object o, List<JSONObject> out) throws JSONException {
        if (o instanceof JSONArray) { for (int i = 0; i < ((JSONArray) o).length(); i++) gather(((JSONArray) o).get(i), out); return; }
        if (!(o instanceof JSONObject)) return;
        JSONObject j = (JSONObject) o;
        if (isGear(j.optString("code"))) {
            for (int i = 0; i < Math.max(1, Math.min(50, j.optInt("quantity", 1))); i++) out.add(new JSONObject().put("id", j.optString("_id")).put("i", j.getString("code")).put("s", condition(j)).put("st", stats(j)));
            return;
        }
        java.util.Iterator<String> it = j.keys();
        while (it.hasNext()) gather(j.get(it.next()), out);
    }

    /** The player's own records that add or remove gear. */
    static final String[] GEAR_RECORDS = {"battleLoot", "openCase", "craftItem", "itemMarket", "dismantleItem"};

    /**
     * Gear the player should still have: everything gained in their records, minus everything sold or dismantled.
     * Records can come in any order. A piece that left is matched by its id, or else by the nearest of the same kind.
     */
    static JSONArray stillOwned(List<JSONObject> records, String userId) throws JSONException {
        List<JSONObject> order = new ArrayList<JSONObject>(records);
        Collections.sort(order, new Comparator<JSONObject>() { public int compare(JSONObject p, JSONObject q) {
            int k = p.optString("createdAt").compareTo(q.optString("createdAt"));
            return k != 0 ? k : Boolean.compare(leaves(p, ""), leaves(q, "")); // gained first within the same moment
        } });
        List<JSONObject> have = new ArrayList<JSONObject>();
        for (JSONObject t : order) {
            boolean out = leaves(t, userId);
            int n = 0;
            for (JSONObject g : gearIn(t)) {
                if (out) take(have, g);
                else have.add(g.put("k", g.optString("id").isEmpty() ? t.optString("_id") + "/" + n : g.optString("id")));
                n++;
            }
        }
        JSONArray a = new JSONArray();
        for (JSONObject g : have) a.put(g);
        return a;
    }
    private static boolean leaves(JSONObject t, String userId) {
        String type = t.optString("transactionType");
        return type.equals("dismantleItem") || type.equals("itemMarket") && userId.equals(t.optString("sellerId"));
    }
    /** Removes the piece itself, or the one of the same kind closest in condition. False if there is none. */
    static boolean take(List<JSONObject> have, JSONObject g) {
        int best = -1; double off = 1e9;
        for (int i = 0; i < have.size(); i++) {
            JSONObject h = have.get(i);
            if (!h.optString("i").equals(g.optString("i"))) continue;
            double d = !g.optString("id").isEmpty() && g.optString("id").equals(h.optString("id")) ? -1 : Math.abs(h.optDouble("s") - g.optDouble("s")) + (String.valueOf(h.opt("st")).equals(String.valueOf(g.opt("st"))) ? 0 : 0.5); // the one with the same stats first
            if (d < off) { off = d; best = i; }
        }
        if (best >= 0) have.remove(best);
        return best >= 0;
    }

    /** Pause between pages of long records, so that they never use up the request allowance while the player waits for something else. */
    static long rest = 2000;
    private static void breathe() throws IOException { try { Thread.sleep(rest); } catch (InterruptedException e) { throw new IOException("Stopped"); } }

    /** One kind of the player's own records, newest first. Follows the game's page order. */
    boolean records(String userId, String type, int pages, List<JSONObject> out) throws IOException, JSONException { return records(userId, type, null, pages, out); }
    private boolean records(String userId, String type, String code, int pages, List<JSONObject> out) throws IOException, JSONException {
        String cur = null;
        for (int page = 0; page < pages; page++) {
            if (page > 0) breathe();
            JSONObject in = new JSONObject().put("limit", 100).put("transactionType", type);
            if (userId != null) in.put("userId", userId);
            if (code != null) in = new JSONObject().put("limit", SALES_READ).put("itemCode", code).put("transactionType", type);
            if (code != null && userId != null) in.put("userId", userId);
            if (cur != null) in.put("cursor", cur);
            JSONObject d = (JSONObject) call("transaction.getPaginatedTransactions", in);
            JSONArray items = d.optJSONArray("items");
            for (int i = 0; items != null && i < items.length(); i++) if (items.optJSONObject(i) != null) {
                JSONObject t = items.getJSONObject(i);
                if (!t.has("transactionType")) t.put("transactionType", type);
                out.add(t);
            }
            cur = d.isNull("nextCursor") ? null : d.optString("nextCursor", null);
            if (cur == null || cur.isEmpty() || items == null || items.length() == 0) return true;
        }
        return false;
    }

    // ---- selling goods ----
    /** The open orders for one good, best price first: {price, quantity, orders}. */
    static final class Book {
        String code = ""; long at; double perDay, over; // sold a day, judged from the latest sales over so many hours; 0 if unknown
        final List<double[]> buy = new ArrayList<double[]>(), sell = new ArrayList<double[]>();
        boolean moreBuy, moreSell; // the game lists no more than ORDERS, so there may be others
        double bid() { return buy.isEmpty() ? 0 : buy.get(0)[0]; }
        double ask() { return sell.isEmpty() ? 0 : sell.get(0)[0]; }

        JSONObject save() throws JSONException {
            JSONObject o = new JSONObject().put("i", code).put("at", at).put("day", perDay).put("over", over).put("mb", moreBuy).put("ms", moreSell);
            return o.put("b", rows(buy)).put("s", rows(sell));
        }
        private static JSONArray rows(List<double[]> l) throws JSONException { JSONArray a = new JSONArray(); for (double[] r : l) a.put(new JSONArray().put(r[0]).put(r[1])); return a; }
        static Book load(JSONObject o) {
            Book b = new Book();
            b.code = o.optString("i"); b.at = o.optLong("at"); b.perDay = o.optDouble("day", 0); b.over = o.optDouble("over", 0);
            b.moreBuy = o.optBoolean("mb"); b.moreSell = o.optBoolean("ms");
            fill(b.buy, o.optJSONArray("b")); fill(b.sell, o.optJSONArray("s"));
            return b;
        }
        private static void fill(List<double[]> l, JSONArray a) { for (int i = 0; a != null && i < a.length(); i++) l.add(new double[]{a.optJSONArray(i).optDouble(0), a.optJSONArray(i).optDouble(1)}); }
    }
    static final int ORDERS = 100;
    static final double TICK = 0.001; // prices in the game's market have three decimals

    Book book(String code, long now) throws IOException, JSONException {
        JSONObject d = (JSONObject) call("tradingOrder.getTopOrders", new JSONObject().put("itemCode", code).put("limit", ORDERS));
        Book b = new Book();
        b.code = code; b.at = now;
        b.moreBuy = levels(d.optJSONArray("buyOrders"), b.buy, true);
        b.moreSell = levels(d.optJSONArray("sellOrders"), b.sell, false);
        return b;
    }
    /** Adds up the orders at each price. True if the list is as long as the game makes it. */
    static boolean levels(JSONArray orders, List<double[]> out, final boolean highFirst) {
        for (int i = 0; orders != null && i < orders.length(); i++) {
            JSONObject o = orders.optJSONObject(i);
            double price = o == null ? 0 : o.optDouble("price", 0), n = o == null ? 0 : o.optDouble("quantity", 0);
            if (!(price > 0) || !(n > 0)) continue;
            double[] at = null;
            for (double[] l : out) if (Math.abs(l[0] - price) < TICK / 10) at = l;
            if (at == null) out.add(new double[]{price, n}); else at[1] += n;
        }
        Collections.sort(out, new Comparator<double[]>() { public int compare(double[] p, double[] q) { return highFirst ? Double.compare(q[0], p[0]) : Double.compare(p[0], q[0]); } });
        return orders != null && orders.length() >= ORDERS;
    }

    /** Reads how fast a good trades from the latest sales of all players. Needs an API key. */
    void pace(Book b, long now) throws IOException, JSONException {
        JSONArray items = ((JSONObject) call("transaction.getPaginatedTransactions", new JSONObject().put("limit", SALES_READ).put("itemCode", b.code).put("transactionType", "trading"))).optJSONArray("items");
        double n = 0; long oldest = now;
        for (int i = 0; items != null && i < items.length(); i++) {
            JSONObject o = items.optJSONObject(i);
            long t = o == null ? 0 : parseTime(o.optString("createdAt"));
            if (t <= 0) continue;
            n += o.optDouble("quantity", 0);
            oldest = Math.min(oldest, t);
        }
        if (n <= 0) return;
        b.over = Math.max(1 / 60.0, (now - oldest) / (double) HOUR);
        b.perDay = n / b.over * 24;
    }

    /** What an amount brings now from the buyers waiting, and what a sell order would bring instead. */
    static final class Sale {
        double sold, now, last;      // how many the listed buyers take, the coins for them, and the lowest price reached
        double price, order, ahead;  // a sell order for the same number: its price, its coins, and what is for sale before it
        boolean first;               // the order would be the cheapest one on the market
        double days;                 // the least time the queue and this order need at the latest pace, or 0 if unknown
        double gain() { return order - now; }
        double part() { return now <= 0 ? 0 : gain() / now; }
        int does;
    }
    static final int AT_ONCE = 1, ORDER = 2;
    static Sale sellNow(Book b, double amount) {
        Sale s = new Sale();
        for (double[] l : b.buy) {
            double n = Math.min(amount - s.sold, l[1]);
            if (!(n > 0)) break;
            s.sold += n; s.now += n * l[0]; s.last = l[0];
        }
        double bid = b.bid(), ask = b.ask();
        if (ask > 0) {
            s.first = ask - bid > 1.5 * TICK; // room for a price between the two
            s.price = s.first ? ask - TICK : ask;
            s.ahead = s.first ? 0 : b.sell.get(0)[1];
            s.order = s.sold * s.price;
            if (b.perDay > 0) s.days = (s.ahead + amount) / b.perDay;
        }
        // Under 1% is not worth waiting for. In a queue of more than a day it has to be 3%, because the price can move meanwhile.
        s.does = s.sold <= 0 ? ORDER : ask <= 0 || s.part() < (s.days > 1 ? 0.03 : 0.01) ? AT_ONCE : ORDER;
        return s;
    }

    // ---- money diary ----
    /** The records that move coins, and for the books also those that turn one thing into another. */
    static final String[] PAYS = {"trading", "itemMarket", "wage", "donation", "articleTip", "applicationFee", "openCase", "craftItem", "dismantleItem"};
    static final int DIARY = 3; // older diaries hold no books or other ones, so they are read again
    private static final long OVERLAP = 600000; // records this much older than the newest known one are looked at again

    /** Reads the player's money records, newest first, back to a time. True if it got there or to the very first one. */
    boolean moneyRecords(String userId, long since, int pages, List<JSONObject> out) throws IOException, JSONException {
        String cur = null;
        JSONArray types = new JSONArray();
        for (String t : PAYS) types.put(t);
        for (int page = 0; page < pages; page++) {
            if (page > 0) breathe();
            JSONObject in = new JSONObject().put("limit", 100).put("userId", userId).put("transactionType", types);
            if (cur != null) in.put("cursor", cur);
            JSONObject d = (JSONObject) call("transaction.getPaginatedTransactions", in);
            JSONArray items = d.optJSONArray("items");
            boolean there = false;
            for (int i = 0; items != null && i < items.length(); i++) {
                JSONObject t = items.optJSONObject(i);
                if (t == null) continue;
                if (parseTime(t.optString("createdAt")) < since) there = true; else out.add(t);
            }
            cur = d.isNull("nextCursor") ? null : d.optString("nextCursor", null);
            if (there || cur == null || cur.isEmpty() || items == null || items.length() == 0) return true;
        }
        return false;
    }
    // ---- the cookie ----
    static final String DEV = "6b2da80eb8ca7d81c26d4cde", ARTICLE = "https://app.warera.io/article/6b380fc09f0c15ff6496811c";
    static final long COOKIE_AFTER = 30 * 60000L, ONE_TICK = 35000; // time with the app on screen, and the most one tick can count
    /** Time in use after one more tick. A phone that slept, or a clock that was changed, does not count as use. */
    static long used(long before, long from, long now) { return from <= 0 || now <= from ? before : before + Math.min(now - from, ONE_TICK); }
    /** Whether the player tipped the dev. The game's records name who was paid, not which article. */
    static boolean tipped(List<JSONObject> records, String userId) {
        for (JSONObject t : records) if (t.optString("transactionType").equals("articleTip") && userId.equals(t.optString("buyerId")) && DEV.equals(t.optString("sellerId"))) return true;
        return false;
    }
    /** Whether to ask for a cookie now. done: asked before. unread: the player's tips can be read and have not been yet. closes: when the next snipe worth doing closes, or 0. */
    static boolean cookie(long used, boolean done, String userId, boolean unread, long closes, long now) {
        return used >= COOKIE_AFTER && !done && userId != null && !DEV.equals(userId) && !unread && (closes <= now || closes - now > 10 * 60000L);
    }

    /** Where the next reading has to go back to. */
    static long diarySince(JSONObject diary) { return diary.optInt("v") < DIARY ? 0 : diary.optLong("last") <= 0 ? 0 : diary.optLong("last") - OVERLAP; }

    /** Whether the player only acted for their country or military unit, with its coins. */
    static boolean ours(JSONObject t, String side) { return !t.isNull(side + "MuId") || !t.isNull(side + "CountryId") || !t.isNull(side + "PartyId"); }

    /** Which line of the diary a record belongs to: a good's code, or "gear", "wage", "donation"... */
    static String moneyKind(JSONObject t) {
        String type = t.optString("transactionType");
        return type.equals("trading") ? t.optString("itemCode", "other") : type.equals("itemMarket") ? "gear" : type.isEmpty() ? "other" : type;
    }

    /** The day a time falls on, on this device's clock. */
    static String dayOf(long t) { return new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new java.util.Date(t)); }

    /**
     * Adds records to the diary: {days: {date: {kind: [coins in, coins out, pieces sold, pieces bought]}}, last: time of the newest record,
     * ids: records near that time, from: how far back it goes (0: to the first record), odd: records it could not read}.
     * The buyer pays and the seller is paid: for a wage the worker is the seller, and for a gift the giver is the buyer.
     * A record already counted is not counted again. whole: whether the reading got back to where the last one ended.
     */
    static JSONObject addMoney(JSONObject diary, List<JSONObject> records, String userId, boolean whole, long now) throws JSONException { return addMoney(diary, records, userId, whole, null, 0, now); }
    static JSONObject addMoney(JSONObject diary, List<JSONObject> records, String userId, boolean whole, double[] built, double scrap, long now) throws JSONException {
        diary = diary.optInt("v") < DIARY ? new JSONObject() : new JSONObject(diary.toString()); // a copy, so a failure leaves nothing half done
        JSONObject days = diary.optJSONObject("days") == null ? new JSONObject() : diary.getJSONObject("days");
        java.util.Set<String> seen = new java.util.HashSet<String>();
        Map<String, Long> times = new HashMap<String, Long>();
        JSONArray ids = diary.optJSONArray("ids");
        long last = diary.optLong("last"), since = diarySince(diary), from = diary.optLong("from"), oldest = now;
        for (int i = 0; ids != null && i < ids.length(); i++) seen.add(ids.getJSONArray(i).getString(0));
        List<JSONObject> fresh = new ArrayList<JSONObject>();
        for (JSONObject t : records) {
            long at = parseTime(t.optString("createdAt"));
            if (at <= 0 || at < since) continue;
            oldest = Math.min(oldest, at);
            String id = t.optString("_id");
            if (id.isEmpty() || seen.add(id)) fresh.add(t);
        }
        if (!whole) { // there is a hole: only what comes after it can be trusted to be complete
            from = oldest;
            if (last > 0) { String day = dayOf(oldest); List<String> old = new ArrayList<String>(); java.util.Iterator<String> it = days.keys(); while (it.hasNext()) { String k = it.next(); if (k.compareTo(day) < 0) old.add(k); } for (String k : old) days.remove(k); }
        }
        int odd = diary.optInt("odd");
        JSONArray near = new JSONArray();
        for (JSONObject t : fresh) last = Math.max(last, parseTime(t.optString("createdAt")));
        for (JSONObject t : fresh) {
            long at = parseTime(t.optString("createdAt"));
            if (at >= last - OVERLAP && !t.optString("_id").isEmpty()) near.put(new JSONArray().put(t.optString("_id")).put(at));
            boolean in = userId.equals(t.optString("sellerId")), paid = userId.equals(t.optString("buyerId"));
            if (in && ours(t, "seller") || paid && ours(t, "buyer")) continue;
            double money = t.optDouble("money", 0), n = t.optDouble("quantity", 1);
            if (in && paid || t.has("money") && money == 0) continue; // nothing changes hands
            if (!in && !paid || !(money > 0)) { odd++; continue; }
            String day = dayOf(at), kind = moneyKind(t);
            if (!days.has(day)) days.put(day, new JSONObject());
            JSONObject d = days.getJSONObject(day);
            JSONArray a = d.optJSONArray(kind) == null ? new JSONArray("[0,0,0,0]") : d.getJSONArray(kind);
            d.put(kind, a.put(in ? 0 : 1, a.getDouble(in ? 0 : 1) + money).put(in ? 2 : 3, a.getDouble(in ? 2 : 3) + n));
        }
        for (int i = 0; ids != null && i < ids.length(); i++) if (ids.getJSONArray(i).getLong(1) >= last - OVERLAP) near.put(ids.getJSONArray(i));
        String end = dayOf(now - 62 * DAY);
        List<String> gone = new ArrayList<String>();
        java.util.Iterator<String> it = days.keys();
        while (it.hasNext()) { String k = it.next(); if (k.compareTo(end) < 0) gone.add(k); }
        for (String k : gone) days.remove(k);
        JSONObject books = Books.add(diary.optJSONObject("books"), fresh, userId, built, scrap, now);
        return new JSONObject().put("v", DIARY).put("books", books).put("days", days).put("last", last).put("ids", near).put("from", from).put("odd", odd).put("at", now);
    }

    /** One line of the diary. */
    static final class Flow {
        String kind; double in, out, sold, bought;
        double net() { return in - out; }
    }
    /** The lines of some days, counted back from a day (0 today, 1 yesterday), the largest gain or loss first. */
    static List<Flow> flows(JSONObject diary, int skip, int days, long noon) {
        Map<String, Flow> all = new HashMap<String, Flow>();
        List<Flow> out = new ArrayList<Flow>();
        JSONObject o = diary.optJSONObject("days");
        for (int i = skip; o != null && i < skip + days; i++) {
            JSONObject d = o.optJSONObject(dayOf(noon - i * DAY));
            if (d == null) continue;
            java.util.Iterator<String> it = d.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONArray a = d.optJSONArray(k);
                Flow f = all.get(k);
                if (f == null) { f = new Flow(); f.kind = k; all.put(k, f); out.add(f); }
                f.in += a.optDouble(0); f.out += a.optDouble(1); f.sold += a.optDouble(2); f.bought += a.optDouble(3);
            }
        }
        Collections.sort(out, new Comparator<Flow>() { public int compare(Flow p, Flow q) { return Double.compare(Math.abs(q.net()), Math.abs(p.net())); } });
        return out;
    }


    // ---- alerts ----
    /** Whether a price alert goes off now. It rings once, and again only after the price has moved back by 1%. */
    static boolean rings(JSONObject alert, double price) throws JSONException {
        double v = alert.getDouble("v");
        boolean up = alert.getBoolean("up"), met = up ? price >= v : price <= v, armed = alert.optBoolean("armed", true);
        if (!(price > 0)) return false;
        if (armed && met) { alert.put("armed", false); return true; }
        if (!armed && (up ? price < v * 0.99 : price > v * 1.01)) alert.put("armed", true);
        return false;
    }
    /** Which side a finished good is on: 1 it beats its raw material, -1 it does not, or the side it was on if they are within 1%. */
    static int side(double ratio, int before) { return ratio >= 1.01 ? 1 : ratio <= 0.99 ? -1 : before; }
    // ---- weekly league ----
    /** The league runs from Monday 00:00 to Sunday 24:00 UTC. */
    static long weekStart(long now) { long d = now / DAY; return (d - (d + 3) % 7) * DAY; }

    /** What places 1 to 8 pay compared with the first, from a Level 5 league: 150, 105, 75, 54, 42, 30, 21 and 15 coins. */
    static final double[] LEAGUE_COINS = {1, 0.7, 0.5, 0.36, 0.28, 0.2, 0.14, 0.1}, LEAGUE_CASES = {1, 0.75, 0.5}, LEAGUE_ELITE = {1, 0.5};
    /** First place without a multiplier: coins, cases, elite cases. */
    static final int COINS1 = 150, CASES1 = 16, ELITE1 = 2;
    /**
     * How much a group's level raises its prizes: 5% for every 5 levels above 5. Not published by the game. Worked out from
     * a Level 5 group (no multiplier) and a Level 15 group (shown as x1.10), whose 13 prizes all fit 1.05 x 1.05 and not 1.10.
     */
    static double times(int level) { return level <= 5 ? 1 : Math.pow(1.05, (level - 5) / 5.0); }
    /** The multiplier, unless the coins seen for first place say otherwise. */
    static double times(int level, int coins) { double t = times(level); return coins <= 0 || Math.round(COINS1 * t) == coins ? t : coins / (double) COINS1; }
    /** What a player counts for in the league: the level up to 50, and 3 for each mastery point, one per level above it. */
    static int rating(int level) { return Math.min(50, level) + 3 * Math.max(0, level - 50); }
    /** The likely level of a group from its players' ratings: the average, to the nearest 5. */
    static int groupLevel(List<Rival> group) {
        double sum = 0; int n = 0;
        for (Rival r : group) if (r.p != null && r.p.level > 0) { sum += rating(r.p.level); n++; }
        return n == 0 ? 5 : (int) Math.max(5, 5 * Math.round(sum / n / 5));
    }
    static int prize(double first, double[] shares, int place) { return place < 1 || place > shares.length ? 0 : (int) Math.round(first * shares[place - 1]); }

    /** Share of full health one cooked fish gives back, the most any food does. */
    static final double FOOD = 0.2;
    /** Hits a player could make until a time by spending all health and food, refills included. */
    static int hitsUntil(Player p, long now, long end) {
        double h = p.healthAt(now) + p.regen * hourMarks(now, end);
        if (p.bars[2] != null) h += (p.barAt(2, now) + p.bars[2][2] * hourMarks(now, end)) * FOOD * p.maxHealth;
        return (int) Math.floor(h / p.healthPerHit());
    }

    /** The first hour at which a player's health and food are enough for some damage, or 0 if not before the end. */
    static long enoughAt(Player p, long damage, long now, long end) {
        for (long t = now; t <= end; t = (t / HOUR + 1) * HOUR) if (hitsUntil(p, now, t) * p.perHit() >= damage) return t;
        return 0;
    }

    /** One player in the league group. */
    static final class Rival {
        String id, name; Player p; double week, pace; /* damage per millisecond */ long at;
        JSONObject gear; boolean me;
        double at(long now, long t) { return week + pace * Math.max(0, t - now); }
        double most(long now, long end) { return week + (p == null ? 0 : hitsUntil(p, now, end) * p.perHit()); }
    }

    /** Damage per millisecond: over the last day if readings go back at least 12 hours, or else since the week or the account began. */
    static double pace(JSONArray readings, double week, long now, long created) {
        for (int i = 0; readings != null && i < readings.length(); i++) {
            JSONArray r = readings.optJSONArray(i);
            long age = r == null ? 0 : now - r.optLong(0);
            if (age <= DAY + HOUR && age >= 12 * HOUR && r.optLong(0) >= weekStart(now)) return Math.max(0, week - r.optDouble(1)) / age;
        }
        return week / Math.max(6 * HOUR, now - Math.max(weekStart(now), created));
    }
    /** Keeps about one reading an hour for a day. */
    static JSONArray addWeekReading(JSONArray before, double week, long now) throws JSONException {
        JSONArray out = new JSONArray();
        long last = 0;
        for (int i = 0; before != null && i < before.length(); i++) {
            JSONArray r = before.getJSONArray(i);
            if (r.getLong(0) < weekStart(now) || now - r.getLong(0) > DAY + HOUR) continue;
            out.put(r); last = r.getLong(0);
        }
        if (now - last >= HOUR - 60000) out.put(new JSONArray().put(now).put(week));
        return out;
    }

    /** Best first. */
    static void rank(List<Rival> group) {
        Collections.sort(group, new Comparator<Rival>() { public int compare(Rival p, Rival q) { return Double.compare(q.week, p.week); } });
    }
    static final int NOW = 0, AT_PACE = 1, AT_MOST = 2;
    /**
     * Damage the player still has to do for a place. NOW: to be there this moment. AT_PACE: to be there at the end if
     * everyone else keeps their pace. AT_MOST: to be there at the end whatever the others do with their health and food.
     */
    static long forPlace(List<Rival> group, int place, int how, long now, long end) {
        List<Double> others = new ArrayList<Double>();
        double mine = 0;
        for (Rival r : group) if (r.me) mine = r.week; else others.add(how == NOW ? r.week : how == AT_PACE ? r.at(now, end) : r.most(now, end));
        Collections.sort(others, Collections.reverseOrder());
        return place > others.size() ? 0 : (long) Math.max(0, Math.floor(others.get(place - 1) - mine) + 1);
    }
    static int place(List<Rival> group) {
        int n = 1; double mine = 0;
        for (Rival r : group) if (r.me) mine = r.week;
        for (Rival r : group) if (!r.me && r.week > mine) n++;
        return n;
    }
    /** When two players meet at their paces, or 0 if they do not before the end. */
    static long meet(Rival ahead, Rival behind, long now, long end) {
        double closing = behind.pace - ahead.pace;
        if (closing <= 0) return 0;
        double t = (ahead.week - behind.week + 1) / closing;
        return t > end - now ? 0 : now + (long) Math.max(0, t);
    }
    /** How dangerous a player behind is: DANGER passes at the current paces, WATCH could with all health and food, SAFE cannot. */
    static int threat(Rival me, Rival other, long now, long end) {
        return other.week > me.week ? CHECKING : meet(me, other, now, end) > 0 ? DANGER : other.most(now, end) > me.week ? WATCH : SAFE;
    }

    /** The player with exactly this name, a profile link or an id: {id, name}, or null. */
    String[] rival(String text) throws IOException, JSONException {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?:^|/)([0-9a-f]{24})(?:$|[/?#])").matcher(text);
        if (m.find()) {
            Object u = call("user.getUserLite", new JSONObject().put("userId", m.group(1)));
            return u instanceof JSONObject ? new String[]{m.group(1), ((JSONObject) u).optString("username")} : null;
        }
        for (String[] one : search(text, text)) if (one[1].equalsIgnoreCase(text)) return one;
        return null;
    }
    /** Words on the game's League page that are not players. */
    private static final java.util.Set<String> PAGE = new java.util.HashSet<String>(java.util.Arrays.asList(("weekly league|league|leagues|level|account|home|skills|missions|milestones|transac|transac.|transactions|companies|articles|referrals|logs|inventory|mu|battles|market|"
            + "citizen since|last connection|now|summary|copy|copy text|select all|search|share|translate|listen|rewards of this group, raised by its level and|mastery|mastery.").split("\\|")));
    private static final String AMOUNT = "[x\u00d7]?[0-9][0-9.,]*[kKmM]?|(?:[0-9]+[dhms])+", DATE = "(?i)(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]* [0-9]{1,2}(?:, ?[0-9]{4})?|[0-9]{1,2}:[0-9]{2}.*";

    /** The players in text copied from the League page, however the text reader broke up its lines, without the player. */
    static List<String> pasted(String text, String me) {
        String t = text.replace('\r', '\n').replace('\u00a0', ' ');
        int from = t.toLowerCase(Locale.ENGLISH).indexOf("weekly league");
        if (from >= 0) t = t.substring(from);
        List<String> out = new ArrayList<String>();
        for (String line : t.split("[\\n\\t]+")) {
            boolean ranked = line.matches("\\s*#\\s?[0-9]{1,2}\\s+\\S.*");
            String s = line.replaceFirst("^\\s*#\\s?[0-9]{1,2}(?=\\s|$)", "").trim();
            if (PAGE.contains(s.toLowerCase(Locale.ENGLISH)) || s.matches(DATE) || s.matches("(?i)level\\s*[0-9]+.*")) continue;
            StringBuilder name = new StringBuilder();
            String small = ""; // a name of two letters, if nothing longer follows
            for (String w : s.split("\\s+")) {
                w = w.replaceAll("^[^\\p{L}\\p{N}_.\\-]+|[^\\p{L}\\p{N}_.\\-]+$", "");
                boolean first = name.length() == 0;
                if (w.isEmpty() || w.matches(AMOUNT) && !(ranked && first && w.matches("[0-9]+"))) { if (!first) break; continue; }
                if (first && w.length() < 3 && s.indexOf(' ') > 0) { if (small.isEmpty() && w.length() == 2) small = w; continue; } // a flag or picture read as letters
                name.append(first ? "" : " ").append(w);
            }
            String n = name.length() == 0 && ranked ? small : name.toString();
            if (n.length() < (ranked ? 2 : 3) || n.equalsIgnoreCase(me) || PAGE.contains(n.toLowerCase(Locale.ENGLISH)) || out.contains(n) || out.size() >= 15) continue;
            out.add(n);
        }
        return out;
    }
    /** The group level in copied text, or 0. */
    static int pastedLevel(String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)\\blevel\\s*([0-9]{1,3})\\b").matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** Splits typed or pasted names. */
    static List<String> names(String text) {
        List<String> out = new ArrayList<String>();
        for (String s : text.split("[,;\\n\\t]+")) { s = s.trim().replaceFirst("^#\\d+\\s+", ""); if (!s.isEmpty() && !out.contains(s) && out.size() < 15) out.add(s); }
        return out;
    }

    // ---- how safe a held prize is ----
    static final int CHECKING = 0, SAFE = 1, WATCH = 2, DANGER = 3;
    private static final long PACE = 90000; // shortest time between two readings that says anything about pace

    /**
     * How close the player is to losing a held prize. The ranking must be read down past the last prize of that rarity.
     * cush: players who must pass before it is lost. gap: damage the next one needs. upN, up: places that can be gained and
     * the damage for it. gain: players who pass by closing time at their pace. lost: when enough of them have passed, or 0.
     * risk is one of the four above. It is never SAFE while enough players are within a few hits (few, in damage). Pace compares with a reading from up to about 12 minutes ago, kept in the result.
     */
    static JSONObject guard(List<Entry> ranking, String userId, long now, long closes, double few, JSONObject before) throws JSONException {
        int me = -1, cushion = 1;
        for (int i = 0; i < ranking.size() && me < 0; i++) if (ranking.get(i).user.equals(userId)) me = i;
        JSONObject o = new JSONObject();
        if (me < 0) return o;
        Entry own = ranking.get(me);
        for (int i = me + 1; i < ranking.size(); i++) if (rarity(ranking.get(i).code) >= rarity(own.code)) cushion++;
        List<Entry> below = ranking.subList(me + 1, Math.min(ranking.size(), me + 1 + Math.max(60, cushion + 20)));
        int up = Math.min(5, me);
        o.put("cush", cushion).put("gap", below.isEmpty() ? -1 : (long) (own.value - below.get(0).value) + 1)
                .put("upN", up).put("up", up == 0 ? 0 : (long) (ranking.get(me - up).value - own.value) + 1);

        JSONObject v = new JSONObject();
        for (Entry e : below) v.put(e.user, e.value);
        JSONObject read = new JSONObject().put("at", now).put("v", v).put("low", below.isEmpty() ? 0 : below.get(below.size() - 1).value);
        JSONObject base = before == null ? null : before.optJSONObject("base"), last = before == null ? null : before.optJSONObject("last");
        if (base == null) base = read;
        else if (now - base.getLong("at") > 12 * 60000L && last != null && now - last.getLong("at") >= PACE) base = last;
        o.put("base", base).put("last", read);

        int near = 0;
        for (Entry e : below) if (own.value - e.value < few) near++;
        o.put("near", near);
        long dt = now - base.getLong("at"), left = Math.max(0, closes - now);
        if (dt < PACE) { // no pace yet, so keep what an earlier reading said if the place is the same
            boolean same = before != null && before.optInt("cush") == cushion && before.optInt("risk") != CHECKING;
            return o.put("risk", same ? before.getInt("risk") : CHECKING).put("lost", same ? before.optLong("lost") : 0).put("gain", same ? before.optInt("gain") : 0);
        }
        List<Double> passes = new ArrayList<Double>(); // time until each player below passes, at their pace since the base reading
        JSONObject then = base.getJSONObject("v");
        for (Entry e : below) {
            double was = then.has(e.user) ? then.getDouble(e.user) : Math.min(e.value, base.getDouble("low")); // came from further down
            double pace = (e.value - was) / dt;
            if (pace > 0) passes.add((own.value - e.value + 1) / pace);
        }
        Collections.sort(passes);
        int gaining = 0;
        for (double t : passes) if (t <= left) gaining++;
        double lost = passes.size() >= cushion ? passes.get(cushion - 1) : Double.MAX_VALUE;
        // A round can run past its earliest closing time, so a loss soon after it still needs watching.
        int risk = lost <= left ? DANGER : cushion <= 2 || near >= cushion || gaining * 2 >= cushion || lost <= left * 1.5 ? WATCH : SAFE;
        return o.put("risk", risk).put("lost", lost < 7 * 24 * 3600000.0 ? now + (long) lost : 0).put("gain", gaining);
    }

    /** How often a prize the player holds is checked. */
    static long watchEvery(long closesIn) { return closesIn <= HOUR ? AGAIN : HOUR; }

    /**
     * The damage ranking of a battle's current round, or of the whole battle, down to the last prize worth showing.
     * Prizes get more common further down, so reading stops at the first page that ends below minRarity.
     */
    List<Entry> ranking(Battle b, boolean whole, String userId, int minRarity, Own own) throws IOException, JSONException { return ranking(b, whole, userId, minRarity, own, Long.MAX_VALUE, null); }

    /** One list read during this round: how far down, for how much damage, and what it said. */
    private static final class Seen { int depth; long reach; List<Entry> list; }
    private final Map<String, Seen> seen = new HashMap<String, Seen>();

    /**
     * The same for a player who would spend at most some damage. Everyone far above that does not matter, so the next
     * reading starts from the last page that is still above it. marks holds {list: {c: the game's own cursor for that
     * page, v: damage of the last player before it}}. Damage only ever goes up, so nobody in reach can be before it.
     */
    List<Entry> ranking(Battle b, boolean whole, String userId, int minRarity, Own own, long reach, JSONObject marks) throws IOException, JSONException {
        String k = (whole ? "b" : "r") + (whole ? b.id : b.roundId);
        Seen was = marks == null ? null : seen.get(k);
        if (was != null && was.depth <= minRarity && was.reach >= reach) return new ArrayList<Entry>(was.list);
        boolean near = marks != null && reach < Long.MAX_VALUE;
        JSONObject mark = near ? marks.optJSONObject(k) : null;
        List<Object[]> pages = new ArrayList<Object[]>(); // {cursor of a page, damage of the last player before it}
        List<Entry> out = null;
        if (mark != null && mark.optDouble("v") > own.damage(b.id) + reach) {
            out = pages(b, whole, userId, minRarity, own, mark.getString("c"), pages);
            pages.add(0, new Object[]{mark.getString("c"), mark.getDouble("v")});
        }
        if (out == null) out = pages(b, whole, userId, minRarity, own, null, pages);
        if (near) {
            double mine = 0;
            for (Entry e : out) if (e.user.equals(userId)) mine = e.value;
            marks.remove(k);
            for (Object[] p : pages) if ((Double) p[1] > 1.1 * (mine + reach)) marks.put(k, new JSONObject().put("c", p[0]).put("v", p[1]));
        }
        if (marks == null) return out;
        Seen now = new Seen();
        now.depth = minRarity; now.reach = reach; now.list = new ArrayList<Entry>(out);
        seen.put(k, now);
        return out;
    }

    private List<Entry> pages(Battle b, boolean whole, String userId, int minRarity, Own own, String cur, List<Object[]> pages) throws IOException, JSONException {
        List<Entry> out = new ArrayList<Entry>();
        boolean me = false, prizesDone = false;
        int extra = 0;
        for (int page = 0; page < 40; page++) {
            JSONObject d = (JSONObject) call("battleRanking.getRanking", rankInput(whole ? "battleId" : "roundId", whole ? b.id : b.roundId, cur));
            int from = out.size();
            addEntries(d, out);
            for (int i = from; i < out.size(); i++) if (out.get(i).user.equals(userId)) me = true;
            cur = d.isNull("nextCursor") ? null : d.optString("nextCursor", null);
            if (cur == null || cur.isEmpty() || out.size() == from) return out;
            pages.add(new Object[]{cur, out.get(out.size() - 1).value});
            if (!prizesDone && rarity(out.get(out.size() - 1).code) < Math.max(1, minRarity)) prizesDone = true;
            if (!prizesDone) continue;
            if (me) return out;
            // The player is below the prizes, or has not fought here at all.
            if (extra == 0) {
                double dealt = own.damage(b.id);
                if (!(dealt > 0)) return out;
                if (whole) {
                    Entry mine = new Entry();
                    mine.user = userId; mine.value = dealt;
                    out.add(mine);
                    return out;
                }
            }
            if (++extra > 5) return out; // round damage is only listed in the ranking itself
        }
        return out;
    }

    Player player(String id, long now) throws IOException, JSONException {
        return Player.parse((JSONObject) call("user.getUserById", new JSONObject().put("userId", id)), now);
    }

    /** Players matching a typed name as {id, name, country}. An exact match comes back alone; otherwise close names. */
    List<String[]> findPlayers(String typed) throws IOException, JSONException {
        List<String[]> out = search(typed, typed);
        if (out.isEmpty() && typed.length() > 5) out = search(typed.substring(0, Math.max(4, typed.length() - 3)), typed);
        return out;
    }

    private List<String[]> search(String text, String exact) throws IOException, JSONException {
        List<String[]> out = new ArrayList<String[]>();
        JSONObject d = (JSONObject) call("search.searchAnything", new JSONObject().put("searchText", text));
        JSONArray ids = d.optJSONArray("userIds");
        for (int i = 0; ids != null && i < Math.min(text.length() < 4 ? 20 : 8, ids.length()); i++) {
            String id = ids.getString(i);
            Object u = call("user.getUserLite", new JSONObject().put("userId", id));
            if (!(u instanceof JSONObject)) continue;
            String[] one = {id, ((JSONObject) u).optString("username"), ((JSONObject) u).optString("country")};
            if (exact.equalsIgnoreCase(one[1])) { out.clear(); out.add(one); return out; }
            out.add(one);
        }
        return out;
    }

    // ---- copies from another device: only what fits the app's own records is taken ----
    /** Two growth histories as one, in order of time and thinned like any other. */
    static JSONArray mergeReadings(JSONArray here, JSONArray more, long now) throws JSONException {
        java.util.TreeMap<Long, double[]> all = new java.util.TreeMap<Long, double[]>();
        for (JSONArray from : new JSONArray[]{more, here}) for (int i = 0; from != null && i < from.length(); i++) {
            JSONArray r = from.optJSONArray(i);
            long t = r == null ? 0 : r.optLong(0);
            if (t <= 0 || t > now || r.length() < 2) continue;
            double[] f = new double[GROWN.length];
            for (int k = 0; k < f.length; k++) { double v = r.optDouble(k + 1, 0); f[k] = Math.abs(v) < 1e15 ? v : 0; }
            all.put(t, f);
        }
        if (all.isEmpty()) return new JSONArray();
        long last = all.lastKey();
        double[] end = all.remove(last);
        JSONArray rest = new JSONArray();
        for (Map.Entry<Long, double[]> e : all.entrySet()) {
            long t = e.getKey();
            JSONArray r = new JSONArray().put(t);
            for (double v : e.getValue()) r.put(v);
            rest.put(r);
        }
        return addReading(rest, last, end);
    }

    /** A piece of gear from a copy, or null. */
    private static JSONObject goodPiece(JSONObject o, String key) throws JSONException {
        if (o == null || !isGear(o.optString("i")) || !o.optString(key).matches("[0-9A-Za-z/_-]{1,60}")) return null;
        JSONArray st = new JSONArray(), was = o.optJSONArray("st");
        for (int i = 0; was != null && i < was.length() && i < 2; i++) st.put(Math.max(0, Math.min(9999, was.optInt(i))));
        JSONObject out = new JSONObject().put(key, o.getString(key)).put("i", o.getString("i")).put("s", Math.max(0, Math.min(100, o.optInt("s", 100)))).put("st", st);
        return o.has("w") ? out.put("w", o.optBoolean("w")) : out;
    }

    /** Two battle logs as one. Of a battle in both, the later reading counts. At most 400, the newest. */
    static JSONObject mergeFights(JSONObject here, JSONObject more) throws JSONException {
        java.util.Iterator<String> it = more == null ? new JSONObject().keys() : more.keys();
        while (it.hasNext()) {
            String id = it.next();
            JSONObject o = more.optJSONObject(id), mine = here.optJSONObject(id);
            if (o == null || !id.matches("[0-9a-f]{24}") || o.optLong("at") <= 0 || mine != null && mine.optLong("read") >= o.optLong("read")) continue;
            JSONObject f = new JSONObject().put("t", o.optString("t").length() > 90 ? "" : o.optString("t")).put("done", o.optBoolean("done"));
            for (String k : new String[]{"hits", "c1", "c2", "ph"}) f.put(k, Math.max(0, o.optInt(k)));
            for (String k : new String[]{"dmg", "money", "cost", "hp", "pd", "pa"}) { double v = o.optDouble(k, 0); f.put(k, v >= 0 && v < 1e15 ? v : 0); }
            for (String k : new String[]{"at", "read", "ended"}) if (o.optLong(k) > 0) f.put(k, o.optLong(k));
            JSONArray loot = new JSONArray(), was = o.optJSONArray("loot");
            for (int i = 0; was != null && i < was.length(); i++) { JSONObject g = goodPiece(was.optJSONObject(i), "id"); if (g != null) loot.put(g); }
            JSONObject said = o.optJSONObject("pr"), good = new JSONObject();
            java.util.Iterator<String> key = said == null ? good.keys() : said.keys();
            while (key.hasNext() && good.length() < 60) {
                String k = key.next();
                JSONObject q = said.optJSONObject(k);
                if (q != null && k.matches("[br][0-9a-f]{24}") && isGear(q.optString("i"))) good.put(k, new JSONObject().put("i", q.optString("i")).put("r", Math.max(0, Math.min(3, q.optInt("r")))));
            }
            if (good.length() > 0) f.put("pr", good);
            here.put(id, f.put("loot", loot));
        }
        List<long[]> ages = new ArrayList<long[]>();
        it = here.keys();
        while (it.hasNext()) { JSONObject o = here.optJSONObject(it.next()); ages.add(new long[]{o == null ? 0 : o.optLong("at")}); }
        if (ages.size() <= 400) return here;
        Collections.sort(ages, new Comparator<long[]>() { public int compare(long[] a, long[] b) { return Long.compare(b[0], a[0]); } });
        long oldest = ages.get(399)[0];
        it = here.keys();
        while (it.hasNext()) { JSONObject o = here.optJSONObject(it.next()); if (o == null || o.optLong("at") < oldest) it.remove(); }
        return here;
    }

    /** Gear added by hand, from both. */
    static JSONArray mergeItems(JSONArray here, JSONArray more) throws JSONException {
        java.util.Set<String> known = new java.util.HashSet<String>();
        for (int i = 0; i < here.length(); i++) known.add(here.getJSONObject(i).optString("k"));
        for (int i = 0; more != null && i < more.length() && here.length() < 500; i++) {
            JSONObject o = goodPiece(more.optJSONObject(i), "k");
            if (o != null && known.add(o.getString("k"))) here.put(o);
        }
        return here;
    }

    static JSONArray goodPrices(JSONArray a) throws JSONException {
        JSONArray out = new JSONArray();
        for (int i = 0; a != null && i < a.length() && out.length() < 30; i++) {
            JSONObject o = a.optJSONObject(i);
            double v = o == null ? 0 : o.optDouble("v", 0);
            if (v > 0 && v < 1e9 && o.optString("i").matches("[0-9A-Za-z]{1,40}")) out.put(new JSONObject().put("i", o.getString("i")).put("up", o.optBoolean("up")).put("v", v).put("armed", o.optBoolean("armed", true)));
        }
        return out;
    }

    /** The names in a copied league, if it is this week's. */
    static List<String> rivalNames(JSONObject league, long week) {
        List<String> out = new ArrayList<String>();
        if (league == null || league.optLong("week") != week) return out;
        JSONArray known = league.optJSONArray("rivals"), ask = league.optJSONArray("ask");
        for (int i = 0; known != null && i < known.length(); i++) if (known.optJSONObject(i) != null) out.add(known.optJSONObject(i).optString("name"));
        for (int i = 0; ask != null && i < ask.length(); i++) out.add(ask.optString(i));
        List<String> good = new ArrayList<String>();
        for (String n : out) for (String s : names(n)) if (s.length() <= 60 && !good.contains(s) && good.size() < 15) good.add(s);
        return good;
    }

    /** The player's own API key, or null. Sent only to the game's API, and never written to messages or logs. */
    static volatile String apiKey;
    static volatile boolean keyRefused;
    static String keyGoesTo = API; // changed only by the tests

    static final class NotFound extends IOException { NotFound() { super("The game has no such record"); } }
    /** The game would not accept the key, or the request needs one. */
    static final class KeyNeeded extends IOException { KeyNeeded() { super("The game refused the request"); } }

    static boolean validKey(String k) { return k != null && k.matches("[\\x21-\\x7e]{8,400}"); }

    /** Requests always left unused, because the game itself shares the same limit. */
    static final int RESERVE = 20;

    /**
     * Time between requests. Quick while most of the game's allowance is unused, then spread over what is left of it.
     * One a second if the game does not say what the allowance is.
     */
    static long gap(long limit, long left, long resetMs) {
        if (limit <= 0 || left < 0) return 1000;
        if (left > limit * 0.4) return 250;
        return Math.max(250, Math.min(3000, resetMs / Math.max(1, left - RESERVE)));
    }

    /** Bytes received since the app's process started, as sent over the network. */
    static final java.util.concurrent.atomic.AtomicLong received = new java.util.concurrent.atomic.AtomicLong();

    private static InputStream counted(InputStream in) {
        return new java.io.FilterInputStream(in) {
            @Override public int read() throws IOException { int b = super.read(); if (b >= 0) received.incrementAndGet(); return b; }
            @Override public int read(byte[] b, int off, int len) throws IOException { int n = super.read(b, off, len); if (n > 0) received.addAndGet(n); return n; }
        };
    }

    /** Never asks the same thing twice during one refresh. */
    static Http remember(final Http http) {
        final Map<String, String> known = new HashMap<String, String>();
        return new Http() {
            public String get(String url) throws IOException {
                String s = known.get(url);
                if (s == null) { s = http.get(url); known.put(url, s); }
                return s;
            }
        };
    }

    /** Paces requests, and stops well before the game's own limit. */
    static final Net NET = new Net();
    static final class Net implements Http {
        private long last, blockedUntil, limit, left = -1, resetAt;
        private long header(HttpURLConnection c, String name) {
            try { return Long.parseLong(c.getHeaderField(name).trim()); } catch (Exception e) { return -1; }
        }
        public String get(String url) throws IOException { return get(url, false); }
        /** For the background: at most one request every two seconds, leaving half the allowance unused. */
        String gently(String url) throws IOException { return get(url, true); }
        private synchronized String get(String url, boolean slow) throws IOException {
            String key = keyRefused || !url.startsWith(keyGoesTo) ? null : apiKey;
            try { return get(url, key, slow); }
            catch (KeyNeeded e) {
                if (key == null) throw e;
                keyRefused = true; // carry on without it: most requests do not need one
                return get(url, null, slow);
            }
        }
        private String get(String url, String key, boolean slow) throws IOException {
            long now = System.currentTimeMillis();
            if (now < blockedUntil) throw new LimitReached(blockedUntil - now);
            if (slow && now < resetAt && left >= 0 && left < limit / 2) throw new LimitReached(resetAt - now);
            long gap = now >= resetAt ? gap(limit, limit > 0 ? limit : -1, 0) : gap(limit, left, resetAt - now);
            if (slow) gap = Math.max(gap, 2000);
            try { Thread.sleep(Math.max(0, Math.min(gap, last + gap - now))); } catch (InterruptedException e) { throw new IOException("Stopped"); }
            last = System.currentTimeMillis();
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(12000);
            c.setInstanceFollowRedirects(false); // the key must not follow a redirect elsewhere
            if (key != null) c.setRequestProperty("X-API-Key", key);
            c.setRequestProperty("User-Agent", "LootAlerts/5.9.1 (personal Android app)");
            c.setRequestProperty("Accept-Encoding", "gzip"); // asked for by hand, so the real size can be counted
            boolean read = false;
            try {
                int code = c.getResponseCode();
                left = header(c, "ratelimit-remaining");
                long reset = Math.max(header(c, "ratelimit-reset"), header(c, "retry-after"));
                limit = Math.max(0, header(c, "ratelimit-limit"));
                resetAt = System.currentTimeMillis() + (reset > 0 ? Math.min(reset, 900) : 60) * 1000;
                if (code == 401 || code == 403) throw new KeyNeeded();
                if (code == 429 || (left >= 0 && left < RESERVE)) blockedUntil = System.currentTimeMillis() + (reset > 0 ? Math.min(reset, 900) : 60) * 1000;
                if (code == 429) throw new LimitReached(Math.max(1000, blockedUntil - System.currentTimeMillis()));
                if (code == 404) {
                    InputStream e = c.getErrorStream();
                    if (e != null) { byte[] b = new byte[2048]; while (e.read(b) > 0) { } e.close(); read = true; } // keeps the connection open
                    throw new NotFound();
                }
                if (code != 200) throw new IOException("The game server answered " + code);
                InputStream in = counted(c.getInputStream());
                if ("gzip".equalsIgnoreCase(c.getContentEncoding())) in = new java.util.zip.GZIPInputStream(in, 8192);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); // the connection stays open for the next request, which saves setting up a new one
                read = true;
                return out.toString("UTF-8");
            } finally { if (!read) c.disconnect(); }
        }
    }
}
