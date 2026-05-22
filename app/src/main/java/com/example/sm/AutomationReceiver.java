package com.example.sm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.sm.model.CommandTrigger;
import com.example.sm.services.AutomationScheduler;

public class AutomationReceiver extends BroadcastReceiver {

    public static final String EXTRA_COMMAND_ID = "extra_command_id";
    public static final String EXTRA_TRIGGER_ID = "extra_trigger_id";
    public static final String EXTRA_SCHEDULE_HOUR = "extra_schedule_hour";
    public static final String EXTRA_SCHEDULE_MINUTE = "extra_schedule_minute";
    public static final String EXTRA_SCHEDULE_DAYS = "extra_schedule_days";

    @Override
    public void onReceive(Context context, Intent intent) {
        String commandId = intent.getStringExtra(EXTRA_COMMAND_ID);
        String triggerId = intent.getStringExtra(EXTRA_TRIGGER_ID);
        int hour = intent.getIntExtra(EXTRA_SCHEDULE_HOUR, -1);
        int minute = intent.getIntExtra(EXTRA_SCHEDULE_MINUTE, -1);
        int[] days = intent.getIntArrayExtra(EXTRA_SCHEDULE_DAYS);

        if ((CommandTrigger.DAILY_SCHEDULE.equals(triggerId) || CommandTrigger.WEEKLY_SCHEDULE.equals(triggerId)) && hour >= 0 && minute >= 0) {
            AutomationScheduler.scheduleRecurring(context, commandId, triggerId, hour, minute, days);
        }

        Intent launchIntent = new Intent(context, MainActivity.class);
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        launchIntent.putExtra(EXTRA_COMMAND_ID, commandId);
        context.startActivity(launchIntent);
    }
}
