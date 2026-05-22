package com.example.sm.repository.impl;

import android.content.Context;

import com.example.sm.model.WeatherResult;
import com.example.sm.repository.WeatherRepository;
import com.example.sm.services.WeatherService;

import java.time.LocalDate;

public class YandexWeatherRepository implements WeatherRepository {

    private final WeatherService weatherService;

    public YandexWeatherRepository(Context context) {
        this.weatherService = new WeatherService(context);
    }

    @Override
    public WeatherResult getWeatherForCity(String city, LocalDate travelDate) throws Exception {
        return weatherService.getWeatherForCity(city, travelDate);
    }

    @Override
    public WeatherResult getWeatherForCoordinates(double latitude, double longitude, String city) throws Exception {
        return weatherService.getWeatherForCoordinates(latitude, longitude, city);
    }
}
