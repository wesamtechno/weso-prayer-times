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
 * The small home screen widget: the next prayer with its time, how long is left in
 * words, and the clock. It is deliberately two lines, because a two by one widget has
 * room for two lines at a readable size and nothing more.
 */
public class WidgetProvider extends AppWidgetProvider {

    public static final String ACTION_TICK = "com.weso.salat.WIDGET_TICK";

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
        if (intent != null && ACTION_TICK.equals(intent.getAction())) {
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
            ComponentName cn = new ComponentName(ctx, WidgetProvider.class);
            int[] ids = mgr.getAppWidgetIds(cn);
            if (ids == null || ids.length == 0) {
                return;
            }
            NextPrayer np = NextPrayer.compute(ctx);
            String name = ctx.getString(NextPrayer.SLOT_LABEL[np.slot]);
            String time = NextPrayer.formatTime(np.at);
            String left = Widgets.countdown(ctx, np.at - System.currentTimeMillis());
            PendingIntent open = Widgets.open(ctx, 21);

            for (int id : ids) {
                Bundle o = mgr.getAppWidgetOptions(id);
                int width = o != null
                        ? o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180) : 180;
                int layout = width >= 250 ? R.layout.widget_wide : R.layout.widget;
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout);
                rv.setTextViewText(R.id.w_prayer, name);
                rv.setTextViewText(R.id.w_time, time);
                rv.setTextViewText(R.id.w_count, left);
                rv.setOnClickPendingIntent(R.id.w_root, open);
                mgr.updateAppWidget(id, rv);
            }
        } catch (Throwable ignored) {
        }
    }
}
