package com.rog.lootalerts;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;
import org.json.JSONObject;

/** The home screen widget: the next prize worth going for, its countdown and your health. It shows saved data only. */
public class Widget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { update(c); }

    static void update(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            ComponentName me = new ComponentName(c, Widget.class);
            int[] ids = m == null ? null : m.getAppWidgetIds(me);
            if (ids == null || ids.length == 0) return;
            m.updateAppWidget(me, draw(c, System.currentTimeMillis()));
        } catch (RuntimeException ignored) { } // a home screen without widgets
    }

    static RemoteViews draw(Context c, long now) {
        SharedPreferences p = Scanner.prefs(c);
        Scanner.language(p);
        Core.Player me = p.contains("outsider") ? null : Scanner.player(p);
        if (me != null && me.refused()) me = null;
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        Core.Step s = me == null ? null : next(p, me, now);
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.widget, PendingIntent.getActivity(c, 21, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        if (s == null) {
            v.setTextViewText(R.id.prize, Lang.tr(me == null ? "Open the app to start" : "No snipe pays right now"));
            v.setTextColor(R.id.prize, MainActivity.TEXT);
            v.setTextViewText(R.id.where, "");
            v.setViewVisibility(R.id.time, View.GONE);
        } else {
            JSONObject o = s.aims.get(0).row;
            int k = Core.rarity(o.optString("i"));
            v.setTextViewText(R.id.prize, Lang.tr(Core.RARITY[k] + " " + Core.itemName(o.optString("i"))).toUpperCase() + "  " + s.hits + (s.hits == 1 ? " HIT" : " HITS"));
            v.setTextColor(R.id.prize, MainActivity.RARITY_COLOR[k]);
            v.setTextViewText(R.id.where, Lang.tr(Core.need(s.damage) + " damage, " + o.optString("t")));
            v.setViewVisibility(R.id.time, View.VISIBLE);
            v.setChronometer(R.id.time, SystemClock.elapsedRealtime() + s.closes - now, null, true);
            v.setBoolean(R.id.time, "setCountDown", true);
            Intent battle = new Intent(Intent.ACTION_VIEW, Uri.parse(s.aims.get(0).battle)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            v.setOnClickPendingIntent(R.id.snipe, PendingIntent.getActivity(c, 22, battle, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            // Move on to the next one when this closes. It does not wake the phone.
            ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).set(AlarmManager.RTC, s.closes + 2000, PendingIntent.getBroadcast(c, 23,
                    new Intent(c, Widget.class).setAction("next"), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        if (s == null) v.setOnClickPendingIntent(R.id.snipe, PendingIntent.getActivity(c, 21, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        v.setTextViewText(R.id.health, me == null ? "" : Lang.tr(Core.exact(me.healthAt(now)) + "/" + Core.most(me.maxHealth) + " HP, " + me.hitsAt(now) + (me.hitsAt(now) == 1 ? " hit" : " hits") + " (" + Core.brief(Math.round(Scanner.usual(p, me).damageAt(now))) + " damage)"
                + (p.getLong("last", 0) > 0 ? ". Read " + Scanner.time(p.getLong("last", 0)) : "")));
        return v;
    }

    @Override public void onReceive(Context c, Intent i) { if ("next".equals(i.getAction())) update(c); else super.onReceive(c, i); }

    /** The first step of the best plan for the health the player will have, with the filters of the Snipes tab. */
    static Core.Step next(SharedPreferences p, Core.Player me, long now) {
        List<Core.Step> steps = Core.plan(Scanner.aims(p, now), me, 0, Scanner.hitCost(p, me)).steps;
        return steps.isEmpty() ? null : steps.get(0);
    }
}
