package com.example.sm.model;

import android.text.TextUtils;

import java.time.LocalDate;

public class ParsedInsight {

    private final String originalText;
    private final String destinationCity;
    private final LocalDate travelDate;

    public ParsedInsight(String originalText, String destinationCity, LocalDate travelDate) {
        this.originalText = originalText;
        this.destinationCity = destinationCity;
        this.travelDate = travelDate;
    }

    public String getOriginalText() {
        return originalText;
    }

    public String getDestinationCity() {
        return destinationCity;
    }

    public LocalDate getTravelDate() {
        return travelDate;
    }

    public boolean hasDestinationCity() {
        return !TextUtils.isEmpty(destinationCity);
    }

    public String summaryText() {
        StringBuilder builder = new StringBuilder();
        builder.append("Заметка: ").append(originalText);
        if (hasDestinationCity()) {
            builder.append("\nГород: ").append(destinationCity);
        } else {
            builder.append("\nГород не найден автоматически");
        }
        if (travelDate != null) {
            builder.append("\nДата: ").append(travelDate);
        } else {
            builder.append("\nДата не найдена автоматически");
        }
        builder.append("\nДействия: показать погоду, предложить маршрут и создать напоминание.");
        return builder.toString();
    }
}
