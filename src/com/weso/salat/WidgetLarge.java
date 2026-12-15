package com.weso.salat;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

/**
 * The four by two home screen widget: the clock, the next prayer as the hero, how long
 * is left in words, and the whole day's five times underneath with the next one in gold.
 */
public class WidgetLarge extends AppWidgetProvider {

    private static final int[] NAME_IDS = {
            R.id.lw_n0, R.id.lw_n1, R.id.lw_n2, R.id.lw_n3, R.id.lw_n4
    };
    private static final int[] TIME_IDS = {
            R.id.lw_t0, R.id.lw_t1, R.id.lw_t2, R.id.lw_t3, R.id.lw_t4
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        render(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
                                          int appWidgetId, Bundle newOptions) {
        render(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && WidgetProvider.ACTION_TICK.equals(intent.getAction())) {
            render(context);
        }
    }

    public static void render(Context context) {
        Context ctx = context.getApplicationContext();
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
            if (mgr == null) {
                return;
            }
            ComponentName cn = new ComponentName(ctx, WidgetLarge.class);
            int[] ids = mgr.getAppWidgetIds(cn);
            if (ids == null || ids.length == 0) {
                return;
            }
            NextPrayer np = NextPrayer.compute(ctx);
            String name = ctx.getString(NextPrayer.SLOT_LABEL[np.slot]);
            String time = NextPrayer.formatTime(np.at);
            String left = Widgets.countdown(ctx, np.at - System.currentTimeMillis());
            String[] day = Widgets.dayTimes(ctx);
            int accent = ctx.getColor(R.color.accent);
            int normal = ctx.getColor(R.color.text);
            int dim = ctx.getColor(R.color.textSecondary);
            PendingIntent open = Widgets.open(ctx, 22);

            for (int id : ids) {
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_big);
                rv.setTextViewText(R.id.lw_prayer, name);
                rv.setTextViewText(R.id.lw_time, time);
                rv.setTextViewText(R.id.lw_count, left);
                for (int i = 0; i < 5; i++) {
                    boolean next = i == np.slot && !np.tomorrow;
                    rv.setTextViewText(NAME_IDS[i], ctx.getString(NextPrayer.SLOT_LABEL[i]));
                    rv.setTextViewText(TIME_IDS[i], day[i]);
                    rv.setTextColor(NAME_IDS[i], next ? accent : dim);
                    rv.setTextColor(TIME_IDS[i], next ? accent : normal);
                }
                rv.setOnClickPendingIntent(R.id.lw_root, open);
                mgr.updateAppWidget(id, rv);
            }
        } catch (Throwable ignored) {
        }
    }
}
