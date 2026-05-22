package com.example.sm.data;

import android.content.Context;

import com.example.sm.model.QuickCommand;
import com.example.sm.model.ReminderEntry;

import java.util.List;
import java.util.Map;

public class UserDataStore {

    private final SmartAssistantDatabase database;

    public UserDataStore(Context context) {
        this.database = new SmartAssistantDatabase(context);
        this.database.migrateFromPreferences(context);
    }

    public List<String> loadNotes() {
        return database.loadNotes();
    }

    public void saveNotes(List<String> notes) {
        database.saveNotes(notes);
    }

    public List<QuickCommand> loadCommands() {
        return database.loadCommands();
    }

    public void saveCommands(List<QuickCommand> commands) {
        database.saveCommands(commands);
    }

    public List<String> loadNoteFolders() {
        return database.loadNoteFolders();
    }

    public Map<String, String> loadNoteFolderMapping() {
        return database.loadNoteFolderMapping();
    }

    public void saveNoteFolders(List<String> folders) {
        database.saveNoteFolders(folders);
    }

    public void saveNoteFolderMapping(Map<String, String> mapping) {
        database.saveNoteFolderMapping(mapping);
    }

    public List<ReminderEntry> loadReminders() {
        return database.loadReminders();
    }

    public long saveReminder(String title, long timeMillis) {
        return database.saveReminder(title, timeMillis);
    }

    public int updateReminder(long reminderId, String title, long timeMillis) {
        return database.updateReminder(reminderId, title, timeMillis);
    }

    public int deleteReminder(long reminderId) {
        return database.deleteReminder(reminderId);
    }
}
