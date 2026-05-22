package com.example.sm.repository.impl;

import android.content.Context;

import com.example.sm.data.UserDataStore;
import com.example.sm.repository.NotesRepository;

import java.util.List;

public class SharedPrefsNotesRepository implements NotesRepository {

    private final UserDataStore userDataStore;

    public SharedPrefsNotesRepository(Context context) {
        this.userDataStore = new UserDataStore(context);
    }

    @Override
    public List<String> loadNotes() {
        return userDataStore.loadNotes();
    }

    @Override
    public void saveNotes(List<String> notes) {
        userDataStore.saveNotes(notes);
    }
}
