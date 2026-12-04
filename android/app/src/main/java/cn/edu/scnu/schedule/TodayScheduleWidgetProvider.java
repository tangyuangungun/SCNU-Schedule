package cn.edu.scnu.schedule;

import android.appwidget.AppWidgetManager;
import android.content.Context;

public class TodayScheduleWidgetProvider extends ScheduleWidgetProvider {
    @Override
    protected int variant() {
        return ScheduleWidgetRenderer.VARIANT_TODAY;
    }

    @Override
    protected int layoutId() {
        return R.layout.widget_schedule_today;
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        super.onUpdate(context, manager, appWidgetIds);
        WidgetRefreshScheduler.scheduleNext(context);
    }
}
