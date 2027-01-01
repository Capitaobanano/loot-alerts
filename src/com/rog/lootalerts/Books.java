package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Double-entry books made from the player's own records. Every entry debits one or more accounts and credits others for the
 * same amount, so both sides always add up. Things are kept at what was paid for them: what a factory made or a battle gave
 * cost nothing, and becomes income when it is sold.
 *
 * Saved as {days: {date: {account: [debit, credit]}}, stock: {good: [pieces that were paid for, their cost]},
 * gear: [[id, code, stats, cost]], steel, concrete: pieces inside the factories, built: their cost}.
 */
final class Books {
    private Books() { }

    // What the player owns.
    static final String CASH = "cash", STOCK = "stock", GEAR = "gear", FACTORIES = "factories";
    // Income. TRADE is the gain or loss on things that were bought first, CASES on cases that were bought and opened.
    static final String MADE = "made", PRIZES = "prizes", TRADE = "trade", CASES = "cases", PAY = "pay";
    // Expenses.
    static final String USED = "used", WEAR = "wear", GIFTS = "gifts", FEES = "fees";
    static final String[] OWNED = {CASH, STOCK, GEAR, FACTORIES}, INCOME = {MADE, PRIZES, TRADE, CASES, PAY}, EXPENSE = {USED, WEAR, GIFTS, FEES};
    /** Pieces of steel and concrete put into factories, counted beside the accounts. */
    static final String STEEL = "#steel", CONCRETE = "#concrete";

    /** Food, ammo and pills are bought to be used, so they are an expense at once. */
    static boolean consumed(String good) { return good.matches("bread|steak|cookedFish|lightAmmo|ammo|heavyAmmo|cocain"); }

    private static void note(JSONObject day, String account, double debit, double credit) throws JSONException {
        JSONArray a = day.optJSONArray(account);
        if (a == null) a = new JSONArray("[0,0]");
        day.put(account, a.put(0, a.getDouble(0) + debit).put(1, a.getDouble(1) + credit));
    }
    private static void move(JSONObject day, String debit, String credit, double amount) throws JSONException {
        if (amount < 0) { move(day, credit, debit, -amount); return; }
        if (amount == 0) return;
        note(day, debit, amount, 0);
        note(day, credit, 0, amount);
    }

    private static void store(JSONObject stock, String good, double n, double cost) throws JSONException {
        JSONArray a = stock.optJSONArray(good);
        stock.put(good, a == null ? new JSONArray().put(n).put(cost) : a.put(0, a.getDouble(0) + n).put(1, a.getDouble(1) + cost));
    }
    /** Takes pieces that were paid for out of the stock, as many as there are: {pieces, their cost}. */
    private static double[] take(JSONObject stock, String good, double n) throws JSONException {
        JSONArray a = stock.optJSONArray(good);
        if (a == null || !(n > 0)) return new double[]{0, 0};
        double have = a.getDouble(0), k = Math.min(have, n), cost = have <= 0 ? 0 : a.getDouble(1) * k / have;
        if (have - k < 1e-9) stock.remove(good); else a.put(0, have - k).put(1, a.getDouble(1) - cost);
        return new double[]{k, cost};
    }

    /** A piece that was paid for, {cost, 1 if it came out of a case}, taken off the list; zeros if it was not bought. A piece that was sold has a new id, so its stats count then. */
    private static double[] takeGear(List<JSONArray> gear, JSONObject g, boolean byStats) throws JSONException {
        String id = g.optString("id"), stats = String.valueOf(g.opt("st"));
        int at = -1;
        for (int i = 0; i < gear.size() && at < 0; i++) if (!id.isEmpty() && id.equals(gear.get(i).getString(0))) at = i;
        for (int i = 0; byStats && i < gear.size() && at < 0; i++) if (g.optString("i").equals(gear.get(i).getString(1)) && stats.equals(gear.get(i).getString(2))) at = i;
        if (at < 0) return new double[2];
        JSONArray a = gear.remove(at);
        return new double[]{a.getDouble(3), a.optInt(4)};
    }

    private static int step(JSONObject t, String user) {
        String k = t.optString("transactionType");
        return k.equals("openCase") ? 1 : k.equals("craftItem") || k.equals("dismantleItem") ? 2 : user.equals(t.optString("sellerId")) ? 3 : 0;
    }

