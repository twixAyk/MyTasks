package com.example.sm.model;

public class TravelPlanResult {

    private final String presentation;
    private final String searchQuery;

    public TravelPlanResult(String presentation, String searchQuery) {
        this.presentation = presentation;
        this.searchQuery = searchQuery;
    }

    public String getPresentation() {
        return presentation;
    }

    public String getSearchQuery() {
        return searchQuery;
    }
}
