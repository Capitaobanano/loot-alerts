package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Who should work where, who should hold which tool, and what a manager adds. Everything an employee brings along is taken
 * out of their saved figures once, and what depends on the factory and the people in it is then counted anew for each place.
 */
final class Crew {
    private Crew() { }

    static final class Room { String name, item = ""; double price, place; boolean raw; int engine, storage, most = 3; }
    static final class One {
        Trainer.Man m; String name, item = ""; int at; double tool; // at: the factory they are in now. tool: percent it adds
        double p, h, rest;  // Production, happiness and percent that come along to any factory
        boolean near;       // works beside a friend, a sweetheart or a nemesis now
        /** Percent from a tool, and from the traits that care about one. */
        double tool(double pc) { return pc + (pc > 0 && m.has.contains("Handy") ? 40 : 0) + (pc <= 0 && m.has.contains("Improviser") ? 25 : 0); }
    }
    /** Traits whose worth depends on the place or the people there. */
    static final List<String> TIES = Arrays.asList("Foreman", "Comic", "Bully", "Mentor", "Rival", "Prima Donna", "Envious", "Cosmopolitan", "Xenophobe", "Nationalist", "Sociable", "Loner", "Girl Power",
            "Band of Brothers", "Misandrist", "Misogynist", "Claustrophobe", "Craftsman", "Laborer", "Talks to Machines");
    private static final double DAYS = 30; // a move is judged over the next 30 days, or until they retire

    /** {Production, happiness, percent, coins} of the traits that look at the factory and at who works there. Each one abroad counts as from another country. */
    private static double[] ties(One o, List<One> all, Room r) {
        int c = all.size() - 1, women = 0, men = 0, away = 0, same = 0;
        boolean abroad = o.m.home == 2, local = false;
        for (One x : all) if (x != o) {
            if (x.m.sex == 1) women++; if (x.m.sex == 2) men++;
            if (x.m.home == 2) away++; else { local = true; if (!abroad) same++; }
        }
        int nations = away + (abroad && local ? 1 : 0);
        Set<String> t = o.m.has;
        double p = 0, h = 0, pc = 0, v = 0;
        if (t.contains("Specialist") && !o.item.equals(r.item)) { p -= 3; h -= 5; } // it is for the good they make now
        if (t.contains("Craftsman")) p += r.raw ? -1 : 3;
        if (t.contains("Laborer")) p += r.raw ? 3 : -1;
        if (t.contains("Cosmopolitan")) p += Math.min(4, 2 * nations);
        if (t.contains("Xenophobe") && nations > 0) { p -= 2; h -= 5; }
        if (t.contains("Nationalist") && c > 0 && same * 2 >= c) h += 10;
        if (t.contains("Sociable")) { if (c > 0) pc += 25 * Math.min(2, c); else h -= 10; }
        if (t.contains("Loner") && c == 0) { pc += 100; h += 5; }
        if (t.contains("Girl Power")) pc += 15 * Math.min(2, women);
        if (t.contains("Band of Brothers")) pc += 15 * Math.min(2, men);
        if (t.contains("Misandrist")) pc -= 15 * Math.min(2, men);
        if (t.contains("Misogynist")) pc -= 15 * Math.min(2, women);
        if (t.contains("Claustrophobe") && r.storage < 3) pc -= 20;
        if (t.contains("Talks to Machines") && c == 0) v += r.engine * 24 * r.price;
        return new double[]{p, h, pc, v};
    }
    private static List<One> in(List<One> all, int[] where, int room) { List<One> out = new ArrayList<One>(); for (int i = 0; i < where.length; i++) if (where[i] == room) out.add(all.get(i)); return out; }
    private static List<Trainer.Man> men(List<One> all) { List<Trainer.Man> out = new ArrayList<Trainer.Man>(); for (One o : all) out.add(o.m); return out; }
    static int[] now(List<One> all) { int[] w = new int[all.size()]; for (int i = 0; i < w.length; i++) w[i] = all.get(i).at; return w; }

