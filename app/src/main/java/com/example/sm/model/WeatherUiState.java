package com.example.sm.model;

public class WeatherUiState {

    private final boolean loading;
    private final String presentation;
    private final String errorMessage;

    private WeatherUiState(boolean loading, String presentation, String errorMessage) {
        this.loading = loading;
        this.presentation = presentation;
        this.errorMessage = errorMessage;
    }

    public static WeatherUiState loading() {
        return new WeatherUiState(true, null, null);
    }

    public static WeatherUiState success(String presentation) {
        return new WeatherUiState(false, presentation, null);
    }

    public static WeatherUiState error(String errorMessage) {
        return new WeatherUiState(false, null, errorMessage);
    }

    public boolean isLoading() {
        return loading;
    }

    public String getPresentation() {
        return presentation;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean hasError() {
        return errorMessage != null && !errorMessage.isEmpty();
    }
}
