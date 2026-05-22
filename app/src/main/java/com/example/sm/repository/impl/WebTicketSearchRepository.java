package com.example.sm.repository.impl;

import com.example.sm.model.TicketSearchResult;
import com.example.sm.repository.TicketSearchRepository;

public class WebTicketSearchRepository implements TicketSearchRepository {

    @Override
    public TicketSearchResult buildSearch(String from, String to, String date) {
        String query = "билеты " + from + " " + to + " " + date;
        String presentation = "Открыт внешний поиск по запросу: " + from + " -> " + to + ", " + date + ".";
        return new TicketSearchResult(query, presentation);
    }
}
