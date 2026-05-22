package com.example.sm.services;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;

import com.example.sm.BuildConfig;
import com.example.sm.model.WeatherResult;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class WeatherService {

    private final Context context;

    public WeatherService(Context context) {
        this.context = context.getApplicationContext();
    }

    public WeatherResult getWeatherForCity(String city, LocalDate travelDate) throws IOException, JSONException {
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
        List<Address> addresses = geocoder.getFromLocationName(normalizeCity(city), 1);
        if (addresses == null || addresses.isEmpty()) {
            throw new IOException("Не удалось определить координаты для " + city);
        }

        Address address = addresses.get(0);
        return loadWeather(address.getLatitude(), address.getLongitude(), normalizeCity(city), travelDate, 7);
    }

    public WeatherResult getWeatherForCoordinates(double latitude, double longitude, String city) throws IOException, JSONException {
        return loadWeather(latitude, longitude, city, null, 1);
    }

    private WeatherResult loadWeather(double latitude, double longitude, String city, LocalDate travelDate, int limit)
            throws IOException, JSONException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL("https://api.weather.yandex.ru/v2/forecast?lat=" + latitude
                    + "&lon=" + longitude
                    + "&limit=" + limit
                    + "&hours=false&extra=false");
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("X-Yandex-Weather-Key", BuildConfig.YANDEX_WEATHER_API_KEY);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            String body = readFully(stream);
            if (status < 200 || status >= 300) {
                throw new IOException("Weather API " + status + ": " + body);
            }

            return parseWeatherResponse(body, city, travelDate);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private WeatherResult parseWeatherResponse(String body, String city, LocalDate travelDate) throws JSONException, IOException {
        JSONObject root = new JSONObject(body);
        JSONObject fact = root.optJSONObject("fact");
        JSONArray forecasts = root.optJSONArray("forecasts");

        if (travelDate != null && forecasts != null) {
            String targetDate = travelDate.toString();
            for (int index = 0; index < forecasts.length(); index++) {
                JSONObject forecast = forecasts.optJSONObject(index);
                if (forecast == null || !targetDate.equals(forecast.optString("date"))) {
                    continue;
                }

                JSONObject parts = forecast.optJSONObject("parts");
                JSONObject day = parts != null ? parts.optJSONObject("day") : null;
                int avgTemp = day != null ? day.optInt("temp_avg", Integer.MIN_VALUE) : Integer.MIN_VALUE;
                String condition = day != null ? translateCondition(day.optString("condition")) : "без описания";
                if (avgTemp != Integer.MIN_VALUE) {
                    return new WeatherResult(city + ", " + formatDate(travelDate) + ": около " + avgTemp + "°C, " + condition);
                }
            }
        }

        if (fact == null) {
            throw new IOException("Нет текущих погодных данных");
        }

        int temp = fact.optInt("temp");
        String condition = translateCondition(fact.optString("condition"));
        return new WeatherResult(city + ": сейчас " + temp + "°C, " + condition);
    }

    private String readFully(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    private String translateCondition(String condition) {
        switch (condition) {
            case "clear":
                return "ясно";
            case "partly-cloudy":
                return "малооблачно";
            case "cloudy":
                return "облачно с прояснениями";
            case "overcast":
                return "пасмурно";
            case "light-rain":
                return "небольшой дождь";
            case "rain":
                return "дождь";
            case "heavy-rain":
                return "сильный дождь";
            case "showers":
                return "ливень";
            case "wet-snow":
                return "дождь со снегом";
            case "light-snow":
                return "небольшой снег";
            case "snow":
                return "снег";
            case "snow-showers":
                return "снегопад";
            case "hail":
                return "град";
            case "thunderstorm":
                return "гроза";
            case "thunderstorm-with-rain":
                return "дождь с грозой";
            case "thunderstorm-with-hail":
                return "гроза с градом";
            default:
                return "без уточнения";
        }
    }

    private String normalizeCity(String city) {
        if (city == null || city.trim().isEmpty()) {
            return city;
        }

        String normalized = city.trim().toLowerCase(Locale.getDefault());
        Map<String, String> aliases = new HashMap<>();
        aliases.put("москву", "Москва");
        aliases.put("москва", "Москва");
        aliases.put("питер", "Санкт-Петербург");
        aliases.put("санкт петербург", "Санкт-Петербург");
        aliases.put("спб", "Санкт-Петербург");
        aliases.put("казань", "Казань");
        aliases.put("екатеринбург", "Екатеринбург");
        if (aliases.containsKey(normalized)) {
            return aliases.get(normalized);
        }

        String[] words = normalized.split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return builder.toString();
    }

    private String formatDate(LocalDate date) {
        return date.getDayOfMonth() + " " + date.getMonth().name().toLowerCase(Locale.getDefault());
    }
}
