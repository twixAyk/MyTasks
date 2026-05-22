package com.example.sm.repository;

import com.example.sm.model.TravelPlanResult;

import java.time.LocalDate;

public interface TravelPlannerRepository {
    TravelPlanResult buildPlan(String from, String to, LocalDate date, boolean preciseLocation);
}
