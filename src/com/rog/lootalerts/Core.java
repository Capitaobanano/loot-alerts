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
        int attPoints, defPoints;
        long closesAt;          // earliest moment the round can end
        long battleClosesAt;    // earliest moment the whole battle can end
        boolean battleMayEnd;   // this round can also finish the whole battle
        String link() { return LINK + id; }
    }

    static final class Entry { String user, code; double value; }

    static final class Prize {
        int rarity; String code; long extra; boolean wholeBattle;
        String label() { return RARITY[rarity] + " " + itemName(code); }
    }

    /** A player's public combat stats, and what they mean in hits. */
    static final class Player {
        String id, name;
        int level;
        double attack, precision, crit, critDamage, armor, dodge, health, maxHealth, regen;
        long at; // when the health figure was true

        static Player parse(JSONObject u, long now) throws JSONException {
            JSONObject s = u.getJSONObject("skills");
            Player p = new Player();
            p.id = u.getString("_id");
            p.name = u.optString("username");
            JSONObject lv = u.optJSONObject("leveling");
            p.level = lv == null ? 0 : lv.optInt("level");
            p.attack = s.getJSONObject("attack").getDouble("total");
            p.precision = total(s, "precision") / 100;
            p.crit = total(s, "criticalChance") / 100;
            p.critDamage = total(s, "criticalDamages") / 100;
            p.armor = capped(s, "armor");
            p.dodge = capped(s, "dodge");
            JSONObject h = s.getJSONObject("health");
            p.health = h.optDouble("currentBarValue", 0);
            p.maxHealth = h.optDouble("total", 100);
            p.regen = h.optDouble("hourlyBarRegen", p.maxHealth / 10);
            long t = parseTime(u.optString("updatedAt"));
            p.at = t > 0 && t < now ? t : now;
            return p;
        }
        private static double total(JSONObject s, String k) { JSONObject o = s.optJSONObject(k); return o == null ? 0 : o.optDouble("total", 0); }
        private static double capped(JSONObject s, String k) {
            JSONObject o = s.optJSONObject(k);
            if (o == null) return 0;
            double t = o.optDouble("total", 0);
            return o.optDouble("totalAfterSoftCap", 100 * t / (t + 40)) / 100;
        }

        /** Average damage of one hit, before any battle bonus. A miss still deals half. */
        double perHit() {
            double hit = Math.min(1, precision);
            return attack * (hit * (1 + Math.min(1, crit) * critDamage) + (1 - hit) * 0.5);
        }
        double healthPerHit() { return 10 * (1 - armor) * (1 - dodge); }
        double healthAt(long t) { return Math.min(maxHealth, health + regen * Math.max(0, t - at) / 3600000.0); }
        int hitsAt(long t) { return (int) Math.floor(healthAt(t) / healthPerHit()); }
        int hitsFor(long damage) { return (int) Math.max(1, Math.ceil(damage / Math.max(1, perHit()))); }
        String hitsText(long damage) {
            if (damage <= attack * 0.5) return "1 hit is enough";
            int n = hitsFor(damage);
            return n == 1 ? "about 1 hit" : "about " + n + " hits";
        }

        JSONObject save() throws JSONException {
            return new JSONObject().put("id", id).put("name", name).put("level", level).put("attack", attack)
                    .put("precision", precision).put("crit", crit).put("critDamage", critDamage).put("armor", armor)
                    .put("dodge", dodge).put("health", health).put("maxHealth", maxHealth).put("regen", regen).put("at", at);
        }
        static Player load(String json) {
            try {
                JSONObject o = new JSONObject(json);
                Player p = new Player();
                p.id = o.getString("id"); p.name = o.getString("name"); p.level = o.getInt("level");
                p.attack = o.getDouble("attack"); p.precision = o.getDouble("precision"); p.crit = o.getDouble("crit");
                p.critDamage = o.getDouble("critDamage"); p.armor = o.getDouble("armor"); p.dodge = o.getDouble("dodge");
                p.health = o.getDouble("health"); p.maxHealth = o.getDouble("maxHealth"); p.regen = o.getDouble("regen"); p.at = o.getLong("at");
                return p;
            } catch (Exception e) { return null; }
        }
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

    static int pointsPerTick(int leader) { return leader >= 200 ? 3 : leader >= 100 ? 2 : 1; }

    static int ticksLeft(int leader) {
        int n = 0;
        while (leader < GOAL) { leader += pointsPerTick(leader); n++; }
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
            x.attacker = name(countries, a.optString("country"));
            x.defender = name(countries, d.optString("country"));
            x.attPoints = ra.optInt("points");
            x.defPoints = rd.optInt("points");
            int leader = Math.max(x.attPoints, x.defPoints);
            JSONObject live = r.optJSONObject("live");
            long next = live == null ? 0 : parseTime(live.optString("nextTickAt"));
            if (next < now - TICK_MS) next = now + TICK_MS / 2;
            x.closesAt = next + (ticksLeft(leader) - 1) * TICK_MS;
            int need = b.optInt("roundsToWin", 2) - 1;
            int ta = ticksLeft(x.attPoints) + Math.max(0, need - a.optInt("wonRoundsCount")) * ticksLeft(0);
            int td = ticksLeft(x.defPoints) + Math.max(0, need - d.optInt("wonRoundsCount")) * ticksLeft(0);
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

    Map<String, String> countries() throws IOException, JSONException {
        Object data = call("country.getAllCountries", new JSONObject());
        Map<String, String> m = new HashMap<String, String>();
        if (data instanceof JSONArray) {
            JSONArray a = (JSONArray) data;
            for (int i = 0; i < a.length(); i++) addCountry(m, a.optJSONObject(i));
        } else if (data instanceof JSONObject) {
            JSONObject o = (JSONObject) data;
            java.util.Iterator<String> it = o.keys();
            while (it.hasNext()) addCountry(m, o.optJSONObject(it.next()));
        }
        return m;
    }
    private static void addCountry(Map<String, String> m, JSONObject c) {
        if (c != null && !c.optString("_id").isEmpty()) m.put(c.optString("_id"), c.optString("name", "Unknown"));
    }

    List<Battle> battles(Map<String, String> countries, long now) throws IOException, JSONException {
        JSONArray all = new JSONArray();
        String cur = null;
        for (int page = 0; page < 6; page++) {
            JSONObject in = new JSONObject().put("isActive", true).put("limit", 50);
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

    interface Progress { void at(int done, int total); }

    /** One place in a battle where prizes are handed out: a round, or the whole battle. */
    static final class Pool {
        Battle battle; boolean whole;
        List<Entry> ranking = new ArrayList<Entry>();
        boolean failed;
        long closesAt() { return whole ? battle.battleClosesAt : battle.closesAt; }
    }

    /** Reads prize lists one page at a time, soonest to close first. closesBefore 0 means every battle. */
    List<Pool> pools(List<Battle> battles, String userId, long closesBefore, Progress progress) throws JSONException {
        List<Pool> pools = new ArrayList<Pool>();
        for (Battle b : battles) for (int w = 0; w < 2; w++) {
            Pool p = new Pool(); p.battle = b; p.whole = w == 1;
            if (closesBefore == 0 || p.closesAt() <= closesBefore) pools.add(p);
        }
        Collections.sort(pools, new Comparator<Pool>() {
            public int compare(Pool p, Pool q) { return Long.compare(p.closesAt(), q.closesAt()); }
        });
        for (int i = 0; i < pools.size(); i++) {
            Pool p = pools.get(i);
            try { p.ranking = ranking(p.whole ? "battleId" : "roundId", p.whole ? p.battle.id : p.battle.roundId, userId, 0); }
            catch (IOException e) { p.failed = true; }
            if (p.whole && !p.failed) addOwnDamage(p.ranking, p.battle.id, userId);
            if (progress != null) progress.at(i + 1, pools.size());
        }
        return pools;
    }

    /** Ranks below the last prize are not read, so the player's own damage is asked for directly. */
    void addOwnDamage(List<Entry> ranking, String battleId, String userId) throws JSONException {
        for (Entry e : ranking) if (e.user.equals(userId)) return;
        try {
            Entry me = new Entry();
            me.user = userId;
            me.value = battleDamage(battleId, userId);
            if (me.value > 0) ranking.add(me);
        } catch (IOException e) { /* the list still works, it only asks for a little more damage than needed */ }
    }

    /** The prize the player already holds in a ranking, or null. */
    static String held(List<Entry> ranking, String userId) {
        for (Entry e : ranking) if (e.user.equals(userId)) return rarity(e.code) >= 2 ? e.code : null;
        return null;
    }

    /** Starting gear prices by rarity, in coins. The player can change them in Settings. */
    static final int[] GEAR_PRICE = {0, 0, 4, 14, 55, 135, 490};

    /** One thing a factory can make, with what it costs and earns. */
    static final class Good {
        String code, recipe = "";
        double price, work, ingredients, rawRate;
        boolean raw;
        /** Coins earned per point of work when the ingredients are bought at market price. */
        double perWork() { return (price - ingredients) / work; }
        /** What one is worth divided by what it costs: ingredients plus work paid at the raw material's rate. */
        double ratio() { return price / breakEven(); }
        /** The sale price at which making this earns the same as making its raw material. */
        double breakEven() { return raw ? price : ingredients + work * rawRate; }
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
    JSONObject prices() throws IOException, JSONException { return (JSONObject) call("itemTrading.getPrices", new JSONObject()); }

    /** Damage the player has dealt in a whole battle. 0 if none. */
    double battleDamage(String battleId, String userId) throws IOException, JSONException {
        Object d = call("battleLootSummary.getByBattleAndUser", new JSONObject().put("battleId", battleId).put("userId", userId));
        return d instanceof JSONObject ? ((JSONObject) d).optDouble("totalDmg", 0) : 0;
    }

    /**
     * The damage ranking of a round ("roundId") or a battle ("battleId"), down to the last prize.
     * morePages allows a few further pages to look for the player's own damage.
     */
    List<Entry> ranking(String idKey, String id, String userId, int morePages) throws IOException, JSONException {
        List<Entry> out = new ArrayList<Entry>();
        String cur = null;
        for (int page = 0; page < 40; page++) {
            JSONObject d = (JSONObject) call("battleRanking.getRanking", rankInput(idKey, id, cur));
            int from = out.size();
            addEntries(d, out);
            boolean loot = false, me = false;
            for (int i = from; i < out.size(); i++) if (rarity(out.get(i).code) > 0) loot = true;
            for (Entry e : out) if (e.user.equals(userId)) me = true;
            cur = d.isNull("nextCursor") ? null : d.optString("nextCursor", null);
            if (cur == null || cur.isEmpty() || out.size() == from) break;
            if (!loot && (me || morePages-- <= 0)) break;
        }
        return out;
    }

    Player player(String id, long now) throws IOException, JSONException {
        return Player.parse((JSONObject) call("user.getUserById", new JSONObject().put("userId", id)), now);
    }

    /** Players matching a typed name as {id, name}. An exact match comes back alone; otherwise close names. */
    List<String[]> findPlayers(String typed) throws IOException, JSONException {
        List<String[]> out = search(typed, typed);
        if (out.isEmpty() && typed.length() > 5) out = search(typed.substring(0, Math.max(4, typed.length() - 3)), typed);
        return out;
    }

    private List<String[]> search(String text, String exact) throws IOException, JSONException {
        List<String[]> out = new ArrayList<String[]>();
        JSONObject d = (JSONObject) call("search.searchAnything", new JSONObject().put("searchText", text));
        JSONArray ids = d.optJSONArray("userIds");
        for (int i = 0; ids != null && i < Math.min(8, ids.length()); i++) {
            String id = ids.getString(i);
            Object u = call("user.getUserLite", new JSONObject().put("userId", id));
            if (!(u instanceof JSONObject)) continue;
            String[] one = {id, ((JSONObject) u).optString("username")};
            if (exact.equalsIgnoreCase(one[1])) { out.clear(); out.add(one); return out; }
            out.add(one);
        }
        return out;
    }

    /** One request a second at most, and it stops well before the game's own limit. */
    static final Http NET = new Http() {
        private long last, blockedUntil;
        private long header(HttpURLConnection c, String name) {
            try { return Long.parseLong(c.getHeaderField(name).trim()); } catch (Exception e) { return -1; }
        }
        public synchronized String get(String url) throws IOException {
            long now = System.currentTimeMillis();
            if (now < blockedUntil) throw new IOException("Waiting for the game's request limit to reset");
            try { Thread.sleep(Math.max(0, Math.min(1000, last + 1000 - now))); } catch (InterruptedException e) { throw new IOException("Stopped"); }
            last = System.currentTimeMillis();
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", "LootAlerts/1.6 (personal Android app)");
            try {
                int code = c.getResponseCode();
                long left = header(c, "ratelimit-remaining"), reset = Math.max(header(c, "ratelimit-reset"), header(c, "retry-after"));
                if (code == 429 || (left >= 0 && left < 20)) blockedUntil = System.currentTimeMillis() + (reset > 0 ? Math.min(reset, 900) : 60) * 1000;
                if (code == 429) throw new IOException("Too many requests, trying again later");
                if (code != 200) throw new IOException("The game server answered " + code);
                InputStream in = c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close();
                return out.toString("UTF-8");
            } finally { c.disconnect(); }
        }
    };
}
