package com.example.sm.services;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.example.sm.AutomationReceiver;
import com.example.sm.model.CommandTrigger;
import com.example.sm.model.QuickCommand;

import java.util.Calendar;
import java.util.ArrayList;
import java.util.List;

public final class AutomationScheduler {

    private AutomationScheduler() {
    }

    public static void schedule(Context context, QuickCommand command) {
        cancel(context, command);
        if (CommandTrigger.TIME_ONCE.equals(command.getTriggerId())) {
            scheduleExact(context, command, false);
        } else if (CommandTrigger.DAILY_SCHEDULE.equals(command.getTriggerId()) || CommandTrigger.WEEKLY_SCHEDULE.equals(command.getTriggerId())) {
            scheduleExact(context, command, true);
        }
    }

    public static void cancel(Context context, QuickCommand command) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        alarmManager.cancel(buildPendingIntent(context, command.getId(), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }

    public static void scheduleRecurring(Context context, String commandId, String triggerId, int hour, int minute, int[] days) {
        List<Integer> scheduleDays = new ArrayList<>();
        if (days != null) {
            for (int day : days) {
                scheduleDays.add(day);
            }
        }
        QuickCommand synthetic = new QuickCommand(commandId, "", "", null, triggerId, hour, minute, scheduleDays);
        scheduleExact(context, synthetic, true);
    }

    private static void scheduleExact(Context context, QuickCommand command, boolean daily) {
        if (command.getScheduleHour() < 0 || command.getScheduleMinute() < 0) {
            return;
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        Calendar calendar = nextTriggerCalendar(command);

        Intent intent = new Intent(context, AutomationReceiver.class);
        intent.putExtra(AutomationReceiver.EXTRA_COMMAND_ID, command.getId());
        intent.putExtra(AutomationReceiver.EXTRA_TRIGGER_ID, daily ? command.getTriggerId() : CommandTrigger.TIME_ONCE);
        intent.putExtra(AutomationReceiver.EXTRA_SCHEDULE_HOUR, command.getScheduleHour());
        intent.putExtra(AutomationReceiver.EXTRA_SCHEDULE_MINUTE, command.getScheduleMinute());
        int[] days = new int[command.getScheduleDays().size()];
        for (int i = 0; i < command.getScheduleDays().size(); i++) {
            days[i] = command.getScheduleDays().get(i);
        }
        intent.putExtra(AutomationReceiver.EXTRA_SCHEDULE_DAYS, days);

        alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                buildPendingIntent(context, command.getId(), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE, intent)
        );
    }

    private static Calendar nextTriggerCalendar(QuickCommand command) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.set(Calendar.HOUR_OF_DAY, command.getScheduleHour());
        calendar.set(Calendar.MINUTE, command.getScheduleMinute());

        if (CommandTrigger.WEEKLY_SCHEDULE.equals(command.getTriggerId()) && !command.getScheduleDays().isEmpty()) {
            for (int i = 0; i < 8; i++) {
                int day = calendar.get(Calendar.DAY_OF_WEEK);
                boolean sameDayFuture = i == 0 && calendar.getTimeInMillis() > System.currentTimeMillis();
                if (command.getScheduleDays().contains(day) && sameDayFuture) {
                    return calendar;
                }
                if (i > 0 && command.getScheduleDays().contains(day)) {
                    return calendar;
                }
                calendar.add(Calendar.DAY_OF_YEAR, 1);
                calendar.set(Calendar.HOUR_OF_DAY, command.getScheduleHour());
                calendar.set(Calendar.MINUTE, command.getScheduleMinute());
            }
        }

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }
        return calendar;
    }

    private static PendingIntent buildPendingIntent(Context context, String commandId, int flags) {
        Intent intent = new Intent(context, AutomationReceiver.class);
        intent.putExtra(AutomationReceiver.EXTRA_COMMAND_ID, commandId);
        return buildPendingIntent(context, commandId, flags, intent);
    }

    private static PendingIntent buildPendingIntent(Context context, String commandId, int flags, Intent intent) {
        return PendingIntent.getBroadcast(
                context,
                commandId == null ? 0 : commandId.hashCode(),
                intent,
                flags
        );
    }
}
