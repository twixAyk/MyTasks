package com.example.sm.model;

public final class CommandTrigger {

    public static final String MANUAL = "manual";
    public static final String APP_START = "app_start";
    public static final String CHARGING = "charging";
    public static final String TIME_ONCE = "time_once";
    public static final String DAILY_SCHEDULE = "daily_schedule";
    public static final String WEEKLY_SCHEDULE = "weekly_schedule";

    private CommandTrigger() {
    }

    public static String labelFor(String triggerId) {
        switch (triggerId) {
            case APP_START:
                return "Когда открыл приложение";
            case CHARGING:
                return "Когда поставил на зарядку";
            case TIME_ONCE:
                return "По времени";
            case DAILY_SCHEDULE:
                return "По расписанию";
            case WEEKLY_SCHEDULE:
                return "По дням недели";
            case MANUAL:
            default:
                return "По кнопке";
        }
    }
}