    /** Steel and concrete go from the stock into the factories. What was not paid for goes in at no cost. */
    private static void invest(JSONObject o, JSONObject day, String good, double n) throws JSONException {
        if (!(n > 0)) return;
        double cost = take(o.getJSONObject("stock"), good, n)[1];
        o.put(good, o.optDouble(good, 0) + n).put("built", o.optDouble("built", 0) + cost);
        move(day, FACTORIES, STOCK, cost);
        note(day, good.equals("steel") ? STEEL : CONCRETE, n, 0);
    }
    /** A factory was sold or taken down a level: the game gives most of it back. */
    private static void divest(JSONObject o, JSONObject day, String good, double n) throws JSONException {
        double all = o.optDouble("steel", 0) + o.optDouble("concrete", 0);
        if (!(n > 0) || !(all > 0)) return;
        double cost = o.optDouble("built", 0) * Math.min(1, n / all), back = cost * REFUND;
        o.put(good, Math.max(0, o.optDouble(good, 0) - n)).put("built", o.optDouble("built", 0) - cost);
        move(day, STOCK, FACTORIES, back);
        move(day, FEES, FACTORIES, cost - back);
        if (back > 0) store(o.getJSONObject("stock"), good, n * REFUND, back);
        note(day, good.equals("steel") ? STEEL : CONCRETE, 0, n);
    }
    static final double REFUND = 0.8;

    /**
     * Adds new records to the books. built: {steel, concrete} inside the player's factories now, or null if not known.
     * The game does not say when an upgrade was made, so new steel in the factories is taken to be the steel bought last.
     */
    static JSONObject add(JSONObject books, List<JSONObject> records, String user, double[] built, double scrap, long now) throws JSONException {
        JSONObject o = books == null ? new JSONObject() : books;
        if (!o.has("days")) o.put("days", new JSONObject());
        if (!o.has("stock")) o.put("stock", new JSONObject());
        JSONObject days = o.getJSONObject("days"), stock = o.getJSONObject("stock");
        List<JSONArray> gear = new ArrayList<JSONArray>();
        JSONArray kept = o.optJSONArray("gear");
        for (int i = 0; kept != null && i < kept.length(); i++) gear.add(kept.getJSONArray(i));
        List<JSONObject> order = new ArrayList<JSONObject>(records);
        final String me = user;
        Collections.sort(order, new Comparator<JSONObject>() { public int compare(JSONObject p, JSONObject q) {
            int k = p.optString("createdAt").compareTo(q.optString("createdAt"));
            return k != 0 ? k : Integer.compare(step(p, me), step(q, me));
        } });
        double steel = built == null ? 0 : built[0] - o.optDouble("steel", 0), concrete = built == null ? 0 : built[1] - o.optDouble("concrete", 0);
        for (JSONObject t : order) {
            long at = Core.parseTime(t.optString("createdAt"));
            if (at <= 0) continue;
            String date = Core.dayOf(at), type = t.optString("transactionType"), good = t.optString("itemCode");
            if (!days.has(date)) days.put(date, new JSONObject());
            JSONObject day = days.getJSONObject(date);
            double n = t.optDouble("quantity", 1), money = t.optDouble("money", 0);
            if (type.equals("dismantleItem") || type.equals("craftItem") || type.equals("openCase")) {
                List<JSONObject> pieces = Core.gearIn(t);
                if (pieces.isEmpty()) continue;
                JSONObject g = pieces.get(0);
                int r = Core.rarity(g.getString("i"));
                if (type.equals("dismantleItem")) {
                    double cost = takeGear(gear, g, false)[0];
                    if (cost <= 0) continue;
                    double left = cost * Math.min(1, n / Core.SCRAPS[r]); // worn gear gives fewer scraps: the rest was used up
                    move(day, STOCK, GEAR, left);
                    move(day, WEAR, GEAR, cost - left);
                    store(stock, "scraps", n, left);
                } else if (type.equals("craftItem")) {
                    double cost = take(stock, "scraps", n)[1] + take(stock, "steel", Core.STEEL[r])[1];
                    move(day, GEAR, STOCK, cost);
                    if (cost > 0) gear.add(piece(g, cost));
                } else {
                    double cost = take(stock, good, 1)[1], worth = Math.min(cost, Core.SCRAPS[r] * scrap);
                    move(day, GEAR, STOCK, worth);
                    move(day, CASES, STOCK, cost - worth);
                    if (worth > 0) gear.add(piece(g, worth).put(1));
                }
                continue;
            }
            boolean in = user.equals(t.optString("sellerId")), paid = user.equals(t.optString("buyerId"));
            if (in == paid || !(money > 0) || Core.ours(t, in ? "seller" : "buyer")) continue;
            if (type.equals("trading")) {
                if (paid) {
                    move(day, consumed(good) ? USED : STOCK, CASH, money);
                    if (consumed(good)) continue;
                    store(stock, good, n, money);
                    if (good.equals("steel") && steel > 0) { double k = Math.min(steel, n); invest(o, day, good, k); steel -= k; }
                    if (good.equals("concrete") && concrete > 0) { double k = Math.min(concrete, n); invest(o, day, good, k); concrete -= k; }
                } else {
                    double[] had = take(stock, good, n);
                    double part = n > 0 ? money * had[0] / n : 0;
                    move(day, CASH, STOCK, had[1]);
                    move(day, CASH, TRADE, part - had[1]);
                    move(day, CASH, good.matches("scraps|case[0-9]+|woodenCase|toolbox") ? PRIZES : MADE, money - part);
                }
            } else if (type.equals("itemMarket")) {
                List<JSONObject> pieces = Core.gearIn(t);
                if (paid) {
                    move(day, GEAR, CASH, money);
                    for (JSONObject g : pieces) gear.add(piece(g, money / pieces.size()));
                } else {
                    double cost = 0;
                    boolean cased = false;
                    for (JSONObject g : pieces) { double[] had = takeGear(gear, g, true); cost += had[0]; cased |= had[1] > 0; }
                    move(day, CASH, GEAR, cost);
                    move(day, CASH, cost <= 0 ? PRIZES : cased ? CASES : TRADE, money - cost);
                }
            } else if (in) move(day, CASH, PAY, money);
            else move(day, type.equals("donation") || type.equals("articleTip") ? GIFTS : FEES, CASH, money);
        }
        String date = Core.dayOf(now);
        if (books == null) { // the rest was there from the start or never paid for, so it belongs to no day
            if (steel > 0) { o.put("steel", o.optDouble("steel", 0) + steel); steel = 0; }
            if (concrete > 0) { o.put("concrete", o.optDouble("concrete", 0) + concrete); concrete = 0; }
        }
        if (steel > 0 || concrete > 0 || steel < 0 || concrete < 0) {
            if (!days.has(date)) days.put(date, new JSONObject());
            JSONObject day = days.getJSONObject(date);
            invest(o, day, "steel", steel); invest(o, day, "concrete", concrete);
            divest(o, day, "steel", -steel); divest(o, day, "concrete", -concrete);
        }
        JSONArray left = new JSONArray();
        for (JSONArray g : gear) left.put(g);
        String end = Core.dayOf(now - 62 * Core.DAY);
        List<String> gone = new ArrayList<String>();
        Iterator<String> it = days.keys();
        while (it.hasNext()) { String k = it.next(); if (k.compareTo(end) < 0) gone.add(k); }
        for (String k : gone) days.remove(k);
        return o.put("gear", left);
    }
    private static JSONArray piece(JSONObject g, double cost) { try { return new JSONArray().put(g.optString("id")).put(g.optString("i")).put(String.valueOf(g.opt("st"))).put(cost); } catch (JSONException e) { return new JSONArray(); } }

