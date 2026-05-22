package com.example.sm.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.sm.model.QuickCommand;
import com.example.sm.model.ReminderEntry;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SmartAssistantDatabase extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "smart_assistant.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_NOTES = "notes";
    private static final String COLUMN_NOTE_TEXT = "note_text";
    private static final String COLUMN_NOTE_ORDER = "order_index";

    private static final String TABLE_FOLDERS = "folders";
    private static final String COLUMN_FOLDER_NAME = "folder_name";

    private static final String TABLE_NOTE_FOLDER_MAP = "note_folder_map";
    private static final String COLUMN_NOTE_FOLDER_TEXT = "note_text";
    private static final String COLUMN_MAP_FOLDER_NAME = "folder_name";

    private static final String TABLE_COMMANDS = "commands";
    private static final String COLUMN_COMMAND_ID = "id";
    private static final String COLUMN_COMMAND_JSON = "json";
    private static final String COLUMN_COMMAND_ORDER = "order_index";

    private static final String TABLE_REMINDERS = "reminders";
    private static final String COLUMN_REMINDER_ID = "id";
    private static final String COLUMN_REMINDER_TITLE = "title";
    private static final String COLUMN_REMINDER_TIME = "timeMillis";

    private static final String PREFS_NOTES = "smart_assistant_prefs";
    private static final String KEY_NOTES = "notes_json";
    private static final String KEY_COMMANDS = "commands_json";
    private static final String PREFS_FOLDERS = "smart_notes_folders";
    private static final String KEY_FOLDERS = "folders_json";
    private static final String KEY_NOTE_FOLDERS = "note_folders_json";
    private static final String PREFS_REMINDERS = "smart_assistant_reminders";
    private static final String KEY_REMINDERS = "scheduled_reminders_json";

    private final Context context;

    public SmartAssistantDatabase(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context.getApplicationContext();
        ensureDatabaseFile();
    }

    private void ensureDatabaseFile() {
        File databasePath = context.getDatabasePath(DATABASE_NAME);
        if (databasePath.exists()) {
            return;
        }
        File parentFolder = databasePath.getParentFile();
        if (parentFolder != null && !parentFolder.exists()) {
            parentFolder.mkdirs();
        }
        try (InputStream inputStream = context.getAssets().open(DATABASE_NAME);
             OutputStream outputStream = new FileOutputStream(databasePath)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
        } catch (IOException ignored) {
            // If the asset is not available, the database will be created normally.
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_NOTES + " ("
                + COLUMN_NOTE_TEXT + " TEXT PRIMARY KEY, "
                + COLUMN_NOTE_ORDER + " INTEGER DEFAULT 0"
                + ")");
        db.execSQL("CREATE TABLE " + TABLE_FOLDERS + " ("
                + COLUMN_FOLDER_NAME + " TEXT PRIMARY KEY"
                + ")");
        db.execSQL("CREATE TABLE " + TABLE_NOTE_FOLDER_MAP + " ("
                + COLUMN_NOTE_FOLDER_TEXT + " TEXT PRIMARY KEY, "
                + COLUMN_MAP_FOLDER_NAME + " TEXT"
                + ")");
        db.execSQL("CREATE TABLE " + TABLE_COMMANDS + " ("
                + COLUMN_COMMAND_ID + " TEXT PRIMARY KEY, "
                + COLUMN_COMMAND_JSON + " TEXT NOT NULL, "
                + COLUMN_COMMAND_ORDER + " INTEGER DEFAULT 0"
                + ")");
        db.execSQL("CREATE TABLE " + TABLE_REMINDERS + " ("
                + COLUMN_REMINDER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_REMINDER_TITLE + " TEXT NOT NULL, "
                + COLUMN_REMINDER_TIME + " INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // No upgrade path required for initial version.
    }

    public List<String> loadNotes() {
        List<String> notes = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_NOTES,
                new String[]{COLUMN_NOTE_TEXT},
                null,
                null,
                null,
                null,
                COLUMN_NOTE_ORDER + " ASC"
        )) {
            while (cursor.moveToNext()) {
                notes.add(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE_TEXT)));
            }
        }
        return notes;
    }

    public void saveNotes(List<String> notes) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_NOTES, null, null);
            ContentValues values = new ContentValues();
            for (int i = 0; i < notes.size(); i++) {
                values.clear();
                values.put(COLUMN_NOTE_TEXT, notes.get(i));
                values.put(COLUMN_NOTE_ORDER, i);
                db.insertWithOnConflict(TABLE_NOTES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<String> loadNoteFolders() {
        List<String> folders = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_FOLDERS,
                new String[]{COLUMN_FOLDER_NAME},
                null,
                null,
                null,
                null,
                COLUMN_FOLDER_NAME + " ASC"
        )) {
            while (cursor.moveToNext()) {
                folders.add(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_FOLDER_NAME)));
            }
        }
        return folders;
    }

    public Map<String, String> loadNoteFolderMapping() {
        Map<String, String> mapping = new HashMap<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_NOTE_FOLDER_MAP,
                new String[]{COLUMN_NOTE_FOLDER_TEXT, COLUMN_MAP_FOLDER_NAME},
                null,
                null,
                null,
                null,
                null
        )) {
            while (cursor.moveToNext()) {
                mapping.put(
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NOTE_FOLDER_TEXT)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MAP_FOLDER_NAME))
                );
            }
        }
        return mapping;
    }

    public void saveNoteFolders(List<String> folders) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_FOLDERS, null, null);
            ContentValues values = new ContentValues();
            for (String folder : folders) {
                if (folder == null || folder.trim().isEmpty()) {
                    continue;
                }
                values.clear();
                values.put(COLUMN_FOLDER_NAME, folder);
                db.insertWithOnConflict(TABLE_FOLDERS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void saveNoteFolderMapping(Map<String, String> mapping) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_NOTE_FOLDER_MAP, null, null);
            ContentValues values = new ContentValues();
            for (Map.Entry<String, String> entry : mapping.entrySet()) {
                if (entry.getKey() == null || entry.getKey().trim().isEmpty()) {
                    continue;
                }
                values.clear();
                values.put(COLUMN_NOTE_FOLDER_TEXT, entry.getKey());
                values.put(COLUMN_MAP_FOLDER_NAME, entry.getValue());
                db.insertWithOnConflict(TABLE_NOTE_FOLDER_MAP, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<QuickCommand> loadCommands() {
        List<QuickCommand> commands = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_COMMANDS,
                new String[]{COLUMN_COMMAND_JSON},
                null,
                null,
                null,
                null,
                COLUMN_COMMAND_ORDER + " ASC"
        )) {
            while (cursor.moveToNext()) {
                String json = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_COMMAND_JSON));
                try {
                    commands.add(AutomationJsonMapper.fromJsonString(json));
                } catch (JSONException ignored) {
                }
            }
        }
        return commands;
    }

    public void saveCommands(List<QuickCommand> commands) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_COMMANDS, null, null);
            ContentValues values = new ContentValues();
            for (int i = 0; i < commands.size(); i++) {
                QuickCommand command = commands.get(i);
                values.clear();
                values.put(COLUMN_COMMAND_ID, command.getId());
                try {
                    values.put(COLUMN_COMMAND_JSON, AutomationJsonMapper.toJsonString(command));
                } catch (JSONException ignored) {
                    values.put(COLUMN_COMMAND_JSON, "{}");
                }
                values.put(COLUMN_COMMAND_ORDER, i);
                db.insertWithOnConflict(TABLE_COMMANDS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<ReminderEntry> loadReminders() {
        List<ReminderEntry> reminders = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE_REMINDERS,
                new String[]{COLUMN_REMINDER_ID, COLUMN_REMINDER_TITLE, COLUMN_REMINDER_TIME},
                null,
                null,
                null,
                null,
                COLUMN_REMINDER_TIME + " DESC"
        )) {
            while (cursor.moveToNext()) {
                reminders.add(new ReminderEntry(
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_REMINDER_ID)),
                        cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_REMINDER_TITLE)),
                        cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_REMINDER_TIME))
                ));
            }
        }
        return reminders;
    }

    public long saveReminder(String title, long timeMillis) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_REMINDER_TITLE, title == null ? "" : title);
        values.put(COLUMN_REMINDER_TIME, timeMillis);
        return getWritableDatabase().insert(TABLE_REMINDERS, null, values);
    }

    public int updateReminder(long reminderId, String title, long timeMillis) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_REMINDER_TITLE, title == null ? "" : title);
        values.put(COLUMN_REMINDER_TIME, timeMillis);
        return getWritableDatabase().update(
                TABLE_REMINDERS,
                values,
                COLUMN_REMINDER_ID + " = ?",
                new String[]{String.valueOf(reminderId)}
        );
    }

    public int deleteReminder(long reminderId) {
        return getWritableDatabase().delete(
                TABLE_REMINDERS,
                COLUMN_REMINDER_ID + " = ?",
                new String[]{String.valueOf(reminderId)}
        );
    }

    public void migrateFromPreferences(Context context) {
        if (!isTableEmpty(TABLE_NOTES) || !isTableEmpty(TABLE_COMMANDS) || !isTableEmpty(TABLE_FOLDERS) || !isTableEmpty(TABLE_REMINDERS)) {
            return;
        }

        SharedPreferences notesPrefs = context.getSharedPreferences(PREFS_NOTES, Context.MODE_PRIVATE);
        if (notesPrefs.contains(KEY_NOTES)) {
            String notesJson = notesPrefs.getString(KEY_NOTES, "[]");
            if (notesJson != null) {
                try {
                    JSONArray array = new JSONArray(notesJson);
                    List<String> notes = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        notes.add(array.optString(i));
                    }
                    saveNotes(notes);
                } catch (JSONException ignored) {
                }
            }
        }

        if (notesPrefs.contains(KEY_COMMANDS)) {
            String commandsJson = notesPrefs.getString(KEY_COMMANDS, "[]");
            if (commandsJson != null) {
                try {
                    JSONArray array = new JSONArray(commandsJson);
                    List<QuickCommand> commands = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        try {
                            commands.add(AutomationJsonMapper.fromJsonObject(array.getJSONObject(i)));
                        } catch (JSONException ignored) {
                        }
                    }
                    saveCommands(commands);
                } catch (JSONException ignored) {
                }
            }
        }

        SharedPreferences foldersPrefs = context.getSharedPreferences(PREFS_FOLDERS, Context.MODE_PRIVATE);
        if (foldersPrefs.contains(KEY_FOLDERS)) {
            String foldersJson = foldersPrefs.getString(KEY_FOLDERS, "[]");
            if (foldersJson != null) {
                try {
                    JSONArray array = new JSONArray(foldersJson);
                    List<String> folders = new ArrayList<>();
                    for (int i = 0; i < array.length(); i++) {
                        String folder = array.optString(i).trim();
                        if (!folder.isEmpty()) {
                            folders.add(folder);
                        }
                    }
                    saveNoteFolders(folders);
                } catch (JSONException ignored) {
                }
            }
        }

        if (foldersPrefs.contains(KEY_NOTE_FOLDERS)) {
            String mappingJson = foldersPrefs.getString(KEY_NOTE_FOLDERS, "{}");
            if (mappingJson != null) {
                try {
                    JSONObject object = new JSONObject(mappingJson);
                    Map<String, String> mapping = new HashMap<>();
                    JSONArray names = object.names();
                    if (names != null) {
                        for (int i = 0; i < names.length(); i++) {
                            String note = names.optString(i);
                            String folder = object.optString(note);
                            if (!note.isEmpty() && !folder.isEmpty()) {
                                mapping.put(note, folder);
                            }
                        }
                    }
                    saveNoteFolderMapping(mapping);
                } catch (JSONException ignored) {
                }
            }
        }

        SharedPreferences remindersPrefs = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE);
        if (remindersPrefs.contains(KEY_REMINDERS)) {
            String remindersJson = remindersPrefs.getString(KEY_REMINDERS, "[]");
            if (remindersJson != null) {
                try {
                    JSONArray array = new JSONArray(remindersJson);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject object = array.optJSONObject(i);
                        if (object == null) {
                            continue;
                        }
                        long timeMillis = object.optLong("timeMillis", 0L);
                        String title = object.optString("title", "");
                        if (timeMillis > 0L) {
                            saveReminder(title, timeMillis);
                        }
                    }
                } catch (JSONException ignored) {
                }
            }
        }
    }

    private boolean isTableEmpty(String tableName) {
        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT 1 FROM " + tableName + " LIMIT 1", null)) {
            return !cursor.moveToFirst();
        }
    }
}
