package com.example.sm.model;

public class TicketSearchResult {

    private final String query;
    private final String presentation;

    public TicketSearchResult(String query, String presentation) {
        this.query = query;
        this.presentation = presentation;
    }

    public String getQuery() {
        return query;
    }

    public String getPresentation() {
        return presentation;
    }
}
