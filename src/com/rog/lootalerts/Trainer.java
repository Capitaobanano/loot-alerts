package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * What a training card or a trait is worth, in coins a day. Names and effects are copied from the game's own Traits and
 * Training pages (30 December 2026). The formulas are from players' guides, checked against one card: +4 Production
 * for +0.62 a day.
 */
final class Trainer {
    private Trainer() { }

    /** One employee and the factory they work in. */
    static final class Man {
        double extra; // Production from traits, which does not raise the pay
        double production = 4, bonus = 1, pay = 1, happy = 50; // bonus: all output bonuses together, 1.166 for +16.6%
        int luck = 1, age = 30, coworkers, left; // left: sessions left after this hand
        double price; // coins per point of work
        int engine = 1, storage = 1;
        boolean raw = true;
        /** Days until they ask to retire, a year being a day. */
        int days() { return Math.max(5, 65 - age); }
        /** Points a day for each point of Production, before bonuses. */
        static final double POINTS = 24 / 4.0;
        double earns() { return POINTS * (production + extra) * bonus * price; }
        double wage() { return POINTS * production * pay * price; }
        double profit() { return earns() - wage(); }
        /** Production from training raises the pay. */
        double trained(double n) { return POINTS * n * price * (bonus - pay); }
        /** Production from a trait does not. */
        double free(double n) { return POINTS * n * price * bonus; }
        double percent(double pc) { return earns() * pc / 100; }
        /** Happiness is 1% of output for each point, on top of the other bonuses. */
        double happiness(double n) { return earns() * n / Math.max(50, 50 + happy); }
        double cheaper(double n) { return POINTS * production * price * Math.min(n, pay); }
    }

    static final int GOOD = 1, SOMETIMES = 2, MIXED = 3, BAD = 4;
    static final class Trait {
        final String name, note; final int kind; double worth; // coins a day, on average until they retire
        Trait(String name, int kind, double worth, String note) { this.name = name; this.kind = kind; this.worth = worth; this.note = note; }
    }
    private interface OnDay { double at(int day); }
    /** Average over the days until retirement. */
    private static double average(Man m, OnDay f) { double s = 0; int n = m.days(); for (int d = 0; d < n; d++) s += f.at(d); return s / n; }

