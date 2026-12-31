package com.rog.lootalerts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows the app in Portuguese. The app writes everything in English, and each text is translated when it is drawn, sentence
 * by sentence. So switching language needs no new data, and saved messages follow it too. Unknown texts, such as names, stay as they are.
 */
final class Lang {
    private Lang() { }
    static volatile boolean pt;
    static Locale locale() { return pt ? new Locale("pt", "PT") : Locale.ENGLISH; }

    /** A sentence with changing parts. # is a number, * is any text. */
    private static final class Form {
        final Pattern pattern; final String head, to; final List<Character> kinds = new ArrayList<Character>(); final int fixed;
        Form(String from, String to) {
            StringBuilder p = new StringBuilder("^");
            int n = 0; String head = null;
            for (int i = 0; i < from.length(); i++) {
                char c = from.charAt(i);
                if (c == '#' || c == '*') {
                    if (head == null) head = from.substring(0, i);
                    kinds.add(c);
                    p.append(c == '#' ? "([-+~]?[0-9]+(?:[.,\u00a0][0-9]+)*[KM]?)" : i == 0 ? "((?:(?![.!?\u2026] |\n|; |, ).)+?)" : "((?:(?![.!?\u2026] |\n|; ).)+?)"); // never past the end of a sentence
                } else { n++; if (".+?()[]{}^$|\\".indexOf(c) >= 0) p.append('\\'); p.append(c); }
            }
            pattern = Pattern.compile(p.append('$').toString());
            this.head = head; this.to = to; fixed = n;
        }
    }

    private static final Map<String, String> EXACT = new HashMap<String, String>(), LOOSE = new HashMap<String, String>();
    private static final List<Form> FORMS = new ArrayList<Form>();
    /** Texts already translated, so drawing again is quick. */
    private static final Map<String, String> KNOWN = new HashMap<String, String>();
    /** For the checks: collects what has no translation. */
    static List<String> missed;

    private static void add(String en, String to) {
        if (en.indexOf('#') >= 0 || en.indexOf('*') >= 0) { FORMS.add(new Form(en, to)); return; }
        EXACT.put(en, to);
        String low = en.toLowerCase(Locale.ENGLISH);
        if (!LOOSE.containsKey(low)) LOOSE.put(low, to);
    }
    private static boolean ready;
    private static void load() {
        ready = true;
        for (int i = 0; i < Pt.TEXTS.length; i += 2) add(Pt.TEXTS[i], Pt.TEXTS[i + 1]);
        // Gear: "Rare boots" is "Botas raras", so the ending follows the piece.
        String[] piece = {"knife", "Faca", "f", "gun", "Pistola", "f", "rifle", "Espingarda", "f", "sniper", "Sniper", "f", "tank", "Tanque", "m", "jet", "Jato", "m",
                "helmet", "Capacete", "m", "chest", "Colete", "m", "gloves", "Luvas", "fs", "pants", "Cal\u00e7as", "fs", "boots", "Botas", "fs"};
        String[] rarity = {"Common", "comum", "Uncommon", "incomum", "Rare", "raro", "Epic", "\u00e9pico", "Legendary", "lend\u00e1rio", "Mythic", "m\u00edtico",
                "Com", "com.", "Unc", "inc.", "Leg", "lend."};
        for (int r = 0; r < rarity.length; r += 2) for (int k = 0; k < piece.length; k += 3) {
            String a = rarity[r + 1];
            if (a.charAt(a.length() - 1) == 'o' && piece[k + 2].charAt(0) == 'f') a = a.substring(0, a.length() - 1) + "a";
            if (piece[k + 2].length() > 1 && a.charAt(a.length() - 1) != '.') a = a.charAt(a.length() - 1) == 'm' ? a.substring(0, a.length() - 1) + "ns" : a + "s";
            add(rarity[r] + " " + piece[k], piece[k + 1] + " " + a);
        }
        Collections.sort(FORMS, new Comparator<Form>() { public int compare(Form a, Form b) { // the most exact one first
            boolean x = a.kinds.contains('*'), y = b.kinds.contains('*');
            return x != y ? (x ? 1 : -1) : b.fixed - a.fixed;
        } });
    }

    /** The text in the chosen language. */
    static String tr(String s) {
        if (!pt || s == null || s.length() < 2) return s;
        synchronized (KNOWN) {
            if (!ready) load();
            String r = KNOWN.get(s);
            if (r != null) return r;
            r = whole(s);
            if (r == null) r = sentences(s);
            if (KNOWN.size() > 3000) KNOWN.clear();
            KNOWN.put(s, r);
            return r;
        }
    }
    static String[] all(String[] s) {
        String[] out = new String[s.length];
        for (int i = 0; i < s.length; i++) out[i] = tr(s[i]);
        return out;
    }

    private static String sentences(String s) {
        StringBuilder out = new StringBuilder();
        int from = 0;
        for (int i = 0; i <= s.length(); i++) {
            boolean end = i == s.length(), cut = !end && (s.charAt(i) == '\n' || s.charAt(i) == ' ' && i > 0 && ".!?\u2026".indexOf(s.charAt(i - 1)) >= 0);
            if (!end && !cut) continue;
            out.append(part(s.substring(from, i)));
            if (cut) out.append(s.charAt(i));
            from = i + 1;
        }
        return out.toString();
    }

    private static final String[] BETWEEN = {"; ", ", ", ": ", " + "};
    /** One sentence, or what is between its commas if the whole is not known. */
    private static String part(String s) {
        if (s.trim().length() < 2) return s;
        String r = whole(s);
        if (r != null) return r;
        for (String b : BETWEEN) {
            int at = s.indexOf(b);
            if (at < 0) continue;
            return part(s.substring(0, at)) + b + part(s.substring(at + b.length()));
        }
        if (missed != null && s.matches(".*[A-Za-z]{3}.*") && !s.equals(s.toUpperCase(Locale.ENGLISH)) && !missed.contains(s)) missed.add(s);
        return s;
    }

    /** A text the dictionary knows as it is, or null. A full stop at the end may be there or not. */
    private static String whole(String s) {
        int n = s.length();
        if (n < 2 || s.charAt(n - 1) != '.') return known(s);
        String r = known(s.substring(0, n - 1));
        return r == null ? null : r + ".";
    }
    private static String known(String s) {
        String r = EXACT.get(s);
        if (r != null) return r;
        String low = s.toLowerCase(Locale.ENGLISH);
        r = LOOSE.get(low);
        if (r != null) { // keep how it was written: small or in capitals
            if (s.equals(low)) return r.toLowerCase(Locale.ENGLISH);
            return s.equals(s.toUpperCase(Locale.ENGLISH)) ? r.toUpperCase(Locale.ENGLISH) : r;
        }
        for (Form f : FORMS) {
            if (!s.startsWith(f.head)) continue;
            Matcher m = f.pattern.matcher(s);
            if (!m.find()) continue;
            StringBuilder out = new StringBuilder();
            int k = 0;
            for (int i = 0; i < f.to.length(); i++) {
                char c = f.to.charAt(i);
                if (c != '#' && c != '*') { out.append(c); continue; }
                String got = m.group(++k);
                out.append(c == '#' ? got : part(got));
            }
            return out.toString();
        }
        return null;
    }
}
