package com.rog.lootalerts;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The one place that reads the game. It does the same rounds whether the app is open, in the background or closed, and
 * saves what it learns. Screens and the widget only show what is saved, so they never wait for the network. While the
 * app is open it works quickly and starts a new round every minute and a half; otherwise it is slow and leaves half of
 * the game's request allowance alone. Opening the app speeds up a round that is already running.
 */
final class Worker {
    /** Told, on the worker's own thread, that something new is saved. */
    interface Screen { void changed(); }

    private static final Object ROUND = new Object(), BELL = new Object();
    private static final long EVERY = Core.AGAIN, LONGEST = 8 * Scanner.MIN, GLANCE = 20000;
    /** When a round last finished, or 0 if it was cut short. Coming back to the app before the next one is due starts none. */
    private static volatile long done;
    private static volatile boolean cut, back;
    private static long restLeft(long every) { return Math.max(0, Math.min(every, done + every - System.currentTimeMillis())); }
    /** Minutes between rounds on the screen unless chosen in Settings. The web version, left open for hours, sets a longer time. */
    static int usual = 5;
    /** Time between rounds while the app is on the screen, as chosen in Settings. "Never" is a month. */
    static long pace(Context c) { int m = Scanner.prefs(c).getInt("pace", usual); return m <= 0 ? 30 * Core.DAY : m * Scanner.MIN; }
    /** Time until the next round on the screen. */
    static long wait(Context c) { return restLeft(pace(c)); }
    /** The time between rounds was changed. */
    static void paced() { synchronized (BELL) { BELL.notifyAll(); } }
    private static volatile Screen screen;
    private static volatile boolean again, strict, stop;
    private static Thread front;
    /** What it is doing now, or "" between rounds. */
    static volatile String doing = "";

    static boolean inFront() { return screen != null; }
    private static void tell() { Screen s = screen; if (s != null) s.changed(); }

    /** The app is on screen. */
    static void open(Context c, Screen s) {
        final Context app = c.getApplicationContext();
        synchronized (BELL) {
            screen = s;
            back = true;
            if (front != null) { BELL.notifyAll(); return; }
            front = new Thread(new Runnable() { public void run() { rounds(app); } });
            front.start();
        }
    }

    /** The app left the screen. A round that is under way goes on slowly, and Android is asked to let it finish. */
    static void close(Context c, Screen s) {
        synchronized (BELL) {
            if (screen != s) return;
            screen = null;
            BELL.notifyAll();
        }
        if (!doing.isEmpty()) Scanner.finishLater(c);
    }

    /** Something changed that needs new data, such as a filter. hard also reads again what is still fresh. */
    static void wake(boolean hard) {
        synchronized (BELL) { if (hard) strict = true; again = true; BELL.notifyAll(); }
    }

    // ---- one battle, as soon as the player asks ----
    private static volatile String one; // the battle still to be read
    static volatile String checking = ""; // the battle asked for, until it is read
    static volatile String answer = ""; // something to tell the player about it once
    private static volatile Lists lists; // those a round is reading now
    /** Reads one battle before anything else: its score, its prizes and the player's health, about 5 requests. */
    static void check(String link) {
        synchronized (BELL) {
            if (!checking.isEmpty()) return;
            checking = link; one = link;
            BELL.notifyAll();
        }
        tell();
    }
    private static String next() { synchronized (BELL) { String s = one; one = null; return s; } }
    /** On the thread of the round under way, between two of its requests, or else on its own. */
    private static void alone(Context c) {
        String link = next();
        if (link == null) return;
        String was = doing;
        doing = "Checking one battle";
        tell();
        SharedPreferences p = Scanner.prefs(c);
        String user = p.getString("userId", "");
        Scanner.useKey(p);
        try {
            Core core = new Core(Core.patient(Core.NET, null));
            long now = System.currentTimeMillis();
            Core.Player me = Scanner.player(p);
            if (me == null || now - me.at > GLANCE) Scanner.refreshPlayer(c, core, user, now);
            List<Core.Battle> battles = core.battles(Scanner.countries(c, core, now), now);
            Scanner.saveBattles(p, battles, now);
            Lists l = lists;
            if (l == null) l = new Lists(p, battles);
            if (!l.one(c, core, user, battles, link)) answer = "That battle is over";
        } catch (Exception e) { answer = "Could not check that battle: " + why(e); }
        checking = "";
        doing = was;
        Widget.update(c);
        tell();
    }