    /** Steel and concrete inside all factories: {steel, concrete}, or null if the saved factories do not say. */
    static double[] built(JSONArray factories, JSONObject costs) {
        double steel = 0, concrete = 0;
        for (int i = 0; i < factories.length(); i++) {
            JSONObject f = factories.optJSONObject(i);
            if (f == null || !f.has("concrete")) return null;
            concrete += f.optDouble("concrete", 0);
            JSONObject up = f.optJSONObject("activeUpgradeLevels");
            for (String kind : UPGRADES) {
                JSONArray c = costs.optJSONArray(kind);
                int level = up == null ? 1 : up.optInt(kind, 1);
                for (int k = 1; c != null && k <= level; k++) steel += c.optDouble(k, 0);
            }
        }
        return factories.length() == 0 ? null : new double[]{steel, concrete};
    }
    static final String[] UPGRADES = {"automatedEngine", "storage", "breakRoom"};

    /** The accounts over some days, counted back from a day (0 today, 1 yesterday): {account: {debit, credit}}. */
    static Map<String, double[]> sum(JSONObject books, int skip, int days, long noon) {
        Map<String, double[]> out = new HashMap<String, double[]>();
        JSONObject all = books.optJSONObject("days");
        for (int i = skip; all != null && i < skip + days; i++) {
            JSONObject d = all.optJSONObject(Core.dayOf(noon - i * Core.DAY));
            if (d == null) continue;
            Iterator<String> it = d.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONArray a = d.optJSONArray(k);
                if (!out.containsKey(k)) out.put(k, new double[2]);
                out.get(k)[0] += a.optDouble(0); out.get(k)[1] += a.optDouble(1);
            }
        }
        return out;
    }
    /** Debit minus credit: what an account gained if it is something owned or an expense. */
    static double net(Map<String, double[]> sums, String account) { double[] a = sums.get(account); return a == null ? 0 : a[0] - a[1]; }
    static double income(Map<String, double[]> sums) { double v = 0; for (String k : INCOME) v -= net(sums, k); return v; }
    static double expenses(Map<String, double[]> sums) { double v = 0; for (String k : EXPENSE) v += net(sums, k); return v; }

    /** The saved reading of wealth nearest to a time, or null if none is within three hours of it. */
    static JSONArray readingAt(JSONArray history, long time) {
        JSONArray best = null;
        for (int i = 0; i < history.length(); i++) {
            JSONArray r = history.optJSONArray(i);
            if (r != null && Math.abs(r.optLong(0) - time) <= 3 * Core.HOUR && (best == null || Math.abs(r.optLong(0) - time) < Math.abs(best.optLong(0) - time))) best = r;
        }
        return best;
    }
}
