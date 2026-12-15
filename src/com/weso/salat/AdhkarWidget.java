package com.weso.salat;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * The adhkar widget: one dhikr at a time from the morning and evening set, in a size
 * that reads from arm's length. It moves on when he taps and at no other time, because
 * anything else would need the app awake.
 */
public class AdhkarWidget extends AppWidgetProvider {

    public static final String ACTION_NEXT = "com.weso.salat.ADHKAR_WIDGET_NEXT";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        render(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ACTION_NEXT.equals(intent.getAction())) {
            int size = size(context);
            int i = Prefs.adhkarWidgetIndex(context);
            Prefs.setAdhkarWidgetIndex(context, size > 0 ? (i + 1) % size : 0);
            render(context);
        }
    }

    private static int size(Context ctx) {
        Adhkar.Chapter c = Adhkar.morningEvening(ctx);
        return c == null ? 0 : c.items.size();
    }

    public static void render(Context context) {
        Context ctx = context.getApplicationContext();
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            if (mgr == null) {
                return;
            }
            ComponentName cn = new ComponentName(ctx, AdhkarWidget.class);
            int[] ids = mgr.getAppWidgetIds(cn);
            if (ids == null || ids.length == 0) {
                return;
            }
            Adhkar.Chapter c = Adhkar.morningEvening(ctx);
            if (c == null || c.items.isEmpty()) {
                return;
            }
            int i = Math.abs(Prefs.adhkarWidgetIndex(ctx)) % c.items.size();
            Adhkar.Item it = c.items.get(i);

            Intent next = new Intent(ctx, AdhkarWidget.class);
            next.setAction(ACTION_NEXT);
            PendingIntent nextPi = PendingIntent.getBroadcast(ctx, 23, next,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Intent open = new Intent(ctx, AdhkarActivity.class);
            open.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_CHAPTER);
            open.putExtra(AdhkarActivity.EXTRA_CHAPTER, c.num);
            PendingIntent openPi = PendingIntent.getActivity(ctx, 24, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            for (int id : ids) {
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_adhkar);
                rv.setTextViewText(R.id.ah_title, c.title);
                rv.setTextViewText(R.id.ah_text, it.text);
                String count = it.repeat != null && it.repeat.length() > 0 ? it.repeat
                        : (it.ref != null ? it.ref : "");
                rv.setTextViewText(R.id.ah_count, count);
                rv.setOnClickPendingIntent(R.id.ah_root, openPi);
                rv.setOnClickPendingIntent(R.id.ah_next, nextPi);
                rv.setOnClickPendingIntent(R.id.ah_text, nextPi);
                mgr.updateAppWidget(id, rv);
            }
        } catch (Throwable ignored) {
        }
    }
}
