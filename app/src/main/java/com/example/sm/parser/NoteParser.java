package com.example.sm.parser;

import com.example.sm.model.ParsedInsight;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class NoteParser {

    private static final Map<String, Integer> MONTHS = createMonthsMap();

    private NoteParser() {
    }

    public static ParsedInsight parse(String text) {
        String lower = text.toLowerCase(Locale.getDefault());
        String city = parseCity(lower);
        LocalDate date = parseDate(lower);
        return new ParsedInsight(text, city, date);
    }

    private static String parseCity(String text) {
        String[] markers = new String[]{" в ", " во ", " до ", " на "};
        for (String marker : markers) {
            int index = text.lastIndexOf(marker);
            if (index < 0) {
                continue;
            }

            String tail = text.substring(index + marker.length()).trim();
            if (tail.isEmpty()) {
                continue;
            }

            String[] parts = tail.split("[,.;!?:]");
            String city = parts[0].trim().replaceAll("\\b(числа|года|утра|вечера)\\b", "").trim();
            String[] words = city.split("\\s+");
            StringBuilder builder = new StringBuilder();
            for (String word : words) {
                if (word.matches("\\d+")) {
                    break;
                }
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(word);
                if (builder.length() > 40) {
                    break;
                }
            }
            return builder.toString().trim();
        }
        return "";
    }

    private static LocalDate parseDate(String text) {
        String[] words = text.split("\\s+");
        Integer day = null;
        Integer month = null;

        for (int i = 0; i < words.length; i++) {
            String clean = words[i].replaceAll("[^0-9а-я]", "");
            if (!clean.matches("\\d{1,2}")) {
                continue;
            }

            day = Integer.parseInt(clean);
            if (i + 1 < words.length) {
                String maybeMonth = words[i + 1].replaceAll("[^а-я]", "");
                if (MONTHS.containsKey(maybeMonth)) {
                    month = MONTHS.get(maybeMonth);
                }
            }
            break;
        }

        if (day == null) {
            return null;
        }

        LocalDate now = LocalDate.now();
        int resolvedMonth = month != null ? month : now.getMonthValue();

        try {
            LocalDate candidate = LocalDate.of(now.getYear(), resolvedMonth, day);
            if (candidate.isBefore(now)) {
                return month == null ? candidate.plusMonths(1) : candidate.plusYears(1);
            }
            return candidate;
        } catch (Exception exception) {
            return null;
        }
    }

    private static Map<String, Integer> createMonthsMap() {
        Map<String, Integer> months = new HashMap<>();
        months.put("января", 1);
        months.put("февраля", 2);
        months.put("марта", 3);
        months.put("апреля", 4);
        months.put("мая", 5);
        months.put("июня", 6);
        months.put("июля", 7);
        months.put("августа", 8);
        months.put("сентября", 9);
        months.put("октября", 10);
        months.put("ноября", 11);
        months.put("декабря", 12);
        return months;
    }
}
