package com.example.sm.model;

public class ReminderEntry {

    private final long id;
    private final String title;
    private final long timeMillis;

    public ReminderEntry(long id, String title, long timeMillis) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.timeMillis = timeMillis;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public long getTimeMillis() {
        return timeMillis;
    }
}