    private static void rounds(Context c) {
        while (true) {
            boolean look = false, rest = false, ask = false;
            synchronized (BELL) {
                if (!inFront()) { front = null; one = null; checking = ""; return; }
                if (one != null) ask = true;
                else if (again || wait(c) == 0) again = false;
                else if (back) look = true;
                else {
                    rest = true;
                    try { BELL.wait(Math.min(wait(c), Core.HOUR) + 1); } catch (InterruptedException e) { front = null; return; }
                }
                if (!ask) back = false;
            }
            if (ask) { synchronized (ROUND) { alone(c); } continue; }
            if (rest || look && !fought(c)) continue;
            done = System.currentTimeMillis(); // also for a round that ends early, such as with no player chosen
            try { synchronized (ROUND) { round(c); } }
            catch (RuntimeException e) { doing = ""; done = System.currentTimeMillis(); } // one bad answer must not end the updates
        }
    }

    /** After a short absence only the player is read again, one request, to see whether they fought in the game meanwhile. */
    private static boolean fought(Context c) {
        SharedPreferences p = Scanner.prefs(c);
        String user = p.getString("userId", null);
        Core.Player me = Scanner.player(p);
        long now = System.currentTimeMillis();
        if (user == null || me == null || !user.equals(me.id) || now - me.at < GLANCE) return false;
        Scanner.useKey(p);
        try {
            double before = me.fought;
            me = Scanner.refreshPlayer(c, new Core(Core.NET), user, now);
            tell();
            if (me.fought == before) return false;
            p.edit().remove("wornAt").apply(); // their gear wore down too
            return pace(c) <= EVERY; // with a longer time chosen, the battles wait for it or for Refresh
        } catch (Exception e) { return false; } // the next round reads it anyway
    }

    /** One round while the app is closed. It waits for a round that is already under way instead of doing the same twice. */
    static void background(Context c) {
        stop = false;
        synchronized (ROUND) {
            if (stop || inFront() || Scanner.loading(Scanner.prefs(c)) == Scanner.LOAD_OFF || restLeft(EVERY) > 0) return;
            again = false;
            round(c);
        }
    }
    static volatile boolean leagueFirst;
    static void stopBackground() { stop = true; }

    private static final class Stopped extends java.io.IOException { Stopped() { super("Stopped"); } }

    /** Whether this round should stop here: something new is wanted, or it has gone on long enough for the background. */
    private static boolean enough(long started) { return again || !inFront() && System.currentTimeMillis() - started > LONGEST; }

    /** Quick while the app is open and slow otherwise, decided again for every request. */
    private static Core.Http http(final Context c, Core.Progress progress) {
        final Core.Http quick = Core.patient(Core.NET, progress);
        return Core.remember(new Core.Http() { public String get(String url) throws java.io.IOException {
            while (true) {
                if (inFront()) { if (one != null) alone(c); return quick.get(url); }
                if (stop) throw new Stopped();
                try { return Core.NET.gently(url); }
                catch (Core.LimitReached e) { if (!inFront()) throw e; } // the app was opened meanwhile
            }
        } });
    }

    private static String why(Exception e) { return e.getMessage() == null ? "no connection" : e.getMessage(); }
    /** Problems that end the round. Anything else only spoils its own part. */
    private static void serious(Exception e) throws Exception {
        if (e instanceof Stopped || e instanceof Core.LimitReached && !inFront()) throw e;
    }

