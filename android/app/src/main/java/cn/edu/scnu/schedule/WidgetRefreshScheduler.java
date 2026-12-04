package cn.edu.scnu.schedule;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

final class WidgetRefreshScheduler {
    private static final int REQUEST_CODE = 778899;

    private WidgetRefreshScheduler() {}

    static void scheduleNext(Context context) {
        Context appContext = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(appContext);
        int[] ids = manager.getAppWidgetIds(new ComponentName(appContext, TodayScheduleWidgetProvider.class));
        if (ids.length == 0) return;

        LocalDate today = LocalDate.now();
        SemesterCalendar.Semester semester = SemesterCalendar.resolve(today);
        int week = semester.weekFor(today);
        LocalTime latestEnd = null;
        List<Course> courses = AppPrefs.courses(appContext);
        for (Course course : courses) {
            if (!course.occursInWeek(week)
                    || course.weekdayNumber() != today.getDayOfWeek().getValue()) continue;
            LocalTime end = courseEnd(course);
            if (end != null && (latestEnd == null || end.isAfter(latestEnd))) latestEnd = end;
        }

        LocalDateTime trigger = LocalTime.now().isBefore(latestEnd == null ? LocalTime.MIN : latestEnd)
                && latestEnd != null
                ? today.atTime(latestEnd)
                : today.plusDays(1).atStartOfDay().plusMinutes(1);
        long triggerAt = trigger.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();

        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;
        Intent intent = new Intent(appContext, WidgetRefreshReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent, flags);
        alarmManager.cancel(pending);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
            }
        } catch (SecurityException ignored) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending);
        }
    }

    private static LocalTime courseEnd(Course course) {
        try {
            String value = course.time == null ? "" : course.time.split("、")[0].trim();
            int dash = value.indexOf('-');
            if (dash < 0) return null;
            value = value.substring(dash + 1).trim();
            return value.isEmpty() ? null : LocalTime.parse(value);
        } catch (Exception ignored) {
            return null;
        }
    }
}