    /** Every trait for this employee, best first. SOMETIMES traits are valued as if their condition holds. */
    static List<Trait> traits(final Man m) {
        List<Trait> t = new ArrayList<Trait>();
        final int c = m.coworkers; final boolean with = c > 0;
        t.add(new Trait("Talks to Machines", GOOD, with ? 0 : m.engine * 24 * m.price, with ? "Only when working alone" : "Doubles the engine, alone only"));
        t.add(new Trait("Quick Study", GOOD, average(m, new OnDay() { public double at(int d) { return m.percent(Math.min(20, 2 * d) - Math.min(20, d)); } }), "Reaches the 20% for one good twice as fast"));
        t.add(new Trait("Veteran", GOOD, average(m, new OnDay() { public double at(int d) { return d >= 30 ? m.percent(20) : 0; } }), "+20% after 30 days in one factory"));
        t.add(new Trait("Diamond in the Rough", GOOD, average(m, new OnDay() { public double at(int d) { return m.free(Math.min(4, d / 10)); } }), "+1 every 10 days in one factory, up to 4. Counted as Production"));
        t.add(new Trait("Late Bloomer", GOOD, average(m, new OnDay() { public double at(int d) { return m.free(Math.max(0, Math.min(6, (m.age + d - 40) / 10 * 2))); } }), "+2 for every 10 years past 40"));
        t.add(new Trait("Early Bloomer", GOOD, average(m, new OnDay() { public double at(int d) { int a = m.age + d; return m.free(a < 40 ? 6 : a < 50 ? 4 : a < 60 ? 2 : 0); } }), "+6 until 40, then less"));
        t.add(new Trait("Modest", GOOD, m.wage() * 0.15, "15% less pay"));
        t.add(new Trait("Stockpiler", GOOD, 0, "Only helps when storage is full"));
        t.add(new Trait("Salvager", GOOD, 0, "Only helps when storage is full"));
        t.add(new Trait("Lucky Charm", GOOD, 0, "+3 Luck to coworkers, not in coins"));
        t.add(new Trait("Recruiter", GOOD, 0, "Better recruits every day, not in coins"));
        t.add(new Trait("Trainer", GOOD, 0, "2 more sessions a day for coworkers, not in coins"));
        t.add(new Trait("Old Friends", SOMETIMES, with ? m.percent(15) : 0, "Beside their friend"));
        t.add(new Trait("Girl Power", SOMETIMES, m.percent(15 * Math.min(2, c)), "Women, for each female coworker"));
        t.add(new Trait("Band of Brothers", SOMETIMES, m.percent(15 * Math.min(2, c)), "Men, for each male coworker"));
        t.add(new Trait("Specialist", SOMETIMES, m.free(3) + m.happiness(5), "While making their good"));
        t.add(new Trait("Craftsman", SOMETIMES, m.free(m.raw ? -1 : 3), "+3 on manufactured goods, -1 on raw ones"));
        t.add(new Trait("Laborer", SOMETIMES, m.free(m.raw ? 3 : -1), "+3 on raw goods, -1 on manufactured ones"));
        t.add(new Trait("Patriot", SOMETIMES, m.free(2) + m.happiness(10), "In their homeland"));
        t.add(new Trait("Expat", SOMETIMES, m.free(2), "Working abroad"));
        t.add(new Trait("Statist", SOMETIMES, m.happiness(6), "With employee tax at 20% or more"));
        // The rest, with what each does as listed on sim.warera.app on 1 January 2027.
        t.add(new Trait("Handy", SOMETIMES, m.percent(40), "While holding a tool"));
        t.add(new Trait("Improviser", SOMETIMES, m.percent(25), "While holding no tool"));
        t.add(new Trait("Foreman", GOOD, c * m.happiness(9), "+9 happiness for each coworker, taken as similar workers"));
        t.add(new Trait("Comic", MIXED, m.free(-1) + c * m.happiness(10), "-1 Production, but +10 happiness for each coworker"));
        t.add(new Trait("Mentor", MIXED, m.free(-1) + c * m.free(2), "-1 Production, but +2 for each weaker coworker. Counted as if all are"));
        t.add(new Trait("Nationalist", SOMETIMES, with ? m.happiness(10) : 0, "When at least half the coworkers share their nationality"));
        t.add(new Trait("Cosmopolitan", SOMETIMES, m.free(Math.min(4, 2 * c)), "+2 for each foreign nationality beside them, up to 4"));
        t.add(new Trait("Loner", GOOD, with ? 0 : m.percent(100) + m.happiness(5), with ? "Only when working alone" : "Doubles their work, alone only"));
        t.add(new Trait("Sociable", MIXED, with ? m.percent(25 * Math.min(2, c)) : m.happiness(-10), "+25% for each coworker, up to 50%. Unhappy alone"));
        t.add(new Trait("Rival", MIXED, with ? m.free(3) : 0, "+3 while a coworker makes more, -1 at the top"));
        t.add(new Trait("Prima Donna", MIXED, with ? m.percent(20) : 0, "While paid more than every coworker, or else 10 less happiness"));
        t.add(new Trait("Sweethearts", SOMETIMES, with ? m.percent(20) : 0, "Beside their sweetheart. Comes only from an office romance"));
        t.add(new Trait("Jinx", BAD, 0, "-2 Luck for coworkers, not in coins"));
        t.add(new Trait("Loyal", MIXED, 0, "Half the happiness losses"));
        t.add(new Trait("Anchor", MIXED, 0, "Never quits, but -50% below 30 happiness"));
        t.add(new Trait("Scavenger", MIXED, m.percent(-25), "Twice the toolboxes, which are not in coins"));
        t.add(new Trait("Gambler", MIXED, m.percent(-15), "+3 Luck, which is not in coins"));
        t.add(new Trait("Xenophobe", BAD, with ? m.free(-2) + m.happiness(-5) : 0, "With a foreign coworker"));
        t.add(new Trait("Bully", BAD, with ? m.free(2) + c * m.happiness(-10) : 0, "+2, but -10 happiness for coworkers, taken as similar workers"));
        t.add(new Trait("Envious", BAD, m.happiness(-5 * Math.min(2, c)), "For each better-paid coworker"));
        t.add(new Trait("Nemesis", BAD, with ? m.percent(-15) : 0, "Beside their nemesis"));
        t.add(new Trait("Misandrist", BAD, m.percent(-15 * Math.min(2, c)), "Women, for each male coworker"));
        t.add(new Trait("Misogynist", BAD, m.percent(-15 * Math.min(2, c)), "Men, for each female coworker"));
        t.add(new Trait("Claustrophobe", BAD, m.storage >= 3 ? 0 : m.percent(-20), "Until storage is level 3"));
        t.add(new Trait("Creature of Habit", BAD, 0, "-30% for 3 days after each move"));
        t.add(new Trait("Burnout", BAD, average(m, new OnDay() { public double at(int d) { return m.free(-Math.min(3, d / 20)); } }), "-1 to all stats every 20 days, up to 3"));
        t.add(new Trait("Worn Out", BAD, average(m, new OnDay() { public double at(int d) { return m.free(-Math.max(0, Math.min(6, (m.age + d - 50) / 10 * 2))); } }), "-2 for every 10 years past 50"));
        t.add(new Trait("Homesick", BAD, m.free(-2) + m.happiness(-10), "Working abroad"));
        t.add(new Trait("Tax-shy", BAD, m.percent(-10), "-1% for each 1% of employee tax, shown for 10%"));
        t.add(new Trait("Greedy", BAD, -m.wage() * 0.2, "20% more pay"));
        t.add(new Trait("Climber", BAD, -average(m, new OnDay() { public double at(int d) { return POINTS_PAY(m) * 0.02 * (d / 7); } }), "Pay rises every week"));
        t.add(new Trait("Flight Risk", BAD, 0, "Quits below 50 happiness"));
        Collections.sort(t, new Comparator<Trait>() { public int compare(Trait a, Trait b) { return Double.compare(b.worth, a.worth); } });
        return t;
    }
    private static double POINTS_PAY(Man m) { return Man.POINTS * m.production * m.price; }