    /** Takes apart what each of them makes now. */
    static void learn(List<One> all, List<Room> rooms) {
        int[] now = now(all);
        for (int r = 0; r < rooms.size(); r++) {
            List<One> here = in(all, now, r);
            if (here.isEmpty()) continue;
            rooms.get(r).most = Math.max(3, here.size());
            double[] base = Trainer.bare(men(here));
            double[][] e = Trainer.meet(men(here), base);
            for (int i = 0; i < here.size(); i++) {
                One o = here.get(i);
                o.item = rooms.get(r).item;
                double[] t = ties(o, here, rooms.get(r));
                o.p = base[i] - t[0]; o.h = o.m.happy - e[i][1] - t[1];
                o.rest = o.m.bonus * 100 - 100 - (o.m.happy - 50) - o.tool(o.tool) - e[i][2] - t[2] - Math.max(0, o.m.spec) - rooms.get(r).place - (o.m.has.contains("Veteran") && o.m.here >= 30 ? 20 : 0);
                o.near = (o.m.has.contains("Old Friends") || o.m.has.contains("Sweethearts")) && o.rest > 12 || o.m.has.contains("Nemesis") && o.rest < -12;
            }
        }
    }
    /** The 20% for one good, on average over the days looked at. It starts again after a move. */
    private static double days(One o, boolean moved, boolean later) {
        double n = Math.min(DAYS, o.m.days()), s = 0;
        int step = o.m.has.contains("Quick Study") ? 2 : 1;
        double from = moved ? 0 : Math.max(0, o.m.spec);
        if (!later) return from + (o.m.has.contains("Veteran") && !moved && o.m.here >= 30 ? 20 : 0);
        for (int d = 0; d < n; d++) s += Math.min(20, from + step * (d + (moved ? 1 : 0))) + (o.m.has.contains("Veteran") && (moved ? 0 : o.m.here) + d >= 30 ? 20 : 0) - (moved && o.m.has.contains("Creature of Habit") && d < 3 ? 30 : 0);
        return s / n;
    }
    /** Profit a day of each of these people together in a factory. later: on average over the next 30 days, as they get used to it. */
    static double[] earn(List<One> here, Room r, int room, boolean later) {
        int n = here.size();
        List<Trainer.Man> men = men(here);
        double[] base = new double[n], out = new double[n];
        double[][] t = new double[n][];
        for (int i = 0; i < n; i++) { t[i] = ties(here.get(i), here, r); base[i] = Math.max(1, here.get(i).p + t[i][0]); }
        double[][] e = n == 0 ? null : Trainer.meet(men, base);
        for (int i = 0; i < n; i++) {
            One o = here.get(i);
            boolean moved = o.at != room;
            double happy = Math.max(0, Math.min(100, o.h + t[i][1] + e[i][1]));
            double pc = happy - 50 + o.tool(o.tool) + e[i][2] + t[i][2] + o.rest + r.place + days(o, moved, later);
            if (moved && o.near) pc -= o.m.has.contains("Sweethearts") ? 20 : o.m.has.contains("Old Friends") ? 15 : -15;
            out[i] = Trainer.Man.POINTS * ((base[i] + e[i][0]) * (1 + pc / 100) * r.price - o.m.production * o.m.pay * (o.m.market > 0 ? o.m.market : r.price)) + t[i][3];
        }
        return out;
    }
    private static double sum(double[] v) { double s = 0; for (double x : v) s += x; return s; }
    static double total(List<One> all, List<Room> rooms, int[] where, boolean later) { double s = 0; for (int r = 0; r < rooms.size(); r++) s += sum(earn(in(all, where, r), rooms.get(r), r, later)); return s; }

