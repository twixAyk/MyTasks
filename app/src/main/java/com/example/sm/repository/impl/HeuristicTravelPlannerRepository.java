package com.example.sm.repository.impl;

import com.example.sm.model.TravelPlanResult;
import com.example.sm.repository.TravelPlannerRepository;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class HeuristicTravelPlannerRepository implements TravelPlannerRepository {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final Set<String> AIRPORT_CITIES = new HashSet<>(Arrays.asList(
            "москва",
            "санкт-петербург",
            "екатеринбург",
            "казань",
            "сочи",
            "новосибирск",
            "самара",
            "пермь",
            "уфа",
            "челябинск",
            "омск",
            "красноярск",
            "тюмень",
            "нижний новгород",
            "ростов-на-дону"
    ));

    private static final Map<String, String> AIRPORT_HUBS = createAirportHubs();

    @Override
    public TravelPlanResult buildPlan(String from, String to, LocalDate date, boolean preciseLocation) {
        String origin = sanitizeCity(from);
        String destination = sanitizeCity(to);
        String formattedDate = date == null ? "без точной даты" : DATE_FORMATTER.format(date);
        String originHub = resolveHub(origin);
        String destinationHub = resolveHub(destination);
        boolean originHasAirport = hasAirport(origin);
        boolean destinationHasAirport = hasAirport(destination);

        StringBuilder presentation = new StringBuilder();
        presentation.append("Откуда: ").append(origin).append('\n');
        presentation.append("Куда: ").append(destination).append('\n');
        presentation.append("Дата: ").append(formattedDate).append('\n');
        if (preciseLocation) {
            presentation.append("Отправление определено по вашему текущему местоположению.\n\n");
        } else {
            presentation.append("Точное местоположение недоступно, поэтому стартовый город указан ориентировочно.\n\n");
        }

        presentation.append("Варианты билетов:\n");
        appendPrimaryRoute(presentation, origin, destination, originHub, destinationHub, originHasAirport, destinationHasAirport);
        presentation.append('\n');
        presentation.append("2. Поезд: проверьте прямой или пересадочный маршрут ").append(origin).append(" -> ").append(destination).append(".\n");
        presentation.append("3. Автобус: используйте как резервный вариант на коротком участке или если поездов мало.\n");
        if (!originHasAirport || !destinationHasAirport) {
            presentation.append("4. Комбинированный маршрут: ");
            appendCombinedRoute(presentation, origin, destination, originHub, destinationHub, originHasAirport, destinationHasAirport);
            presentation.append('\n');
        }

        presentation.append("\nПоиск стоит начать с общего запроса по всем видам транспорта, затем уточнить лучший вариант по цене и времени.");

        String query = buildSearchQuery(origin, destination, formattedDate, originHasAirport, destinationHasAirport, originHub, destinationHub);
        return new TravelPlanResult(presentation.toString(), query);
    }

    private void appendPrimaryRoute(
            StringBuilder builder,
            String origin,
            String destination,
            String originHub,
            String destinationHub,
            boolean originHasAirport,
            boolean destinationHasAirport
    ) {
        if (originHasAirport && destinationHasAirport) {
            builder.append("1. Самолет: сначала проверьте авиабилеты ").append(origin).append(" -> ").append(destination).append('.');
            return;
        }
        if (!originHasAirport && destinationHasAirport) {
            builder.append("1. Самолет + наземный участок: сначала доберитесь автобусом или поездом до ").append(originHub)
                    .append(", затем ищите авиабилеты ").append(originHub).append(" -> ").append(destination).append('.');
            return;
        }
        if (originHasAirport) {
            builder.append("1. Самолет + наземный участок: сначала ищите авиабилеты ").append(origin).append(" -> ").append(destinationHub)
                    .append(", затем добирайтесь поездом или автобусом до ").append(destination).append('.');
            return;
        }
        builder.append("1. Комбинированный авиамаршрут: доезжайте до ").append(originHub)
                .append(", затем летите в ").append(destinationHub)
                .append(" и завершайте поездом или автобусом до ").append(destination).append('.');
    }

    private void appendCombinedRoute(
            StringBuilder builder,
            String origin,
            String destination,
            String originHub,
            String destinationHub,
            boolean originHasAirport,
            boolean destinationHasAirport
    ) {
        if (!originHasAirport && !destinationHasAirport) {
            builder.append(origin).append(" -> ").append(originHub).append(" (автобус/поезд), ")
                    .append(originHub).append(" -> ").append(destinationHub).append(" (самолет), ")
                    .append(destinationHub).append(" -> ").append(destination).append(" (автобус/поезд).");
            return;
        }
        if (!originHasAirport) {
            builder.append(origin).append(" -> ").append(originHub).append(" (автобус/поезд), ")
                    .append(originHub).append(" -> ").append(destination).append(" (самолет или поезд).");
            return;
        }
        builder.append(origin).append(" -> ").append(destinationHub).append(" (самолет или поезд), ")
                .append(destinationHub).append(" -> ").append(destination).append(" (автобус/поезд).");
    }

    private String buildSearchQuery(
            String origin,
            String destination,
            String formattedDate,
            boolean originHasAirport,
            boolean destinationHasAirport,
            String originHub,
            String destinationHub
    ) {
        LinkedHashSet<String> parts = new LinkedHashSet<>();
        parts.add("билеты");
        parts.add(origin);
        parts.add(destination);
        parts.add(formattedDate);
        parts.add("самолет");
        parts.add("поезд");
        parts.add("автобус");
        if (!originHasAirport) {
            parts.add(originHub);
        }
        if (!destinationHasAirport) {
            parts.add(destinationHub);
        }
        return String.join(" ", parts);
    }

    private String resolveHub(String city) {
        String normalized = normalize(city);
        if (AIRPORT_HUBS.containsKey(normalized)) {
            return AIRPORT_HUBS.get(normalized);
        }
        if (AIRPORT_CITIES.contains(normalized)) {
            return capitalizeCity(normalized);
        }
        return "Екатеринбург";
    }

    private boolean hasAirport(String city) {
        return AIRPORT_CITIES.contains(normalize(city));
    }

    private String sanitizeCity(String city) {
        if (city == null || city.trim().isEmpty()) {
            return "Екатеринбург";
        }
        return capitalizeCity(normalize(city));
    }

    private String normalize(String city) {
        return city == null ? "" : city.trim().toLowerCase(Locale.getDefault());
    }

    private String capitalizeCity(String city) {
        String[] parts = city.split("[\\s-]+");
        StringBuilder builder = new StringBuilder();
        int index = 0;
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(index == parts.length - 1 && city.contains("-") ? "-" : " ");
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            index++;
        }
        if ("Ростов на дону".equals(builder.toString())) {
            return "Ростов-на-Дону";
        }
        if ("Санкт петербург".equals(builder.toString())) {
            return "Санкт-Петербург";
        }
        if ("Нижний новгород".equals(builder.toString())) {
            return "Нижний Новгород";
        }
        return builder.toString();
    }

    private static Map<String, String> createAirportHubs() {
        Map<String, String> map = new HashMap<>();
        map.put("нижний тагил", "Екатеринбург");
        map.put("каменск-уральский", "Екатеринбург");
        map.put("серов", "Екатеринбург");
        map.put("курган", "Тюмень");
        map.put("магнитогорск", "Челябинск");
        map.put("златоуст", "Челябинск");
        map.put("тобольск", "Тюмень");
        map.put("нефтекамск", "Уфа");
        map.put("альметьевск", "Казань");
        map.put("набережные челны", "Казань");
        map.put("зеленодольск", "Казань");
        map.put("псков", "Санкт-Петербург");
        map.put("великий новгород", "Санкт-Петербург");
        map.put("сызрань", "Самара");
        map.put("березники", "Пермь");
        map.put("миасс", "Челябинск");
        return map;
    }
}
