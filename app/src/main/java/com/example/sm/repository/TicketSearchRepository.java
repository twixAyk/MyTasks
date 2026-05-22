package com.example.sm.repository;

import com.example.sm.model.TicketSearchResult;

public interface TicketSearchRepository {
    TicketSearchResult buildSearch(String from, String to, String date);
}