    /** The best place for everybody: swaps and moves from today's places and from mixed ones, until none helps. A move must bring a little to count. */
    static int[] places(List<One> all, List<Room> rooms) {
        int n = all.size();
        int[] now = now(all), best = now.clone();
        if (n == 0) return best;
        double top = total(all, rooms, now, true);
        Map<String, Double> seen = new HashMap<String, Double>();
        int dice = 7;
        for (int start = 0; start < 24; start++) {
            int[] w = now.clone();
            if (start > 0) for (int k = 0; k < (start < 12 ? 3 : n); k++) { dice = (dice * 1103 + 12345) % 100003; int i = dice % n; dice = (dice * 1103 + 12345) % 100003; int j = dice % n, x = w[i]; w[i] = w[j]; w[j] = x; }
            double[] v = new double[rooms.size()];
            for (int r = 0; r < v.length; r++) v[r] = worth(all, rooms, w, r, seen);
            while (true) {
                double gain = 1e-6; int a = -1, b = -1;
                for (int i = 0; i < n; i++) {
                    for (int j = i + 1; j < n; j++) if (w[i] != w[j]) {
                        int p = w[i], q = w[j];
                        w[i] = q; w[j] = p;
                        double g = worth(all, rooms, w, p, seen) + worth(all, rooms, w, q, seen) - v[p] - v[q];
                        w[i] = p; w[j] = q;
                        if (g > gain) { gain = g; a = i; b = j; }
                    }
                    for (int r = 0; r < v.length; r++) if (r != w[i]) {
                        int p = w[i], full = 0;
                        for (int x : w) if (x == r) full++;
                        if (full >= rooms.get(r).most) continue;
                        w[i] = r;
                        double g = worth(all, rooms, w, p, seen) + worth(all, rooms, w, r, seen) - v[p] - v[r];
                        w[i] = p;
                        if (g > gain) { gain = g; a = i; b = -2 - r; }
                    }
                }
                if (a < 0) break;
                int p = w[a];
                if (b >= 0) { w[a] = w[b]; w[b] = p; } else w[a] = -2 - b;
                for (int r : new int[]{p, w[a]}) v[r] = worth(all, rooms, w, r, seen);
            }
            double s = sum(v);
            if (s > top + 1e-6) { top = s; best = w; }
        }
        return best;
    }
    /** One factory with these people, less a little for each who had to move. */
    private static double worth(List<One> all, List<Room> rooms, int[] w, int r, Map<String, Double> seen) {
        StringBuilder k = new StringBuilder(r + ":"); // the same group is worked out once
        for (int i = 0; i < w.length; i++) if (w[i] == r) k.append(i).append(',');
        String key = k.toString();
        Double v = seen.get(key);
        if (v != null) return v;
        List<One> here = in(all, w, r);
        double s = sum(earn(here, rooms.get(r), r, true));
        for (One o : here) if (o.at != r) s -= 0.05;
        seen.put(key, s);
        return s;
    }

    /** What a trait does for the whole factory, in coins a day, with these people. */
    static double tie(List<One> here, Room r, int room, One who, String trait) {
        double with = sum(earn(here, r, room, true));
        boolean had = who.m.has.remove(trait);
        double out = with - sum(earn(here, r, room, true));
        if (had) who.m.has.add(trait);
        return out;
    }
    /** Every trait that depends on the place and does something there: {name, trait, coins}. Strongest first. */
    static List<Object[]> ties(List<One> all, List<Room> rooms, int[] where, int room) {
        List<One> here = in(all, where, room);
        List<Object[]> out = new ArrayList<Object[]>();
        for (One o : here) for (String t : TIES) if (o.m.has.contains(t)) out.add(new Object[]{o.name, t, tie(here, rooms.get(room), room, o, t)});
        Collections.sort(out, new Comparator<Object[]>() { public int compare(Object[] a, Object[] b) { return Double.compare(Math.abs((Double) b[2]), Math.abs((Double) a[2])); } });
        return out;
    }

    // ---- tools ----
    /** Coins a day that one percent more output brings for this person where they are. */
    static double percent(One o) { return o.m.percent(1); }
    /** The best tool for everybody, out of the ones in use now: percent by person. */
    static double[] tools(List<One> all) {
        int n = all.size();
        double[] t = new double[n];
        for (int i = 0; i < n; i++) t[i] = all.get(i).tool;
        while (true) {
            double gain = 0.05; int a = -1, b = -1;
            for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
                One x = all.get(i), y = all.get(j);
                double g = percent(x) * (x.tool(t[j]) - x.tool(t[i])) + percent(y) * (y.tool(t[i]) - y.tool(t[j]));
                if (g > gain) { gain = g; a = i; b = j; }
            }
            if (a < 0) return t;
            double x = t[a]; t[a] = t[b]; t[b] = x;
        }
    }
    /** Tools by rarity: percent, scraps and steel to craft one. Each lasts 500 working hours, about 21 days. */
    static final double[] BOOST = {0, 4.5, 9.5, 16.5, 25.5, 38, 55.5};
    static final double TOOL_DAYS = 500 / 24.0;

    // ---- managers ----
    /** What a manager adds in a factory a day: 2% of what the employees make without bonuses, for each Management point. */
    static double manager(List<One> all, int room, double points) { double s = 0; for (One o : all) if (o.at == room) s += o.m.percent(2 * points); return s; }
}
