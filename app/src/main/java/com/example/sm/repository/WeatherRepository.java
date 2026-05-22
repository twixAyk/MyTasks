package com.example.sm.repository;

import com.example.sm.model.WeatherResult;

import java.time.LocalDate;

public interface WeatherRepository {
    WeatherResult getWeatherForCity(String city, LocalDate travelDate) throws Exception;
    WeatherResult getWeatherForCoordinates(double latitude, double longitude, String city) throws Exception;
}
