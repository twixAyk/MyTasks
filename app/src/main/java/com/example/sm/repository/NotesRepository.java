package com.example.sm.repository;

import java.util.List;

public interface NotesRepository {
    List<String> loadNotes();
    void saveNotes(List<String> notes);
}