    private static void round(final Context c) {
        final SharedPreferences p = Scanner.prefs(c);
        final String user = p.getString("userId", null);
        if (user == null) return;
        boolean hard = strict, opened = inFront();
        strict = false;
        final long started = System.currentTimeMillis(), bytes = Core.received.get();
        long now = started;
        cut = false;
        Core.Progress progress = new Core.Progress() {
            private int read, total;
            public void at(int d, int t, Core.Pool pool) { read = d; total = t; doing = "Updating prizes: " + d + " of " + t + " lists"; tell(); }
            public void waiting(int seconds) { doing = (total == 0 ? "" : "Updating prizes: " + read + " of " + total + " lists. ") + "Pausing " + seconds + " seconds for the game's request limit"; tell(); }
        };
        Scanner.useKey(p);
        Core core = new Core(http(c, progress));
        String said;
        doing = "Checking battles…";
        tell();
        try {
            // Quick things first, so the screen is right within a few requests.
            Core.Player me = Scanner.player(p);
            double fought = me == null ? -1 : me.fought;
            if (me == null || !user.equals(me.id) || me.country.isEmpty() || due(me.at, now, hard, 60, 60)) try { me = Scanner.refreshPlayer(c, core, user, now); }
            catch (Exception e) { serious(e); } // the saved stats still work
            if (due(p.getLong("goodsAt", 0), now, hard, 3600, 3600)) try {
                p.edit().putString("goods", core.prices().toString()).putLong("goodsAt", now).remove("badGoods").apply();
            } catch (Exception e) { serious(e); p.edit().putString("badGoods", "Could not load prices: " + why(e)).apply(); }
            if (due(p.getLong("scrapBidAt", 0), now, hard, 3600, 3600)) try {
                p.edit().putFloat("scrapBid", (float) core.bid("scraps")).putLong("scrapBidAt", now).apply();
            } catch (Exception e) { serious(e); }
            if (me != null && me.fought != fought || due(p.getLong("wornAt", 0), now, hard, 3600, 3600)) try {
                p.edit().putString("worn", core.worn(user).toString()).putLong("wornAt", now).apply();
            } catch (Exception e) { serious(e); }
            tell();

            // A piece just chosen in the deal checker is waited for.
            if (p.contains("apiKey") && !Core.keyRefused && checking(p, now)) sale(p, core, p.getString("dealCode", ""), true, now);
            // With the League tab open or new names to find, the league goes before the long prize lists.
            JSONArray ask = Scanner.league(c).optJSONArray("ask");
            boolean first = leagueFirst || ask != null && ask.length() > 0;
            if (first) league(c, core, me, hard);
            doing = "Checking battles…";
            List<Core.Battle> battles = null;
            long read = 0;
            try {
                read = System.currentTimeMillis();
                battles = core.battles(Scanner.countries(c, core, read), read);
                Scanner.saveBattles(p, battles, read);
                tell();
                try { Scanner.readBonuses(p, core, battles, me, read); } catch (Exception e) { serious(e); } // the hits then lack a part of the bonus
                lists = new Lists(p, battles);
                tell();
                int within = p.getInt("filterCloses", 60);
                String bad = lists.read(c, core, user, read, inFront() ? within : 60, hard, started, progress);
                p.edit().putString("badSnipes", bad).apply();
            } catch (Exception e) { serious(e); p.edit().putString("badSnipes", "Could not load the prizes: " + why(e)).apply(); }
            finally { lists = null; }
            doing = "Updating";
            tell();

            now = System.currentTimeMillis();
            if (!enough(started) && (!p.contains("upgrades") || due(p.getLong("recipesAt", 0), now, false, 86400, 86400))) try {
                p.edit().putString("recipes", core.recipes().toString()).putString("upgrades", core.upgradeCosts().toString()).putLong("recipesAt", now).apply();
            } catch (Exception e) { serious(e); p.edit().putString("badGoods", "Could not load recipes: " + why(e)).apply(); }
            if (!enough(started) && (due(p.getLong("factoriesAt", 0), now, hard, 3600, 3600) || p.getString("factories", "").contains("itemCode") && !p.getString("factories", "").contains("concrete\":"))) try {
                p.edit().putString("factories", core.factories(user, now).toString()).putLong("factoriesAt", now).remove("badFactories").apply();
            } catch (Exception e) { serious(e); p.edit().putString("badFactories", "Could not load your factories: " + why(e)).apply(); }
            tell();
            if (battles != null && !enough(started)) {
                Scanner.scan(c, core, battles, read);
                try { Scanner.followFights(c, core, user, battles, System.currentTimeMillis()); } catch (Exception e) { serious(e); }
                tell();
            }
            if (!first && !enough(started)) league(c, core, me, hard);
            if (p.contains("apiKey") && !Core.keyRefused) withKey(c, core, user, started);
            cut = enough(started);
            said = "Last loaded at " + Scanner.time(System.currentTimeMillis());
        } catch (Stopped e) { cut = true; said = "Paused at " + Scanner.time(System.currentTimeMillis()) + " because the phone stopped it"; }
        catch (Exception e) { cut = !inFront(); said = "Stopped at " + Scanner.time(System.currentTimeMillis()) + ": " + why(e); }
        done = cut ? 0 : System.currentTimeMillis();
        doing = "";
        if (!opened) {
            String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH).format(new Date(started));
            long used = (today.equals(p.getString("usedDay", "")) ? p.getLong("used", 0) : 0) + Core.received.get() - bytes;
            p.edit().putString("loadSaid", said).putString("usedDay", today).putLong("used", used).apply();
        }
        Widget.update(c);
        tell();
    }

    /** Whether something read at a time is due again. Ages are in seconds: with the app open, and without. */
    private static boolean due(long at, long now, boolean hard, long open, long closed) { return now - at > (hard ? 5 : inFront() ? open : closed) * 1000; }

    /** Looks up new rivals and reads everyone in the league group: damage and build often, gear now and then. */
    private static void league(Context c, Core core, Core.Player me, boolean hard) throws Exception {
        long now = System.currentTimeMillis();
        JSONObject o = Scanner.league(c);
        JSONArray ask = o.optJSONArray("ask"), rivals = o.optJSONArray("rivals");
        if (me == null || rivals == null) return;
        boolean fresh = ask != null && ask.length() > 0;
        // Once an hour, and with every update in the last six hours of the week.
        int every = Core.weekStart(now) + 7 * Core.DAY - now <= 6 * Core.HOUR ? 240 : 3500;
        if (fresh) {
            doing = "Finding your league rivals";
            tell();
            JSONArray lost = new JSONArray(), later = new JSONArray();
            for (int i = 0; i < ask.length(); i++) {
                String[] r = null;
                try { r = core.rival(ask.getString(i)); if (r == null) lost.put(ask.getString(i)); }
                catch (Core.NotFound e) { lost.put(ask.getString(i)); }
                catch (Exception e) { serious(e); later.put(ask.getString(i)); }
                boolean twice = r != null && r[0].equals(me.id);
                for (int j = 0; r != null && j < rivals.length(); j++) twice |= rivals.getJSONObject(j).getString("id").equals(r[0]);
                if (r != null && !twice) rivals.put(new JSONObject().put("id", r[0]).put("name", r[1]));
            }
            synchronized (Scanner.LOG) {
                JSONObject now2 = Scanner.league(c);
                if (!String.valueOf(now2.opt("ask")).equals(String.valueOf(ask))) return; // the names were changed meanwhile
                Scanner.saveLeague(c, now2.put("rivals", rivals).put("ask", later).put("lost", lost));
            }
        } else if (!due(o.optLong("read"), now, hard, every, every)) return;
        doing = "Reading your league";
        JSONObject data = o.optJSONObject("data") == null ? new JSONObject() : o.getJSONObject("data"), next = new JSONObject();
        boolean gear = due(o.optLong("gearAt"), now, false, every == 240 ? 3600 : 21600, every == 240 ? 3600 : 21600);
        JSONObject mine = data.optJSONObject(me.id);
        next.put(me.id, new JSONObject().put("r", Core.addWeekReading(mine == null ? null : mine.optJSONArray("r"), me.week, now)));
        for (int i = 0; i < rivals.length(); i++) {
            String id = rivals.getJSONObject(i).getString("id");
            JSONObject d = data.optJSONObject(id) == null ? new JSONObject() : data.getJSONObject(id);
            try {
                Core.Player r = core.player(id, now);
                d.put("p", r.save()).put("week", r.week).put("at", now).put("r", Core.addWeekReading(d.optJSONArray("r"), r.week, now));
                if (gear || !d.has("gear")) d.put("gear", core.worn(id));
            } catch (Exception e) { serious(e); }
            next.put(id, d);
        }
        synchronized (Scanner.LOG) {
            JSONObject a = Scanner.league(c);
            if (gear) a.put("gearAt", now);
            Scanner.saveLeague(c, a.put("data", next).put("read", now));
        }
        Scanner.leagueAlerts(c, now);
        tell();
    }

    /** What an API key adds: the player's own records, what cases give, and real gear sales. All of it changes slowly. */
    private static void withKey(Context c, Core core, String user, long started) throws Exception {
        SharedPreferences p = Scanner.prefs(c), g = Scanner.log(c);
        long now = System.currentTimeMillis();
        // One look at the tips given so far, so that whoever gave one is not asked for a cookie. Later ones come with the money records.
        if (!p.contains("cookie") && !user.equals(Core.DEV) && !user.equals(p.getString("tipsRead", ""))) try {
            List<JSONObject> tips = new ArrayList<JSONObject>();
            core.records(user, "articleTip", 3, tips);
            SharedPreferences.Editor e = p.edit().putString("tipsRead", user);
            if (Core.tipped(tips, user)) e.putString("cookie", "tipped");
            e.apply();
        } catch (Exception e) { serious(e); }
        JSONObject money = Scanner.json(g, "diary:" + user);
        // The books start from what is inside the factories, so those are read first.
        double[] built = !p.contains("upgrades") || p.getLong("factoriesAt", 0) == 0 ? null : Scanner.list(p, "factories").length() == 0 ? new double[2] : Books.built(Scanner.list(p, "factories"), Scanner.json(p, "upgrades"));
        if (built != null || money.has("books")) if (p.getBoolean("moneyWanted", false) || money.optInt("v") < Core.DIARY && !money.has("bad") || now - money.optLong("tried") > 60 * Scanner.MIN) {
            p.edit().putBoolean("moneyWanted", false).apply();
            doing = "Reading your money records";
            tell();
            JSONObject o;
            try {
                List<JSONObject> all = new ArrayList<JSONObject>();
                boolean whole = core.moneyRecords(user, Core.diarySince(money), 60, all);
                o = Core.addMoney(money, all, user, whole, built, Scanner.scrapNow(p), now);
                if (Core.tipped(all, user)) p.edit().putString("cookie", "tipped").apply();
            } catch (Exception e) { serious(e); o = money.put("bad", "Could not read your money records: " + why(e)); }
            synchronized (Scanner.LOG) { g.edit().putString("diary:" + user, o.put("tried", now).toString()).apply(); }
            tell();
        }
        JSONObject past = Scanner.json(g, "past:" + user);
        if (p.getBoolean("pastWanted", false) || past.optInt("tryVer") < 5 || now - past.optLong("at") > 3 * 60 * Scanner.MIN && now - past.optLong("tried") > 30 * Scanner.MIN) {
            p.edit().putBoolean("pastWanted", false).apply();
            doing = "Reading your gear records";
            tell();
            JSONObject o;
            try {
                List<JSONObject> all = new ArrayList<JSONObject>();
                boolean whole = true;
                int bare = 0;
                for (String type : Core.GEAR_RECORDS) whole &= core.records(user, type, 20, all);
                for (JSONObject t : all) if (t.optString("transactionType").matches("craftItem|dismantleItem") && Core.gearIn(t).isEmpty()) bare++;
                o = new JSONObject().put("at", now).put("items", Core.stillOwned(all, user)).put("n", all.size()).put("bare", bare).put("cut", !whole);
                boolean every = core.scrapSales(user, 5, all);
                JSONObject f = Core.flips(all, user);
                String flips = f.put("at", now).put("cut", !whole || !every || f.optBoolean("more")).toString();
                synchronized (Scanner.LOG) { g.edit().putString("flips:" + user, flips).apply(); }
            } catch (Exception e) { serious(e); o = past.put("bad", "Could not read your records: " + why(e)); }
            synchronized (Scanner.LOG) { g.edit().putString("past:" + user, o.put("tried", now).put("tryVer", 5).toString()).apply(); }
            tell();
        }
        if (!enough(started)) hours(p, core, started);
        // Sales: what is on screen first, then every piece, each at most twice a day, and the player's spare gear hourly.
        java.util.Set<String> codes = new java.util.LinkedHashSet<String>();
        if (checking(p, now)) codes.add(p.getString("dealCode", ""));
        for (JSONObject o : Scanner.gear(c)) if (Core.comparable(o)) codes.add(o.optString("i"));
        java.util.Set<String> mine = new java.util.HashSet<String>(codes); // compared by stats, so read more often and further back
        JSONArray rows = Scanner.list(p, "snipes");
        for (int i = 0; i < rows.length(); i++) codes.add(rows.optJSONObject(i).optString("i"));
        for (int r = 6; r >= 1; r--) codes.addAll(java.util.Arrays.asList(Core.pieces(r)));
        for (String code : codes) {
            if (enough(started)) return;
            if (!sale(p, core, code, mine.contains(code), now)) return;
        }
    }
    /** One page of sales an hour for each common to epic piece, to learn at what time of day bargains are missed. */
    private static void hours(SharedPreferences p, Core core, long started) throws Exception {
        JSONObject all = Scanner.json(p, "hours");
        boolean some = false;
        int utc = java.util.TimeZone.getDefault().getOffset(started);
        try {
            for (int r = 1; r <= Core.HOURLY; r++) for (String code : Core.pieces(r)) {
                long now = System.currentTimeMillis();
                if (enough(started)) return;
                JSONObject last = all.optJSONObject("last");
                if (last != null && now - last.optLong(code) < 58 * Scanner.MIN) continue;
                doing = "Reading gear sales";
                Core.Sales v;
                try { v = core.sales(code, now); } catch (Exception e) { serious(e); return; }
                Core.hourly(all, code, v.points, v.times, Scanner.scrapNow(p), now, utc);
                some = true;
            }
        } finally { if (some) { p.edit().putString("hours", all.toString()).apply(); tell(); } }
    }

    // ---- the order book, read at once when it is asked for, beside whatever round is running ----
    static volatile boolean booking;
    static volatile String badBook = "";
    static void book(final Context c, final String code) {
        if (booking) return;
        booking = true; badBook = "";
        final SharedPreferences p = Scanner.prefs(c);
        new Thread(new Runnable() { public void run() {
            try {
                Scanner.useKey(p);
                Core core = new Core(Core.patient(Core.NET, null));
                long now = System.currentTimeMillis();
                Core.Book b = core.book(code, now);
                if (p.contains("apiKey") && !Core.keyRefused) try { core.pace(b, now); } catch (Exception e) { b.perDay = 0; } // only the waiting time is missing then
                p.edit().putString("book", b.save().toString()).apply();
            } catch (Exception e) { badBook = "Could not read the market: " + why(e); }
            booking = false;
            tell();
        } }).start();
    }

    /** Whether a piece was chosen in the deal checker during the last day. */
    private static boolean checking(SharedPreferences p, long now) { return Core.isGear(p.getString("dealCode", "")) && now - p.getLong("dealAt", 0) < Core.DAY; }

    /** Reads the sales of one piece if they are due. Deep: further back and hourly, for a piece compared by its stats. False if it failed. */
    private static boolean sale(SharedPreferences p, Core core, String code, boolean deep, long now) throws Exception {
        JSONObject saved = Scanner.json(p, "sales"), one = saved.optJSONObject(code);
        if (one != null && one.optInt("ver") >= 3 && (!deep || one.optBoolean("deep")) && now - one.optLong("at") < (deep ? 3 : 12) * 60 * Scanner.MIN) return true;
        doing = "Reading gear sales";
        Core.Sales v;
        try { v = core.sales(code, deep ? Core.slot(code) == 0 ? 4 : 2 : 1, now); } catch (Exception e) { serious(e); return false; }
        p.edit().putString("sales", saved.put(code, new JSONObject().put("v", v.price).put("d", v.perDay).put("p", v.points).put("at", now).put("ver", 3).put("deep", deep)
                .put("b", Core.bargains(code, v.points, v.times, Scanner.scrapNow(p), now))).toString()).apply();
        tell();
        return true;
    }

    /**
     * The saved prize lists. "snipes" holds the prizes, "reads" when and how each list was read, and "pools" every list
     * open now, so the app can tell what is still unread.
     */
    static final class Lists {
        final SharedPreferences p;
        final List<Core.Pool> open;
        final Map<String, List<JSONObject>> rows = new HashMap<String, List<JSONObject>>();
        final JSONObject reads;
        final Bonus.Field field;

        /** Drops lists that have closed and moves the rest to their new closing times. */
        Lists(SharedPreferences p, List<Core.Battle> battles) throws org.json.JSONException {
            this.p = p;
            open = Core.pools(battles, 0);
            JSONArray saved = new JSONArray(p.getString("snipes", "[]"));
            JSONObject before = new JSONObject(p.getString("reads", "{}"));
            reads = new JSONObject();
            JSONArray pools = new JSONArray();
            JSONObject marks = Scanner.json(p, "marks"), kept = new JSONObject();
            for (Core.Pool pool : open) {
                String k = Scanner.key(pool);
                pools.put(new JSONObject().put("k", k).put("c", pool.closesAt()));
                if (marks.has(k)) kept.put(k, marks.get(k));
                if (!before.has(k)) continue;
                reads.put(k, before.getJSONObject(k));
                List<JSONObject> mine = new ArrayList<JSONObject>();
                for (int i = 0; i < saved.length(); i++) {
                    JSONObject o = saved.getJSONObject(i);
                    if (k.equals(o.optString("k"))) mine.add(o.put("c", pool.closesAt()));
                }
                rows.put(k, mine);
            }
            synchronized (Scanner.MARKS) { p.edit().putString("pools", pools.toString()).putString("marks", kept.toString()).apply(); }
            field = Scanner.field(p, Scanner.player(p));
            save();
        }

        void save() {
            JSONArray out = new JSONArray();
            for (List<JSONObject> l : rows.values()) for (JSONObject o : l) out.put(o);
            p.edit().putString("snipes", out.toString()).putString("reads", reads.toString()).apply();
        }

        /** Whether a saved list can still be used, as far as its age goes. */
        private boolean good(Core.Pool pool, long now, int rarity, boolean strict) {
            JSONObject o = reads.optJSONObject(Scanner.key(pool));
            if (o == null || o.optInt("depth", 9) > rarity || o.optLong("reach") < 0.95 * Scanner.reach(p, field, pool.battle.link())) return false; // also read again after a stronger build or a higher hit limit
            long most = Core.goodFor(pool.closesAt() - now);
            return now - o.optLong("at") <= (strict ? Math.min(Scanner.MIN, most) : most);
        }

        /** After the player has fought, a list still holds only if their own place in it did not change. */
        private boolean sameDamage(Core.Pool pool, double fought, Core.Own own) throws java.io.IOException, org.json.JSONException {
            JSONObject o = reads.getJSONObject(Scanner.key(pool));
            if (o.optDouble("fought", -1) == fought) return true;
            double dealt = own.damage(pool.battle.id), then = o.optDouble("mine", 0); // -1: the player is in this round
            if (then < 0 || (then == 0 ? dealt > 0 : !pool.whole || Math.abs(dealt - then) >= 1)) return false;
            o.put("fought", fought);
            return true;
        }

        /** Keeps what a list just read says. */
        private void take(Context c, Core.Pool pool, String user, int rarity, Core.Own own, double fought) throws org.json.JSONException {
            Scanner.seen(c, pool, user, rarity, own);
            List<JSONObject> l = new ArrayList<JSONObject>();
            long reach = Scanner.reach(p, field, pool.battle.link());
            addRows(l, pool, user, rarity, reach);
            rows.put(Scanner.key(pool), l);
            double mine = 0;
            for (Core.Entry e : pool.ranking) if (e.user.equals(user)) mine = pool.whole ? e.value : -1;
            reads.put(Scanner.key(pool), new JSONObject().put("at", System.currentTimeMillis()).put("depth", rarity).put("reach", reach).put("fought", fought).put("mine", mine));
            pool.ranking = null; // read and no longer needed
        }

        /** Reads the lists of one battle now. False if it is over. */
        boolean one(Context c, Core core, String user, List<Core.Battle> battles, String link) throws Exception {
            int rarity = p.getInt("filterRarity", 2);
            double fought = Scanner.fought(p);
            Core.Own own = Scanner.own(c, core, user);
            boolean found = false;
            for (Core.Pool pool : Core.pools(battles, 0)) if (pool.battle.link().equals(link)) {
                pool.ranking = Scanner.list(core, p, pool.battle, pool.whole, user, rarity, own, field);
                take(c, pool, user, rarity, own, fought);
                for (JSONObject o : rows.get(Scanner.key(pool))) o.put("c", pool.closesAt());
                found = true;
            }
            save();
            return found;
        }

        /** Reads every list that needs it, soonest to close first, until something else is wanted. */
        String read(Context c, Core core, final String user, final long now, int within, boolean strict, long started, Core.Progress progress) throws Exception {
            final int rarity = p.getInt("filterRarity", 2);
            final double fought = Scanner.fought(p);
            Core.Own own = Scanner.own(c, core, user);
            List<Core.Pool> need = new ArrayList<Core.Pool>();
            for (Core.Pool pool : open) {
                if (within != 0 && pool.closesAt() - now > within * Scanner.MIN) continue;
                if (!good(pool, now, rarity, strict)) { need.add(pool); continue; }
                try { if (!sameDamage(pool, fought, own)) need.add(pool); }
                catch (Stopped e) { throw e; }
                catch (java.io.IOException e) { need.add(pool); }
            }
            int failed = 0;
            long shown = System.currentTimeMillis();
            try {
                for (int i = 0; i < need.size(); i++) {
                    if (enough(started)) return "";
                    Core.Pool pool = need.get(i);
                    try { pool.ranking = Scanner.list(core, p, pool.battle, pool.whole, user, rarity, own, field); }
                    catch (Stopped e) { throw e; }
                    catch (Core.LimitReached e) { if (!inFront()) throw e; failed++; pool.failed = true; }
                    catch (java.io.IOException e) { failed++; pool.failed = true; }
                    if (!pool.failed) take(c, pool, user, rarity, own, fought);
                    if (System.currentTimeMillis() - shown > 1500) { shown = System.currentTimeMillis(); save(); tell(); }
                    progress.at(i + 1, need.size(), pool);
                }
            } finally { save(); } // whatever was read is kept, even if the load is cut short
            if (failed == 0) { p.edit().putLong("snipesAt", now).apply(); return ""; }
            if (failed == need.size()) return "Could not read the prizes. The app keeps trying.";
            return failed + " of " + need.size() + " prize lists could not be read, so some prizes are missing.";
        }
    }

    private static void addRows(List<JSONObject> rows, Core.Pool pool, String user, int rarity, long reach) throws org.json.JSONException {
        String held = Core.held(pool.ranking, user);
        if (held != null) rows.add(row(pool, held, 0));
        for (Core.Prize z : Core.prizes(pool.ranking, user, rarity, reach, pool.whole)) rows.add(row(pool, z.code, z.extra));
    }

    private static JSONObject row(Core.Pool pool, String code, long extra) throws org.json.JSONException {
        return new JSONObject().put("k", Scanner.key(pool)).put("i", code).put("d", extra).put("w", pool.whole).put("c", pool.closesAt())
                .put("t", pool.battle.attacker + " vs " + pool.battle.defender).put("l", pool.battle.link());
    }
}
