package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * What a training card or a trait is worth, in coins a day. Names and effects are copied from the game's own Traits and
 * Training pages (30 December 2026), and were checked one by one against the rules of sim.warera.app on 1 January 2027:
 * every percentage adds to the others, happiness stops at 0 and 100, pay cannot be trained below 0.7, and some traits
 * exclude each other.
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
        double market; // what a unit of work is paid on average, in coins; 0: as much as it earns here
        int manage; // the employer's level of Management, which makes cards and recruits rarer
        int spec = -1; // days counted towards the 20% for their good, or -1 if unknown
        java.util.Set<String> has = new java.util.HashSet<String>(); // their traits
        int here; // full days in this factory: some traits grow with them
        int sex, home; // 0 unknown; 1 woman, 2 man; 1 working in their own country, 2 abroad
        List<Man> crew; // the others in the factory, or null while they are not known
        int gem; // what Diamond in the Rough adds to: 0 unknown, 1 Production, 2 Luck, 3 happiness
        double paid() { return market > 0 ? market : price; }
        /** Days until they ask to retire, a year being a day. */
        int days() { return Math.max(5, 65 - age); }
        /** Points a day for each point of Production, before bonuses. */
        static final double POINTS = 24 / 4.0;
        double earns() { return POINTS * (production + extra) * bonus * price; }
        double wage() { return POINTS * production * pay * paid(); }
        double profit() { return earns() - wage(); }
        /** Production from training raises the pay. */
        double trained(double n) { return POINTS * n * (price * bonus - pay * paid()); }
        /** Production from training, with what it does to the coworkers and to the traits that compare them. */
        double drill(double n) { return trained(n) + sum(team(this, n, 0, null, null)); }
        /** A lower pay, with the same. */
        double deal(double n) { return cheaper(n) + sum(team(this, 0, n, null, null)); }
        /** Production from a trait does not. */
        double free(double n) { return POINTS * n * price * bonus; }
        /** Percentages add up in the game, so each counts on the output without bonuses. */
        double percent(double pc) { return POINTS * (production + extra) * price * pc / 100; }
        /** Happiness is 1% of output for each point, between 0 and 100. */
        double happiness(double n) { return percent(Math.max(0, Math.min(100, happy + n)) - happy); }
        /** Production and happiness at once: the happiness counts on the new Production too. */
        double both(double n, double h) { return free(n) + happiness(h) + POINTS * n * price * (Math.max(0, Math.min(100, happy + h)) - happy) / 100; }
        /** A lower pay, which training cannot bring below 0.7 of the market. */
        double cheaper(double n) {
            double ask = has.contains("Modest") ? 0.85 : has.contains("Greedy") ? 1.2 : 1;
            return pay / ask - n < 0.695 ? 0 : POINTS * production * paid() * n * ask;
        }
    }

    static final int GOOD = 1, SOMETIMES = 2, MIXED = 3, BAD = 4;
    static final class Trait {
        final String name, note; final int kind; double worth; // coins a day, on average until they retire
        double crew; // the part of it that comes through coworkers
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
        t.add(new Trait("Quick Study", GOOD, average(m, new OnDay() { public double at(int d) { return m.percent(Math.min(20, Math.max(0, m.spec) + 2 * d) - Math.min(20, Math.max(0, m.spec) + d)); } }), "Reaches the 20% for one good twice as fast"));
        t.add(new Trait("Veteran", GOOD, average(m, new OnDay() { public double at(int d) { return m.here + d >= 30 ? m.percent(20) : 0; } }), "+20% after 30 days in one factory"));
        t.add(new Trait("Diamond in the Rough", GOOD, average(m, new OnDay() { public double at(int d) { return m.free(Math.min(4, (m.here + d) / 10)); } }), "+1 to one stat every 10 days in one factory, up to 4. Counted as Production"));
        t.add(new Trait("Late Bloomer", GOOD, average(m, new OnDay() { public double at(int d) { return m.free(Math.max(0, Math.min(6, (m.age + d - 40) / 10 * 2))); } }), "+2 for every 10 years past 40"));
        t.add(new Trait("Early Bloomer", GOOD, average(m, new OnDay() { public double at(int d) { int a = m.age + d; return m.free(a < 40 ? 6 : a < 50 ? 4 : a < 60 ? 2 : 0); } }), "+6 until 40, then less"));
        t.add(new Trait("Modest", GOOD, m.wage() * 0.15, "15% less pay"));
        t.add(new Trait("Stockpiler", GOOD, 0, "Only helps when storage is full"));
        t.add(new Trait("Salvager", GOOD, 0, "Finds toolboxes while storage is full"));
        t.add(new Trait("Lucky Charm", GOOD, 0, "+3 Luck to coworkers, not in coins"));
        t.add(new Trait("Recruiter", GOOD, 0, "One free scout a day, as if Management were 5 higher. Not in coins"));
        t.add(new Trait("Trainer", GOOD, 0, "Coworkers can train twice a day, not in coins"));
        t.add(new Trait("Old Friends", SOMETIMES, with ? m.percent(15) : 0, "Beside their friend"));
        t.add(new Trait("Girl Power", SOMETIMES, m.percent(15 * Math.min(2, c)), "Women, for each female coworker"));
        t.add(new Trait("Band of Brothers", SOMETIMES, m.percent(15 * Math.min(2, c)), "Men, for each male coworker"));
        t.add(new Trait("Specialist", SOMETIMES, m.both(3, 5), "While making their good"));
        t.add(new Trait("Craftsman", MIXED, m.free(m.raw ? -1 : 3), "+3 on manufactured goods, -1 on raw ones"));
        t.add(new Trait("Laborer", MIXED, m.free(m.raw ? 3 : -1), "+3 on raw goods, -1 on manufactured ones"));
        t.add(new Trait("Patriot", SOMETIMES, m.both(2, 10), "In their homeland"));
        t.add(new Trait("Expat", SOMETIMES, m.free(2), "Working abroad"));
        t.add(new Trait("Statist", SOMETIMES, m.happiness(6), "With employee tax at 20% or more"));
        // The rest, with what each does as listed on sim.warera.app on 1 January 2027.
        t.add(new Trait("Handy", SOMETIMES, m.percent(40), "While holding a tool"));
        t.add(new Trait("Improviser", SOMETIMES, m.percent(25), "While holding no tool"));
        t.add(new Trait("Foreman", GOOD, c * m.happiness(9), "+9 happiness for each coworker, taken as similar workers"));
        t.add(new Trait("Comic", MIXED, with ? m.free(-1) + c * m.happiness(10) : 0, "-1 Production, but +10 happiness for each coworker"));
        t.add(new Trait("Mentor", MIXED, with ? m.free(-1) + c * m.free(2) : 0, "-1 Production, but +2 for each weaker coworker. Counted as if all are"));
        t.add(new Trait("Nationalist", SOMETIMES, with ? m.happiness(10) : 0, "When at least half the coworkers share their nationality"));
        t.add(new Trait("Cosmopolitan", SOMETIMES, m.free(Math.min(4, 2 * c)), "+2 for each foreign nationality beside them, up to 4"));
        t.add(new Trait("Loner", GOOD, with ? 0 : m.percent(100) + m.happiness(5), with ? "Only when working alone" : "Doubles their work, alone only"));
        t.add(new Trait("Sociable", MIXED, with ? m.percent(25 * Math.min(2, c)) : m.happiness(-10), "+25% for each coworker, up to 50%. Unhappy alone"));
        t.add(new Trait("Rival", MIXED, with ? m.free(3) : 0, "+3 while a coworker makes more, -1 at the top"));
        t.add(new Trait("Prima Donna", MIXED, with ? m.percent(20) : 0, "While paid more than every coworker, or else 10 less happiness"));
        t.add(new Trait("Sweethearts", SOMETIMES, with ? m.percent(20) : 0, "Beside their sweetheart. Comes only from an office romance"));
        t.add(new Trait("Jinx", BAD, 0, "-2 Luck for coworkers, not in coins"));
        t.add(new Trait("Loyal", GOOD, 0, "Half the happiness losses"));
        t.add(new Trait("Anchor", MIXED, m.happy < 30 ? m.percent(-50) : 0, "Never quits, but -50% below 30 happiness"));
        t.add(new Trait("Scavenger", MIXED, m.percent(-25), "Twice the toolboxes, which are not in coins"));
        t.add(new Trait("Gambler", MIXED, m.percent(-15), "+3 Luck, which is not in coins"));
        t.add(new Trait("Xenophobe", BAD, with ? m.both(-2, -5) : 0, "With a foreign coworker"));
        t.add(new Trait("Bully", BAD, with ? m.free(2) + c * m.happiness(-10) : 0, "+2, but -10 happiness for coworkers, taken as similar workers"));
        t.add(new Trait("Envious", BAD, m.happiness(-5 * Math.min(2, c)), "For each better-paid coworker"));
        t.add(new Trait("Nemesis", BAD, with ? m.percent(-15) : 0, "Beside their nemesis"));
        t.add(new Trait("Misandrist", BAD, m.percent(-15 * Math.min(2, c)), "Women, for each male coworker"));
        t.add(new Trait("Misogynist", BAD, m.percent(-15 * Math.min(2, c)), "Men, for each female coworker"));
        t.add(new Trait("Claustrophobe", BAD, m.storage >= 3 ? 0 : m.percent(-20), "Until storage is level 3"));
        t.add(new Trait("Creature of Habit", BAD, 0, "-30% for 3 days after each move"));
        t.add(new Trait("Burnout", BAD, average(m, new OnDay() { public double at(int d) { int n = Math.min(3, (m.here + d) / 20); return m.both(-n, -3 * n); } }), "-1 to all stats every 20 days, up to 3"));
        t.add(new Trait("Worn Out", BAD, average(m, new OnDay() { public double at(int d) { return m.free(-Math.max(0, Math.min(6, (m.age + d - 50) / 10 * 2))); } }), "-2 for every 10 years past 50"));
        t.add(new Trait("Homesick", BAD, m.both(-2, -10), "Working abroad"));
        t.add(new Trait("Tax-shy", BAD, m.percent(-10), "-1% for each 1% of employee tax, up to 30%. Shown for 10%"));
        t.add(new Trait("Greedy", BAD, -m.wage() * 0.2, "20% more pay"));
        t.add(new Trait("Climber", BAD, -average(m, new OnDay() { public double at(int d) { return POINTS_PAY(m) * 0.02 * ((m.here + d) / 7); } }), "Pay rises every week"));
        t.add(new Trait("Flight Risk", BAD, 0, "Quits below 50 happiness"));
        for (java.util.Iterator<Trait> it = t.iterator(); it.hasNext();) { Trait x = it.next(); if (!m.has.contains(x.name) && clash(m.has, x.name) != null) it.remove(); } // the game never deals these
        if (m.crew != null && !m.crew.isEmpty()) for (int i = 0; i < t.size(); i++) t.set(i, met(m, t.get(i)));
        Collections.sort(t, new Comparator<Trait>() { public int compare(Trait a, Trait b) { return Double.compare(b.worth, a.worth); } });
        return t;
    }
    /** A trait with the real coworkers in place of similar ones. */
    private static Trait met(Man m, Trait t) {
        boolean has = m.has.contains(t.name);
        double own = t.worth;
        String note = t.note;
        int women = 0, men = 0, here = 0, away = 0;
        for (Man c : m.crew) { if (c.sex == 1) women++; if (c.sex == 2) men++; if (c.home == 1) here++; if (c.home == 2) away++; }
        int n = m.crew.size();
        boolean sexes = women + men == n, homes = m.home > 0 && here + away == n;
        if (MEET.contains(t.name)) own = 0;
        else if (sexes && (t.name.equals("Girl Power") || t.name.equals("Misogynist"))) own = m.percent((t.name.equals("Girl Power") ? 15 : -15) * Math.min(2, women));
        else if (sexes && (t.name.equals("Band of Brothers") || t.name.equals("Misandrist"))) own = m.percent((t.name.equals("Band of Brothers") ? 15 : -15) * Math.min(2, men));
        else if (homes && t.name.equals("Nationalist") && (m.home == 1 || away == 0)) own = m.home == 1 && here * 2 >= n ? m.happiness(10) : 0;
        else if (homes && t.name.equals("Xenophobe") && (m.home == 1 || here > 0)) own = m.home == 2 || away > 0 ? m.both(-2, -5) : 0;
        else if (homes && t.name.equals("Cosmopolitan") && (m.home == 1 && away < 2 || m.home == 2 && away == 0)) own = m.home == 2 || away > 0 ? m.free(2) : 0;
        double[] d = team(m, 0, 0, (has ? "-" : "") + t.name, null);
        if (has) { d[0] = -d[0]; d[1] = -d[1]; }
        if (t.name.equals("Foreman")) note = "+9 happiness for each coworker";
        if (t.name.equals("Bully")) note = "+2, but -10 happiness for coworkers";
        if (t.name.equals("Mentor")) note = "-1 Production, but +2 for each weaker coworker";
        Trait x = new Trait(t.name, t.kind, own + d[0] + d[1], note);
        x.crew = Math.abs(d[1]) > 0 ? d[1] : 0;
        return x;
    }
    /** Traits that compare the people in a factory or work on all of them, which team() counts whole. */
    private static final java.util.Set<String> MEET = new java.util.HashSet<String>(java.util.Arrays.asList("Foreman", "Comic", "Bully", "Mentor", "Rival", "Prima Donna", "Envious"));
    private static double sum(double[] d) { return d[0] + d[1]; }

    /**
     * What changes between the people of a factory when one of them gets more Production, less pay or another trait ("-" before
     * its name if they lose it), in coins a day: {for them, for the coworkers}. Only the traits in MEET are in it, and
     * nothing that the card does by itself. A coworker who retires sooner counts for the days they have left. With "also",
     * that coworker gets one Production too.
     */
    static double[] team(Man m, double more, double cut, String trait, Man also) {
        double[] out = new double[2];
        if (m.crew == null || m.crew.isEmpty()) return out;
        List<Man> was = new ArrayList<Man>();
        was.add(m); was.addAll(m.crew);
        boolean any = trait != null && MEET.contains(trait.replace("-", ""));
        for (Man c : was) for (String n : MEET) any |= c.has.contains(n);
        if (!any) return out;
        List<Man> now = new ArrayList<Man>(was);
        Man x = copy(m);
        double ask = m.has.contains("Modest") ? 0.85 : m.has.contains("Greedy") ? 1.2 : 1;
        x.production += more;
        if (cut > 0 && m.cheaper(cut) > 0) x.pay -= cut * ask;
        if (trait != null) {
            String n = trait.replace("-", "");
            double k = n.equals("Modest") ? 0.85 : n.equals("Greedy") ? 1.2 : 1;
            if (trait.startsWith("-")) { x.has.remove(n); x.pay /= k; } else { x.has.add(n); x.pay *= k; }
        }
        now.set(0, x);
        double[] base = bare(was), then = base.clone();
        then[0] += more;
        for (int i = 1; i < was.size(); i++) if (was.get(i) == also) { Man c = copy(also); c.production++; now.set(i, c); then[i]++; }
        double[][] a = meet(was, base), b = meet(now, then);
        for (int i = 0; i < now.size(); i++) {
            Man c = now.get(i);
            double n = b[i][0] - a[i][0], h = b[i][1] - a[i][1], pc = b[i][2] - a[i][2];
            if (n == 0 && h == 0 && pc == 0) continue;
            double up = (Math.max(0, Math.min(100, c.happy + h)) - c.happy + pc) / 100;
            double v = Man.POINTS * c.price * ((c.production + c.extra + n) * (c.bonus + up) - (c.production + c.extra) * c.bonus);
            out[i == 0 ? 0 : 1] += i == 0 ? v : v * Math.min(c.days(), m.days()) / m.days();
        }
        return out;
    }
    /** Everybody's Production without what the traits in MEET add to it now. */
    static double[] bare(List<Man> all) {
        int n = all.size();
        double[] y = new double[n];
        for (int i = 0; i < n; i++) y[i] = all.get(i).production + all.get(i).extra;
        double[] out = y.clone();
        for (int i = 0; i < n; i++) if (all.get(i).has.contains("Rival")) {
            boolean beaten = false;
            for (int j = 0; j < n; j++) beaten |= j != i && y[j] > y[i] - 3;
            out[i] += beaten && all.get(i).extra > 1 ? -3 : 1; // both can fit the total, so look at what traits add now
        }
        double[] r = out.clone();
        for (int i = 0; i < n; i++) {
            boolean weaker = false;
            for (int j = 0; j < n; j++) if (j != i) {
                if (all.get(j).has.contains("Mentor") && r[j] + 1 > r[i] - 2 && all.get(i).extra >= 1) out[i] -= 2;
                weaker |= r[j] - 2 < r[i] + 1;
            }
            if (all.get(i).has.contains("Mentor") && weaker && (all.get(i).extra < 0 || all.get(i).extra == 1)) out[i]++;
            if (all.get(i).has.contains("Comic")) out[i]++;
            if (all.get(i).has.contains("Bully")) out[i] -= 2;
        }
        for (int k = 0; k < 8; k++) { // near ties: try until it gives back what is shown
            double[][] e = meet(all, out);
            boolean fits = true;
            for (int i = 0; i < n; i++) fits &= Math.abs(out[i] + e[i][0] - y[i]) < 1e-9;
            if (fits) break;
            for (int i = 0; i < n; i++) if (Math.abs(out[i] + e[i][0] - y[i]) >= 1e-9) { out[i] = y[i] - e[i][0]; break; }
        }
        return out;
    }
    /** {Production, happiness, percent} that the traits in MEET give each of them, in the game's order. */
    static double[][] meet(List<Man> all, double[] base) {
        int n = all.size();
        double[][] out = new double[n][3];
        double[] y = new double[n];
        for (int i = 0; i < n; i++) { out[i][0] = (all.get(i).has.contains("Comic") ? -1 : 0) + (all.get(i).has.contains("Bully") ? 2 : 0); y[i] = base[i] + out[i][0]; }
        for (int i = 0; i < n; i++) {
            boolean weaker = false;
            for (int j = 0; j < n; j++) if (j != i) { weaker |= y[j] < y[i]; if (all.get(j).has.contains("Mentor") && y[j] > y[i]) out[i][0] += 2; }
            if (all.get(i).has.contains("Mentor") && weaker) out[i][0]--;
        }
        for (int i = 0; i < n; i++) y[i] = base[i] + out[i][0];
        for (int i = 0; i < n; i++) {
            Man c = all.get(i);
            double paid = c.production * c.pay, good = 0, bad = 0;
            boolean beaten = false, top = true, comic = false;
            int richer = 0;
            for (int j = 0; j < n; j++) if (j != i) {
                Man o = all.get(j);
                beaten |= y[j] > y[i];
                top &= paid > o.production * o.pay + 1e-9;
                if (o.production * o.pay > paid + 1e-9) richer++;
                if (o.has.contains("Foreman")) good += 9;
                if (o.has.contains("Bully")) bad += 10;
                comic |= o.has.contains("Comic");
            }
            if (c.has.contains("Rival")) out[i][0] += beaten ? 3 : -1;
            if (c.has.contains("Envious")) bad += 5 * Math.min(2, richer);
            if (c.has.contains("Prima Donna")) { if (top) out[i][2] += 20; else bad += 10; }
            out[i][1] = good + (comic ? 10 : 0) - bad * (c.has.contains("Loyal") ? 0.5 : 1);
        }
        return out;
    }
    private static double POINTS_PAY(Man m) { return Man.POINTS * m.production * m.price; }

    /** Traits that nobody can have together. */
    static final String[][] PAIRS = {{"Handy", "Improviser"}, {"Loner", "Sociable"}, {"Cosmopolitan", "Xenophobe"}, {"Comic", "Bully"}, {"Craftsman", "Laborer"}, {"Expat", "Homesick"}, {"Statist", "Tax-shy"},
            {"Diamond in the Rough", "Burnout"}, {"Greedy", "Modest"}, {"Flight Risk", "Anchor"}, {"Lucky Charm", "Jinx"}, {"Scavenger", "Handy"}, {"Nationalist", "Cosmopolitan"}, {"Loyal", "Flight Risk"},
            {"Late Bloomer", "Worn Out"}, {"Early Bloomer", "Late Bloomer"}, {"Veteran", "Burnout"}, {"Foreman", "Bully"}, {"Mentor", "Bully"}, {"Prima Donna", "Modest"}, {"Climber", "Modest"}, {"Envious", "Modest"},
            {"Patriot", "Expat"}, {"Xenophobe", "Expat"}, {"Stockpiler", "Claustrophobe"}, {"Loner", "Comic"}, {"Loner", "Foreman"}, {"Loner", "Mentor"}, {"Loner", "Trainer"}, {"Loner", "Lucky Charm"},
            {"Talks to Machines", "Sociable"}, {"Talks to Machines", "Comic"}, {"Talks to Machines", "Foreman"}, {"Talks to Machines", "Mentor"}, {"Talks to Machines", "Trainer"}, {"Talks to Machines", "Lucky Charm"}};
    /** The trait someone has that excludes another, or null. */
    static String clash(java.util.Collection<String> has, String name) {
        for (String[] p : PAIRS) { if (p[0].equals(name) && has.contains(p[1])) return p[1]; if (p[1].equals(name) && has.contains(p[0])) return p[0]; }
        return null;
    }
    /** How often each trait comes with a recruit. Those about one certain coworker are never dealt on a card. */
    static final Object[][] OFTEN = {{"Handy", 5}, {"Improviser", 5}, {"Nationalist", 10}, {"Xenophobe", 10}, {"Cosmopolitan", 10}, {"Loner", 5}, {"Sociable", 10}, {"Comic", 10}, {"Mentor", 2}, {"Foreman", 5}, {"Rival", 5}, {"Prima Donna", 5}, {"Bully", 5}, {"Envious", 10},
            {"Girl Power", 5}, {"Band of Brothers", 5}, {"Misandrist", 5}, {"Misogynist", 5}, {"Specialist", 10}, {"Craftsman", 10}, {"Laborer", 10}, {"Quick Study", 10}, {"Stockpiler", 10}, {"Talks to Machines", 5}, {"Claustrophobe", 5}, {"Early Bloomer", 5}, {"Veteran", 5},
            {"Creature of Habit", 10}, {"Diamond in the Rough", 2}, {"Burnout", 2}, {"Late Bloomer", 5}, {"Worn Out", 10}, {"Patriot", 10}, {"Homesick", 10}, {"Expat", 10}, {"Tax-shy", 10}, {"Statist", 10}, {"Greedy", 10}, {"Modest", 10}, {"Climber", 10}, {"Loyal", 5}, {"Flight Risk", 10},
            {"Anchor", 5}, {"Scavenger", 2}, {"Salvager", 5}, {"Gambler", 10}, {"Lucky Charm", 5}, {"Jinx", 10}, {"Recruiter", 2}, {"Trainer", 5}};
    private static boolean personal(String n) { return n.equals("Old Friends") || n.equals("Sweethearts") || n.equals("Nemesis"); }

    static final String[] TIERS = {"Common", "Uncommon", "Rare", "Epic", "Legendary"};
    /** Chance of each tier. Management and the employee's Luck move some from common to the others, as the game shows it. */
    static double[] odds(double manage, double luck) {
        double[] o = {55, 25, 13, 5, 2}, m = {0, 1, 0.6, 0.3, 0.1}, l = {0, 0.5, 0.3, 0.15, 0.05};
        double moved = 0, all = 0;
        for (int i = 1; i < 5; i++) { double v = m[i] * Math.max(0, manage) + l[i] * Math.max(0, luck); o[i] += v; moved += v; }
        o[0] = Math.max(0, o[0] - moved);
        for (double v : o) all += v;
        for (int i = 0; i < 5; i++) o[i] /= all;
        return o;
    }

    static final class Card {
        final String name, note; final double worth;
        double crew; // the part of its worth that comes through coworkers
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
        org.json.JSONArray t = e.optJSONArray("t");
        for (int i = 0; t != null && i < t.length(); i++) m.has.add(t.optString(i));
        m.here = hereNow(e, System.currentTimeMillis()); m.gem = e.optInt("j"); m.sex = e.optInt("y"); m.home = e.optInt("z");
        if (e.has("q")) { // the 20% for one good goes on growing after they were saved, a percent a day
            m.spec = specNow(e, System.currentTimeMillis());
            m.bonus += (m.spec - e.optInt("q")) / 100.0;
        }
        return m;
    }
    /** Full days in their factory, as typed or else at least as many as were counted towards the 20%. */
    static int hereNow(org.json.JSONObject e, long now) { return (int) ((e.has("c") ? e.optInt("c") : Math.max(0, e.optInt("q") - 1)) + Math.max(0, (now - e.optLong("u", now)) / Core.DAY)); }
    static int specNow(org.json.JSONObject e, long now) {
        org.json.JSONArray t = e.optJSONArray("t");
        int step = 1;
        for (int i = 0; t != null && i < t.length(); i++) if (t.optString(i).equals("Quick Study")) step = 2;
        return (int) Math.min(20, e.optInt("q") + step * Math.max(0, (now - e.optLong("u", now)) / Core.DAY));
    }
    /** What one of the saved numbers may be, so that a file from elsewhere cannot break anything. */
    static org.json.JSONObject clean(org.json.JSONObject e) throws org.json.JSONException {
        org.json.JSONObject o = new org.json.JSONObject();
        String n = e.optString("n").trim(), f = e.optString("f");
        if (n.isEmpty() || n.length() > 60 || f.length() > 80) return null;
        o.put("n", n).put("f", f);
        for (Object[] k : new Object[][]{{"p", 0, 60}, {"x", -20, 40}, {"b", -90, 400}, {"w", 0, 5}, {"h", 0, 200}, {"l", 0, 40}, {"a", 15, 120}, {"s", 0, 30}, {"m", 0, 40}, {"o", 0, 40}, {"g", 0, 200}, {"q", 0, 20}, {"c", 0, 400}, {"j", 0, 3}, {"y", 0, 2}, {"z", 0, 2}, {"k", -60, 60}}) {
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
                    : n.equals("Late Bloomer") ? Math.max(0, Math.min(6, (age - 40) / 10 * 2)) : n.equals("Worn Out") ? -Math.max(0, Math.min(6, (age - 50) / 10 * 2)) : 0;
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
            java.util.regex.Matcher tool = TOOL.matcher(rest);
            o.put("g", tool.find() ? Integer.parseInt(tool.group(1)) : 0);
            if (out.size() > 0 || cut > 0) if (!name.isEmpty() && name.length() <= 40 && name.matches("[^0-9/+%]+")) o.put("n", name);
            if (!firm.isEmpty()) out.add(o);
            from = m.end();
        }
        return out;
    }
    private static final java.util.regex.Pattern TOOL = java.util.regex.Pattern.compile("TOOL ?[+]([0-9]+) ?%");
    /**
     * Days counted towards the 20% for their good: what is left of the whole bonus after the employer's part, happiness, the
     * tool and the traits. -1 if it does not add up. Some traits work only at times, so they are tried both ways.
     */
    static int spec(double bonus, double happy, double tool, java.util.Collection<String> has, int coworkers, double company) {
        for (double v : rest(bonus, happy, tool, has, coworkers)) if (v - company > -1.5 && v - company < 21.5) return (int) Math.max(0, Math.min(20, Math.round(v - company)));
        return -1;
    }
    /** What is left of the whole bonus after happiness, the tool and the traits: the employer's part and the days together. */
    private static double[] rest(double bonus, double happy, double tool, java.util.Collection<String> has, int coworkers) {
        double v = bonus - (happy - 50) - tool;
        if (has.contains("Handy") && tool > 0) v -= 40;
        if (has.contains("Improviser") && tool <= 0) v -= 25;
        if (has.contains("Sociable")) v -= 25 * Math.min(2, coworkers);
        if (has.contains("Loner") && coworkers == 0) v -= 100;
        if (has.contains("Scavenger")) v += 25;
        if (has.contains("Gambler")) v += 15;
        double[] maybe = has.contains("Prima Donna") || has.contains("Veteran") || has.contains("Sweethearts") ? new double[]{0, 20} : has.contains("Old Friends") || has.contains("Girl Power") || has.contains("Band of Brothers") ? new double[]{0, 15, 30}
                : has.contains("Misandrist") || has.contains("Misogynist") || has.contains("Nemesis") ? new double[]{0, -15, -30} : has.contains("Claustrophobe") ? new double[]{-20, 0} : new double[]{0};
        for (int i = 0; i < maybe.length; i++) maybe[i] = v - maybe[i];
        return maybe;
    }
    /** Percent that a factory's own place adds, found from one employee whose days towards the 20% are known. */
    static double place(double bonus, double happy, double tool, java.util.Collection<String> has, int coworkers, double company, int spec) {
        double best = 1e9;
        for (double v : rest(bonus, happy, tool, has, coworkers)) if (Math.abs(v - company - spec) < Math.abs(best)) best = v - company - spec;
        return Math.round(best * 10) / 10.0;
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
    static org.json.JSONObject merged(org.json.JSONArray old, List<org.json.JSONObject> read, java.util.Map<String, Double> prices, java.util.Set<String> raw, long now) throws org.json.JSONException { return merged(old, read, prices, raw, 0, 10, now); }
    /** market: coins a unit of work is paid on average, or 0. company: percent the employer adds to everybody's output. */
    static org.json.JSONObject merged(org.json.JSONArray old, List<org.json.JSONObject> read, java.util.Map<String, Double> prices, java.util.Set<String> raw, double market, double company, long now) throws org.json.JSONException {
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
        java.util.Map<String, Double> places = new java.util.HashMap<String, Double>();
        for (int i = 0; i < old.length(); i++) if (old.getJSONObject(i).has("k")) places.put(old.getJSONObject(i).optString("f"), old.getJSONObject(i).optDouble("k"));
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
            double price = prices.containsKey(f) ? prices.get(f) : 0, pay = p > 0 && price > 0 ? (work * price - q.getDouble("pf")) / (Man.POINTS * p * (market > 0 ? market : price)) : -1;
            e.put("n", n).put("f", f).put("p", p).put("x", shown - p).put("b", q.getDouble("b")).put("h", q.getInt("h")).put("t", t).put("a", age).put("u", now)
                    .put("l", w == null ? 3 : w.optInt("l", 3)).put("s", Math.max(0, q.getInt("m") - q.getInt("o"))).put("m", q.getInt("m")).put("o", q.getInt("o"))
                    .put("w", Math.round((pay > 0 && pay < 3 ? pay : w == null ? 1 : w.optDouble("w", 1)) * 1000) / 1000.0);
            e.put("g", q.optInt("g"));
            double whole = company + (places.containsKey(f) ? places.get(f) : 0);
            if (places.containsKey(f)) e.put("k", places.get(f));
            for (String k : new String[]{"y", "z"}) if (w != null && w.has(k)) e.put(k, w.optInt(k));
            java.util.Set<String> has = new java.util.HashSet<String>();
            for (int k = 0; k < t.length(); k++) has.add(t.getString(k));
            int beside = -1;
            for (org.json.JSONObject x : read) if (x.getString("f").equals(f)) beside++;
            int spec = spec(q.getDouble("b"), q.getInt("h"), q.optInt("g"), has, beside, whole);
            if (spec >= 0) e.put("q", spec);
            boolean moved = w != null && !w.optString("f").equals(f);
            if (w != null && w.has("j")) e.put("j", w.optInt("j"));
            int here = w == null || moved ? 0 : hereNow(w, now);
            if (has.contains("Veteran")) { // already at work if the bonus does not add up without it
                java.util.Set<String> without = new java.util.HashSet<String>(has);
                without.remove("Veteran");
                if (spec >= 0 && spec(q.getDouble("b"), q.getInt("h"), q.optInt("g"), without, beside, whole) < 0) here = Math.max(here, 30);
            }
            here = Math.max(here, Math.max(0, spec - 1) / (has.contains("Quick Study") ? 2 : 1));
            e.put("c", here);
            out.put(clean(e));
        }
        for (int j = 0; j < used.length; j++) if (!used[j]) gone.put(old.getJSONObject(j).getString("n"));
        return new org.json.JSONObject().put("list", out).put("kept", kept).put("added", added).put("gone", gone);
    }

    /** Average worth of the good traits a card could teach, at half for those that need a condition. */
    static double usualTrait(Man m, List<Trait> all) {
        double s = 0; int n = 0;
        for (Trait t : all) if ((t.kind == GOOD || t.kind == SOMETIMES) && !personal(t.name) && !m.has.contains(t.name)) { s += t.kind == GOOD ? t.worth : t.worth / 2; n++; }
        return n == 0 ? 0 : s / n;
    }
    /** The same for the bad ones. */
    static double usualFlaw(Man m, List<Trait> all) {
        double s = 0; int n = 0;
        for (Trait t : all) if (t.kind == BAD && !personal(t.name) && !m.has.contains(t.name)) { s += Math.min(0, t.worth); n++; }
        return n == 0 ? 0 : s / n;
    }

    /** The best card of an average hand of three, for hands of one tier. Cards that rarely help count as nothing. */
    private static double hand(Man m, int tier, double trait, double flaw, double session) {
        double[] w;
        if (tier == 0) w = new double[]{m.drill(1), m.deal(0.05), m.drill(3) - session, 0, longShot(m), 0, 0};
        else if (tier == 1) w = new double[]{m.drill(2), m.deal(0.1), 0, m.drill(3) + flaw, m.drill(1), m.deal(0.15)};
        else if (tier == 2) w = new double[]{m.deal(0.2), wild(m, trait, flaw), 0};
        else if (tier == 3) w = new double[]{m.drill(3), trait, 0};
        else w = new double[]{m.drill(4), 2 * trait, 0};
        double s = 0; int n = 0;
        for (int a = 0; a < w.length; a++) for (int b = a + 1; b < w.length; b++) for (int c = b + 1; c < w.length; c++) { s += Math.max(0, Math.max(w[a], Math.max(w[b], w[c]))); n++; }
        return s / n;
    }
    /** What one more training session is worth on average, from a given tier up. */
    static double session(Man m, int from) {
        List<Trait> traits = traits(m);
        double trait = usualTrait(m, traits), flaw = usualFlaw(m, traits), each = 0, out = 0;
        double[] odds = odds(m.manage, m.luck);
        // Cram uses up a session, so the worth of a session depends on itself: it settles within a few rounds.
        for (int round = 0; round < 6; round++) {
            double s = 0, all = 0, whole = 0;
            for (int i = 0; i < 5; i++) {
                double w = odds[i] * hand(m, i, trait, flaw, each);
                whole += w;
                if (i >= from) { s += w; all += odds[i]; }
            }
            each = whole; out = s / all;
        }
        return out;
    }
    /** +2 to one of three stats, and a trait that is bad 3 times in 10. */
    private static double wild(Man m, double trait, double flaw) { return m.drill(2) / 3 + 0.7 * trait + 0.3 * flaw; }
    private static double longShot(Man m) { return m.drill(3) * Math.min(40, 30 + m.luck) / 100; }

    /** +1 for two workers: the coworker is anyone of them. */
    private static double buddy(Man m) {
        if (m.crew == null || m.crew.isEmpty()) return m.trained(m.coworkers > 0 ? 2 : 1);
        double s = 0;
        for (Man c : m.crew) s += c.trained(1) * Math.min(c.days(), m.days()) / m.days() + sum(team(m, 1, 0, null, c));
        return m.trained(1) + s / m.crew.size();
    }

    /** The cards of a tier, best first. good and bad are the worth of the traits named on the cards. */
    static List<Card> cards(Man m, int tier, double good, int goods, double bad, int bads) {
        List<Card> c = new ArrayList<Card>();
        double s = session(m, 0);
        List<Trait> all = traits(m);
        String more = "More sessions, at about " + String.format(java.util.Locale.ENGLISH, "%.2f", s) + " each. Each also costs 10 energy";
        if (tier == 0) {
            c.add(new Card("Drill +1", m.drill(1), "On Production"));
            c.add(new Card("Negotiation -0.05", m.deal(0.05), "Lower pay"));
            if (m.left > 0) {
                c.add(new Card("Cram +3", m.drill(3) - s, "On Production, less the session it uses up"));
                c.add(new Card("Double down", Math.max(0, session(m, 1) - s), "A better next hand"));
            }
            c.add(new Card("Long shot +3", longShot(m), Math.min(40, 30 + m.luck) + "% chance, on Production"));
            c.add(new Card("Retrain 2", m.drill(2), "Into Production. Needs 3 in the stat it comes from, which loses 2"));
            c.add(new Card("Health kick", 0, "One more day before they retire"));
        } else if (tier == 1) {
            c.add(new Card("Intensive drill +2", m.drill(2), "On Production"));
            c.add(new Card("Negotiation -0.1", m.deal(0.1), "Lower pay"));
            c.add(new Card("Long contract -0.15", m.deal(0.15), "Cannot be moved or fired for 10 days"));
            c.add(new Card("Cut corners +3", m.drill(3) + bad, bads == 0 ? "Less the bad trait. Tap that trait below" : "On Production, with the bad trait you chose", bads == 0));
            c.add(new Card("Study buddy +1", buddy(m), m.crew == null ? "Both workers, if they are alike" : "You and a coworker, on average"));
            c.add(new Card("Reroll", s, "An average new hand"));
        } else if (tier == 2) {
            c.add(new Card("Negotiation -0.2", m.deal(0.2), "Lower pay"));
            c.add(new Card("Rehab", -bad, bads == 0 ? "Tap the bad trait below" : "Without the bad trait you chose", bads == 0));
            c.add(new Card("Wild card", wild(m, usualTrait(m, all), usualFlaw(m, all)), "+2 to a random stat and a random trait, bad 3 times in 10"));
            c.add(new Card("Second wind +2", 2 * s, more));
        } else if (tier == 3) {
            c.add(new Card("Intensive drill +3", m.drill(3), "On Production"));
            c.add(new Card("New habit", good, goods == 0 ? "Tap its trait below" : "The trait you chose", goods == 0));
            c.add(new Card("Second wind +3", 3 * s, more));
        } else {
            c.add(new Card("Intensive drill +4", m.drill(4), "On Production"));
            c.add(new Card("Two new habits", good, goods == 0 ? "Tap both traits below" : goods == 1 ? "One trait chosen. Tap the other too" : "The traits you chose", goods == 0));
            c.add(new Card("Second wind +4", 4 * s, more));
            c.add(new Card("Clean slate", -bad, bads == 0 ? "Tap the bad traits below" : "Without the bad traits you chose", bads == 0));
        }
        if (m.crew != null) for (Card x : c) {
            int plus = x.name.lastIndexOf('+'), minus = x.name.lastIndexOf('-');
            if (minus > 0) x.crew = sum(team(m, 0, Double.parseDouble(x.name.substring(minus + 1)), null, null));
            else if (plus > 0 && !x.name.startsWith("Second") && !x.name.startsWith("Study")) x.crew = sum(team(m, Integer.parseInt(x.name.substring(plus + 1)), 0, null, null)) * (x.name.startsWith("Long shot") ? Math.min(40, 30 + m.luck) / 100.0 : 1);
            else if (x.name.startsWith("Retrain")) x.crew = sum(team(m, 2, 0, null, null));
        }
        Collections.sort(c, new Comparator<Card>() { public int compare(Card a, Card b) { return a.needs != b.needs ? (a.needs ? 1 : -1) : Double.compare(b.worth, a.worth); } });
        return c;
    }

    // ---- keep or replace ----
    /** What the traits that grow with time add to somebody's Production, happiness, percentages and pay after some days here. */
    private static double[] grown(Man m, int here, int age) {
        double p = 0, h = 0, pc = 0, pay = 0;
        if (m.has.contains("Early Bloomer")) p += age < 40 ? 6 : age < 50 ? 4 : age < 60 ? 2 : 0;
        if (m.has.contains("Late Bloomer")) p += Math.max(0, Math.min(6, (age - 40) / 10 * 2));
        if (m.has.contains("Worn Out")) p -= Math.max(0, Math.min(6, (age - 50) / 10 * 2));
        if (m.has.contains("Diamond in the Rough")) { // if the stat is not known yet, a third of each
            double n = Math.min(4, here / 10);
            p += m.gem == 1 ? n : m.gem == 0 ? n / 3 : 0;
            h += 3 * (m.gem == 3 ? n : m.gem == 0 ? n / 3 : 0);
        }
        if (m.has.contains("Burnout")) { int n = Math.min(3, here / 20); p -= n; h -= 3 * n; }
        if (m.has.contains("Veteran") && here >= 30) pc += 20;
        if (m.has.contains("Climber")) pay += 0.02 * (here / 7);
        return new double[]{p, h, pc, pay};
    }

    /** Coins a day somebody brings from now until they retire, on average, with the sessions left and the energy those cost. */
    static double future(Man m, double energy) {
        int n = m.days();
        double s = 0;
        int step = m.has.contains("Quick Study") ? 2 : 1, room = m.spec < 0 ? 0 : 20 - m.spec;
        double[] now = grown(m, m.here, m.age);
        Man later = copy(m);
        later.bonus += Math.min(room, n * step) / 100.0 * 0.7;
        double one = m.left > 0 ? Math.max(0, session(later, 0)) : 0;
        for (int d = 0; d < n; d++) {
            double[] g = grown(m, m.here + d, m.age + d);
            double happy = Math.max(0, Math.min(100, m.happy + g[1] - now[1])), bonus = m.bonus + (happy - m.happy + Math.min(room, d * step) + g[2] - now[2]) / 100;
            if (m.has.contains("Anchor")) bonus += (happy < 30 ? -0.5 : 0) - (m.happy < 30 ? -0.5 : 0);
            s += Man.POINTS * Math.max(1, m.production + m.extra + g[0] - now[0]) * m.price * bonus - Man.POINTS * m.production * (m.pay + g[3] - now[3]) * m.paid() + one * Math.min(m.left, d);
        }
        return s / n - 10 * energy * m.left / n;
    }

    /** Coins a day that somebody's coworkers earn because of them, and would not without them. */
    static double others(Man m, List<Man> beside) {
        double s = 0;
        boolean comic = false;
        for (Man c : beside) comic |= c.has.contains("Comic");
        for (Man c : beside) {
            double h = (m.has.contains("Foreman") ? 9 : 0) + (m.has.contains("Comic") && !comic ? 10 : 0) - (m.has.contains("Bully") ? 10 : 0);
            if (c.has.contains("Loyal") && h < 0) h /= 2;
            if (h != 0) s -= c.happiness(-h);
            if (m.has.contains("Mentor") && c.production + c.extra - 2 < m.production + m.extra) s += c.free(2);
            for (String pair : new String[]{"Old Friends", "Sweethearts", "Nemesis"}) if (m.has.contains(pair) && c.has.contains(pair)) s += c.percent(pair.equals("Nemesis") ? -15 : pair.equals("Sweethearts") ? 20 : 15);
            // What follows is against a recruit, who is a woman or a man by chance and most likely from a country of their own.
            int good = c.has.contains("Girl Power") ? 1 : c.has.contains("Band of Brothers") ? 2 : 0, bad = c.has.contains("Misogynist") ? 1 : c.has.contains("Misandrist") ? 2 : 0;
            if (m.sex > 0 && good > 0) s += c.percent(m.sex == good ? 7.5 : -7.5);
            if (m.sex > 0 && bad > 0) s -= c.percent(m.sex == bad ? 7.5 : -7.5);
            if (m.home == 1 && c.home == 1) { // the same nationality
                int more = 0;
                for (Man x : beside) if (x != c && x.home == 1) more++;
                if (c.has.contains("Cosmopolitan")) s -= c.free(2);
                if (c.has.contains("Nationalist") && more * 2 < beside.size()) s -= c.happiness(-10);
                if (c.has.contains("Xenophobe") && more == beside.size() - 1) s -= c.both(-2, -5);
            }
            double pay = c.production * c.pay, mine = m.production * m.pay, top = 0, strong = 0;
            for (Man x : beside) if (x != c) { top = Math.max(top, x.production * x.pay); strong = Math.max(strong, x.production + x.extra); }
            if (c.has.contains("Rival") && m.production + m.extra > c.production + c.extra - 3 && strong <= c.production + c.extra - 3) s += c.free(4);
            if (c.has.contains("Envious") && mine > pay) s -= c.happiness(5);
            if (c.has.contains("Prima Donna") && mine >= pay && top < pay) s -= c.percent(20) + c.happiness(10);
            // Twice as many sessions a day bring each of them forward by half the wait.
            if (m.has.contains("Trainer") && c.left > 0) s += Math.max(0, session(c, 0)) * c.left * c.left / 4.0 / m.days();
        }
        return s;
    }
    /** Traits with a worth that is not in the figure, so the player can weigh them. */
    static List<String> unpriced(Man m) {
        List<String> out = new ArrayList<String>();
        for (String n : new String[]{"Recruiter", "Lucky Charm", "Jinx", "Scavenger", "Salvager", "Gambler", "Stockpiler", "Loyal", "Flight Risk"}) if (m.has.contains(n)) out.add(n);
        return out;
    }
    static Man copy(Man m) {
        Man o = new Man();
        o.production = m.production; o.extra = m.extra; o.bonus = m.bonus; o.pay = m.pay; o.happy = m.happy; o.luck = m.luck; o.age = m.age; o.coworkers = m.coworkers; o.left = m.left;
        o.price = m.price; o.market = m.market; o.raw = m.raw; o.engine = m.engine; o.storage = m.storage; o.manage = m.manage; o.spec = m.spec; o.has.addAll(m.has); o.here = m.here; o.gem = m.gem; o.sex = m.sex; o.home = m.home; o.crew = m.crew;
        return o;
    }
    /** Numbers that look random but are the same each time, so a verdict does not change by itself. */
    private static final class Dice { long x = 20270101; double next() { x = x * 16807 % 2147483647L; return x / 2147483647.0; } int of(int lo, int hi) { return lo + (int) (next() * (hi - lo + 1)); } }

    /**
     * What recruits would bring a day over their whole career, lowest first. Each is the best of a hand of three, as the game
     * deals them, trained to the end. where says which factory; company is the percent the employer adds to all output;
     * tool the percent of the tool they would take over; cheer the happiness and extra the Production their coworkers give.
     */
    static double[] recruits(Man where, double company, double energy, int hands) { return recruits(where, company, 0, 0, 0, energy, hands); }
    static double[] recruits(Man where, double company, double tool, double cheer, double extra, double energy, int hands) {
        int[][] points = {{5, 6}, {7, 8}, {10, 11}, {13, 14}, {16, 17}}, potential = {{5, 8}, {5, 9}, {5, 9}, {6, 9}, {6, 10}};
        double[] odds = odds(where.manage, 0), out = new double[hands];
        Dice dice = new Dice();
        for (int h = 0; h < hands; h++) {
            double best = -1e9;
            for (int c = 0; c < 3; c++) {
                double r = dice.next();
                int tier = 0;
                while (tier < 4 && r >= odds[tier]) r -= odds[tier++];
                int[] stat = {1, 1, 1}; // Production, Luck, Responsibility
                for (int left = dice.of(points[tier][0], points[tier][1]) - 3; left > 0; left--) stat[dice.of(0, 2)]++;
                Man m = copy(where);
                m.has.clear(); m.extra = extra; m.spec = 0; m.here = 0;
                m.production = stat[0]; m.luck = stat[1]; m.happy = Math.max(0, Math.min(100, 50 + 3 * stat[2] + cheer)); m.age = dice.of(18, 45); m.left = dice.of(potential[tier][0], potential[tier][1]);
                m.pay = 0.7 + 0.6 * dice.next(); m.bonus = 1 + (company + tool + m.happy - 50) / 100;
                best = Math.max(best, career(m, trait(dice, tier < 2), tool, energy));
            }
            out[h] = best;
        }
        java.util.Arrays.sort(out);
        return out;
    }
    private static String trait(Dice dice, boolean bad) {
        String none = dice.next() < 0.5 ? "Girl Power Misandrist" : "Band of Brothers Misogynist"; // for the other sex only
        double sum = 0;
        for (Object[] o : OFTEN) if (!none.contains((String) o[0]) && (bad || !flawed((String) o[0]))) sum += (Integer) o[1];
        double r = dice.next() * sum;
        for (Object[] o : OFTEN) if (!none.contains((String) o[0]) && (bad || !flawed((String) o[0]))) { r -= (Integer) o[1]; if (r < 0) return (String) o[0]; }
        return "Loyal";
    }
    private static final List<Trait> NAMES = traits(new Man());
    private static boolean flawed(String name) { for (Trait t : NAMES) if (t.name.equals(name)) return t.kind == BAD; return false; }
    /** One recruit from the first day to the last. */
    private static double career(Man m, String trait, double tool, double energy) {
        int n = m.days(), step = trait.equals("Quick Study") ? 2 : 1;
        Man grown = copy(m);
        grown.bonus += 0.17;
        double worth = 0;
        for (Trait t : traits(grown)) if (t.name.equals(trait)) worth = trait.equals("Quick Study") || trait.equals("Handy") && tool <= 0 || trait.equals("Improviser") && tool > 0 ? 0 : trait.equals("Handy") || trait.equals("Improviser") ? t.worth : t.kind == SOMETIMES ? t.worth / 2 : t.worth; // Quick Study is in the days below
        grown.has.add(trait);
        double one = Math.max(0, session(grown, 0)), s = 0;
        for (int d = 0; d < n; d++) s += Man.POINTS * ((m.production + m.extra) * m.price * (m.bonus + Math.min(20, d * step) / 100.0) - m.production * m.pay * m.paid()) + one * Math.min(m.left, d);
        return s / n + worth - 10 * energy * (m.left + 1) / n; // hiring is counted like one session
    }

    // ---- tier list ----
    static final String[] RANKS = {"S", "A", "B", "C", "D", "NO"};
    /** S: 50 coins or more and nothing bad about it. A: from 25, or from 50 with a drawback. B: from 10. C: from 5. D: above 0. */
    static int rank(double coins, boolean flaw) { return coins >= 50 && !flaw ? 0 : coins >= 25 ? 1 : coins >= 10 ? 2 : coins >= 5 ? 3 : coins > 0.5 ? 4 : 5; }
    /**
     * Every card and trait with what it is worth over the rest of their careers: {name, coins, drawback, rarity or -1 for a
     * trait}, best first. For several people it is the average for one of them.
     */
    static List<Object[]> ranked(List<Man> men) {
        java.util.Map<String, Object[]> sum = new java.util.LinkedHashMap<String, Object[]>();
        for (Man m : men) {
            for (int tier = 0; tier < TIERS.length; tier++) for (Card c : cards(m, tier, 0, 0, 0, 0)) if (!c.needs) add(sum, c.name, c.worth * m.days(), c.name.startsWith("Cram") || c.name.startsWith("Long contract"), tier);
            for (Trait t : traits(m)) if (!personal(t.name) && !m.has.contains(t.name)) add(sum, t.name, t.worth * m.days(), t.kind == BAD || t.kind == MIXED, -1);
        }
        List<Object[]> out = new ArrayList<Object[]>();
        for (Object[] x : sum.values()) out.add(new Object[]{x[0], (Double) x[1] / (Integer) x[4], x[2], x[3]});
        Collections.sort(out, new Comparator<Object[]>() { public int compare(Object[] a, Object[] b) { return Double.compare((Double) b[1], (Double) a[1]); } });
        return out;
    }
    private static void add(java.util.Map<String, Object[]> sum, String name, double coins, boolean flaw, int tier) {
        Object[] x = sum.get(name);
        if (x == null) sum.put(name, new Object[]{name, coins, flaw, tier, 1}); else { x[1] = (Double) x[1] + coins; x[4] = (Integer) x[4] + 1; }
    }
}
