package com.example.sm.ui;

import android.view.View;
import android.widget.ScrollView;

import java.util.HashMap;
import java.util.Map;

public class SectionController {

    private final Map<Integer, ScrollView> sections = new HashMap<>();

    public SectionController register(int itemId, ScrollView section) {
        sections.put(itemId, section);
        return this;
    }

    public void show(int itemId) {
        for (Map.Entry<Integer, ScrollView> entry : sections.entrySet()) {
            entry.getValue().setVisibility(entry.getKey() == itemId ? View.VISIBLE : View.GONE);
        }
    }
}