    static final String[] TIERS = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};
    /** Chance of each tier, without the tilt from Management and Luck. */
    static final double[] ODDS = {0.55, 0.25, 0.13, 0.05, 0.02};

    static final class Card {
        final String name, note; final double worth;
        final boolean needs; // its worth depends on a trait that was not chosen yet
        Card(String name, double worth, String note) { this(name, worth, note, false); }
        Card(String name, double worth, String note, boolean needs) { this.name = name; this.worth = worth; this.note = note; this.needs = needs; }
    }

    /** One employee the player saved, in a factory they own. */
    static Man man(org.json.JSONObject e, Core.Factory f, Core.Good g, int coworkers) {
        Man m = new Man();
        m.production = e.optDouble("p", 4); m.extra = e.optDouble("x", 0); m.bonus = 1 + e.optDouble("b", 0) / 100; m.pay = e.optDouble("w", 1); m.happy = e.optDouble("h", 50);
        m.luck = e.optInt("l", 1); m.age = age(e, System.currentTimeMillis()); m.left = e.optInt("s", 0); m.coworkers = coworkers;
        m.price = g.perWork(); m.raw = g.raw; m.engine = f.engine; m.storage = f.storage;
        return m;
    }
    /** What one of the saved numbers may be, so that a file from elsewhere cannot break anything. */
    static org.json.JSONObject clean(org.json.JSONObject e) throws org.json.JSONException {
        org.json.JSONObject o = new org.json.JSONObject();
        String n = e.optString("n").trim(), f = e.optString("f");
        if (n.isEmpty() || n.length() > 60 || f.length() > 80) return null;
        o.put("n", n).put("f", f);
        for (Object[] k : new Object[][]{{"p", 0, 60}, {"x", -20, 40}, {"b", -90, 400}, {"w", 0, 5}, {"h", 0, 200}, {"l", 0, 40}, {"a", 15, 120}, {"s", 0, 30}, {"m", 0, 40}, {"o", 0, 40}}) {
            double v = e.optDouble((String) k[0], Double.NaN);
            if (!Double.isNaN(v)) o.put((String) k[0], Math.max((Integer) k[1], Math.min((Integer) k[2], v)));
        }
        if (e.optLong("u") > 0) o.put("u", Math.min(e.optLong("u"), System.currentTimeMillis()));
        org.json.JSONArray a = e.optJSONArray("t"), t = new org.json.JSONArray();
        java.util.Set<String> known = new java.util.HashSet<String>();
        for (Trait x : traits(new Man())) known.add(x.name);
        for (int i = 0; a != null && i < a.length(); i++) if (known.contains(a.optString(i)) && t.length() < 6) t.put(a.optString(i));
        return o.put("t", t);
    }

    /** Their age now. A day is a year, so the saved one grows since u, the time it was saved. */
    static int age(org.json.JSONObject e, long now) { return e.optInt("a", 30) + (e.optLong("u") > 0 ? (int) Math.max(0, (now - e.optLong("u")) / Core.DAY) : 0); }

    /** About how much Production somebody's traits add, when their conditions hold as they usually do. */
    private static double adds(org.json.JSONArray t, int age, boolean raw) {
        double v = 0;
        for (int i = 0; t != null && i < t.length(); i++) {
            String n = t.optString(i);
            v += n.equals("Specialist") || n.equals("Rival") ? 3 : n.equals("Laborer") ? (raw ? 3 : -1) : n.equals("Craftsman") ? (raw ? -1 : 3) : n.equals("Patriot") || n.equals("Expat") || n.equals("Bully") ? 2
                    : n.equals("Homesick") ? -2 : n.equals("Comic") || n.equals("Mentor") ? -1 : n.equals("Cosmopolitan") ? 4 : n.equals("Early Bloomer") ? (age < 40 ? 6 : age < 50 ? 4 : age < 60 ? 2 : 0)
                    : n.equals("Late Bloomer") ? Math.max(0, (age - 40) / 10 * 2) : n.equals("Worn Out") ? -Math.max(0, (age - 50) / 10 * 2) : 0;
        }
        return v;
    }

    private static final java.util.regex.Pattern PERSON = java.util.regex.Pattern.compile(
            "PRODUCTION ?([0-9]+) ?HAPPINESS ?([0-9]+) ?PRODUCTION BONUS ?([-+]?[0-9.]+) ?% ?([-+]?[0-9.]+) ?G ?([0-9]+) ?/ ?([0-9]+) ?[^0-9]{0,3}([0-9]+) ?%(.*?)([0-9]+) ?PP/D");
    /**
     * Reads the employees in the text of the simulator's Workforce page, as the player copied it: {f: factory, shown:
     * Production with traits, h, b, pf: profit a day, o: sessions done, m: of how many, t: traits, n: name if it was copied}.
     * The page's names are on buttons, which browsers leave out of a copy.
     */
    static List<org.json.JSONObject> pasted(String text, List<String> firms) throws org.json.JSONException {
        List<org.json.JSONObject> out = new ArrayList<org.json.JSONObject>();
        String flat = text.length() > 60000 ? text.substring(0, 60000) : text;
        flat = flat.replace('\u2212', '-').replaceAll("\\s+", " ");
        String up = flat.toUpperCase(java.util.Locale.ENGLISH);
        if (up.length() != flat.length()) flat = up; // a letter that grows when capital would shift the names
        List<String> known = new ArrayList<String>();
        for (Trait x : traits(new Man())) known.add(x.name);
        java.util.regex.Matcher m = PERSON.matcher(up);
        int from = 0;
        String firm = "";
        while (m.find() && out.size() < 60) {
            String before = up.substring(from, m.start());
            int cut = 0;
            for (String f : firms) {
                int i = before.lastIndexOf(f.toUpperCase(java.util.Locale.ENGLISH) + " ");
                if (i < 0) continue;
                java.util.regex.Matcher head = HEAD.matcher(before.substring(i + f.length()));
                if (head.find() && head.start() <= 1 && i + f.length() + head.end() > cut) { firm = f; cut = i + f.length() + head.end(); }
            }
            String name = flat.substring(from + cut, m.start()).trim();
            org.json.JSONArray t = new org.json.JSONArray();
            String rest = " " + m.group(8) + " ";
            for (String k : known) if (rest.contains(" " + k.toUpperCase(java.util.Locale.ENGLISH) + " ")) t.put(k);
            org.json.JSONObject o = new org.json.JSONObject().put("f", firm).put("shown", Integer.parseInt(m.group(1))).put("h", Integer.parseInt(m.group(2))).put("b", Double.parseDouble(m.group(3).replace("+", "")))
                    .put("pf", Double.parseDouble(m.group(4).replace("+", ""))).put("o", Integer.parseInt(m.group(5))).put("m", Integer.parseInt(m.group(6))).put("t", t);
            if (out.size() > 0 || cut > 0) if (!name.isEmpty() && name.length() <= 40 && name.matches("[^0-9/+%]+")) o.put("n", name);
            if (!firm.isEmpty()) out.add(o);
            from = m.end();
        }
        return out;
    }
    private static final java.util.regex.Pattern HEAD = java.util.regex.Pattern.compile(" ?[0-9] ?/ ?[0-9] ?([-+][0-9.]+)?");

    /** How sure it is that a copied employee is a saved one. 0 or less: they are not. */
    private static int alike(org.json.JSONObject was, org.json.JSONObject now) {
        if (now.has("n")) return now.optString("n").equalsIgnoreCase(was.optString("n")) ? 100 : 0;
        int left = now.optInt("m") - now.optInt("o"), v = was.optString("f").equals(now.optString("f")) ? 3 : 0;
        if (was.has("o") && (now.optInt("o") < was.optInt("o") || now.optInt("m") < was.optInt("m") - 2)) return 0; // sessions done never go back
        if (left > was.optInt("s") + 4 || now.optInt("shown") < was.optDouble("p") + was.optDouble("x") - 4) return 0;
        v += was.has("m") ? (was.optInt("m") == now.optInt("m") ? 4 : 0) : was.optInt("s") - left >= 0 && was.optInt("s") - left <= 1 ? 3 : 0;
        int same = 0;
        org.json.JSONArray a = was.optJSONArray("t"), b = now.optJSONArray("t");
        for (int i = 0; a != null && i < a.length(); i++) for (int j = 0; j < b.length(); j++) if (a.optString(i).equals(b.optString(j))) same++;
        int all = (a == null ? 0 : a.length()) + b.length() - same;
        if (a != null && a.length() > 0 && same == 0) return 0; // traits are kept
        v += all == 0 ? 2 : 6 * same / all;
        return Math.abs(was.optDouble("p") + was.optDouble("x") - now.optInt("shown")) <= 3 ? v + 2 : v;
    }

    /**
     * The player's list after a copy: {list, kept, added: [names], gone: [names]}. Those recognised keep what the page does not
     * show, their name, age and luck. prices: coins for a unit of work by factory. raw: factories that make a raw good.
     */
    static org.json.JSONObject merged(org.json.JSONArray old, List<org.json.JSONObject> read, java.util.Map<String, Double> prices, java.util.Set<String> raw, long now) throws org.json.JSONException {
        org.json.JSONObject[] who = new org.json.JSONObject[read.size()];
        boolean[] used = new boolean[old.length()];
        while (true) { // the surest pair first
            int best = 5, r = -1, o = -1;
            for (int i = 0; i < who.length; i++) for (int j = 0; who[i] == null && j < used.length; j++) {
                int v = used[j] ? 0 : alike(old.getJSONObject(j), read.get(i));
                if (v > best) { best = v; r = i; o = j; }
            }
            if (r < 0) break;
            who[r] = old.getJSONObject(o); used[o] = true;
        }
        org.json.JSONArray out = new org.json.JSONArray(), added = new org.json.JSONArray(), gone = new org.json.JSONArray();
        int kept = 0;
        java.util.Set<String> names = new java.util.HashSet<String>();
        for (org.json.JSONObject w : who) if (w != null) names.add(w.getString("n"));
        for (int i = 0; i < who.length; i++) {
            org.json.JSONObject q = read.get(i), w = who[i], e = new org.json.JSONObject();
            String f = q.getString("f"), n = w != null ? w.getString("n") : q.optString("n");
            if (w == null) {
                for (int k = 1; n.isEmpty() || names.contains(n); k++) n = "New at " + f + " " + k;
                names.add(n); added.put(n);
            } else kept++;
            int age = w == null ? 30 : age(w, now), shown = q.getInt("shown");
            org.json.JSONArray t = q.getJSONArray("t");
            boolean r = raw.contains(f);
            double extra = adds(t, age, r) + (w == null ? 0 : w.optDouble("x") - adds(w.optJSONArray("t"), w.optInt("a", 30), r));
            double p = Math.max(0, shown - extra), work = Man.POINTS * shown * (1 + q.getDouble("b") / 100);
            double price = prices.containsKey(f) ? prices.get(f) : 0, pay = p > 0 && price > 0 ? (work * price - q.getDouble("pf")) / (Man.POINTS * p * price) : -1;
            e.put("n", n).put("f", f).put("p", p).put("x", shown - p).put("b", q.getDouble("b")).put("h", q.getInt("h")).put("t", t).put("a", age).put("u", now)
                    .put("l", w == null ? 3 : w.optInt("l", 3)).put("s", Math.max(0, q.getInt("m") - q.getInt("o"))).put("m", q.getInt("m")).put("o", q.getInt("o"))
                    .put("w", Math.round((pay > 0 && pay < 3 ? pay : w == null ? 1 : w.optDouble("w", 1)) * 1000) / 1000.0);
            out.put(clean(e));
        }
        for (int j = 0; j < used.length; j++) if (!used[j]) gone.put(old.getJSONObject(j).getString("n"));
        return new org.json.JSONObject().put("list", out).put("kept", kept).put("added", added).put("gone", gone);
    }

    /** Average worth of the traits a card could teach, at half for those that need a condition. */
    static double usualTrait(List<Trait> all) {
        double s = 0; int n = 0;
        for (Trait t : all) if (t.kind == GOOD || t.kind == SOMETIMES) { s += t.kind == GOOD ? t.worth : t.worth / 2; n++; }
        return n == 0 ? 0 : s / n;
    }

    /** The best card of an average hand of three, for hands of one tier. Cards that rarely help count as nothing. */
    private static double hand(Man m, int tier, double trait, double flaw, double session) {
        double[] w;
        if (tier == 0) w = new double[]{m.trained(1), m.cheaper(0.05), m.trained(3) - session, 0, longShot(m), 0, 0};
        else if (tier == 1) w = new double[]{m.trained(2), m.cheaper(0.1), 0, m.trained(3) + flaw, m.trained(1), m.cheaper(0.15)};
        else if (tier == 2) w = new double[]{m.cheaper(0.2), m.trained(2) / 3, 0};
        else if (tier == 3) w = new double[]{m.trained(3), trait, 0};
        else w = new double[]{m.trained(4), 2 * trait, 0};
        double s = 0; int n = 0;
        for (int a = 0; a < w.length; a++) for (int b = a + 1; b < w.length; b++) for (int c = b + 1; c < w.length; c++) { s += Math.max(0, Math.max(w[a], Math.max(w[b], w[c]))); n++; }
        return s / n;
    }
    /** What one more training session is worth on average, from a given tier up. */
    static double session(Man m, int from) {
        List<Trait> traits = traits(m);
        double trait = usualTrait(traits), flaw = 0, each = 0, out = 0;
        int n = 0;
        for (Trait t : traits) if (t.kind == BAD) { flaw += Math.min(0, t.worth); n++; }
        // Cram uses up a session, so the worth of a session depends on itself: it settles within a few rounds.
        for (int round = 0; round < 6; round++) {
            double s = 0, all = 0, whole = 0;
            for (int i = 0; i < 5; i++) {
                double w = ODDS[i] * hand(m, i, trait, flaw / n, each);
                whole += w;
                if (i >= from) { s += w; all += ODDS[i]; }
            }
            each = whole; out = s / all;
        }
        return out;
    }
    private static double longShot(Man m) { return m.trained(3) * Math.min(40, 30 + m.luck) / 100; }

    /** The cards of a tier, best first. good and bad are the worth of the traits named on the cards. */
    static List<Card> cards(Man m, int tier, double good, int goods, double bad, int bads) {
        List<Card> c = new ArrayList<Card>();
        double s = session(m, 0);
        String more = "More sessions, at about " + String.format(java.util.Locale.ENGLISH, "%.2f", s) + " each. Each also costs 10 energy";
        if (tier == 0) {
            c.add(new Card("Drill +1", m.trained(1), "On Production"));
            c.add(new Card("Negotiation -0.05", m.cheaper(0.05), "Lower pay"));
            if (m.left > 0) {
                c.add(new Card("Cram +3", m.trained(3) - s, "On Production, less the session it uses up"));
                c.add(new Card("Double down", Math.max(0, session(m, 1) - s), "A better next hand"));
            }
            c.add(new Card("Long shot +3", longShot(m), Math.min(40, 30 + m.luck) + "% chance, on Production"));
            c.add(new Card("Retrain 2", m.trained(2), "Into Production. Needs 3 in the stat it comes from, which loses 2"));
            c.add(new Card("Health kick", 0, "One more day before they retire"));
        } else if (tier == 1) {
            c.add(new Card("Intensive drill +2", m.trained(2), "On Production"));
            c.add(new Card("Negotiation -0.1", m.cheaper(0.1), "Lower pay"));
            c.add(new Card("Long contract -0.15", m.cheaper(0.15), "Cannot be moved or fired for 10 days"));
            c.add(new Card("Cut corners +3", m.trained(3) + bad, bads == 0 ? "Less the bad trait. Tap that trait below" : "On Production, with the bad trait you chose", bads == 0));
            c.add(new Card("Study buddy +1", m.trained(m.coworkers > 0 ? 2 : 1), "Both workers, if they are alike"));
            c.add(new Card("Reroll", s, "An average new hand"));
        } else if (tier == 2) {
            c.add(new Card("Negotiation -0.2", m.cheaper(0.2), "Lower pay"));
            c.add(new Card("Rehab", -bad, bads == 0 ? "Tap the bad trait below" : "Without the bad trait you chose", bads == 0));
            c.add(new Card("Wild card", m.trained(2) / 3, "+2 to a random stat, and a trait that may be bad"));
            c.add(new Card("Second wind +2", 2 * s, more));
        } else if (tier == 3) {
            c.add(new Card("Intensive drill +3", m.trained(3), "On Production"));
            c.add(new Card("New habit", good, goods == 0 ? "Tap its trait below" : "The trait you chose", goods == 0));
            c.add(new Card("Second wind +3", 3 * s, more));
        } else {
            c.add(new Card("Intensive drill +4", m.trained(4), "On Production"));
            c.add(new Card("Two new habits", good, goods == 0 ? "Tap both traits below" : goods == 1 ? "One trait chosen. Tap the other too" : "The traits you chose", goods == 0));
            c.add(new Card("Second wind +4", 4 * s, more));
            c.add(new Card("Clean slate", -bad, bads == 0 ? "Tap the bad traits below" : "Without the bad traits you chose", bads == 0));
        }
        Collections.sort(c, new Comparator<Card>() { public int compare(Card a, Card b) { return a.needs != b.needs ? (a.needs ? 1 : -1) : Double.compare(b.worth, a.worth); } });
        return c;
    }
}
