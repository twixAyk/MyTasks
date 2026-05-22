package com.example.sm.model;

import java.util.ArrayList;
import java.util.List;

public final class CommandAction {

    public static final String ANALYZE_NOTE = "analyze_note";
    public static final String SHOW_WEATHER = "show_weather";
    public static final String SHOW_TRAVEL = "show_travel";
    public static final String PREPARE_REMINDER = "prepare_reminder";
    public static final String OPEN_NEWS = "open_news";
    public static final String SEARCH_TRANSPORT = "search_transport";
    public static final String SEARCH_ANSWER = "search_answer";
    public static final String OPEN_CAMERA = "open_camera";
    public static final String OPEN_CALENDAR = "open_calendar";
    public static final String OPEN_MUSIC = "open_music";
    public static final String START_TIMER = "start_timer";
    public static final String OPEN_WIFI_SETTINGS = "open_wifi_settings";
    public static final String OPEN_VPN_SETTINGS = "open_vpn_settings";
    public static final String OPEN_FILES = "open_files";

    private CommandAction() {
    }

    public static List<String> defaultActions() {
        ArrayList<String> actions = new ArrayList<>();
        actions.add(ANALYZE_NOTE);
        actions.add(SHOW_WEATHER);
        actions.add(SHOW_TRAVEL);
        return actions;
    }

    public static String labelFor(String actionId) {
        switch (actionId) {
            case ANALYZE_NOTE:
                return "Разобрать";
            case SHOW_WEATHER:
                return "Погода";
            case SHOW_TRAVEL:
                return "Маршрут";
            case PREPARE_REMINDER:
                return "Напоминание";
            case OPEN_NEWS:
                return "Новости";
            case SEARCH_TRANSPORT:
                return "Транспорт";
            case SEARCH_ANSWER:
                return "Ответ";
            case OPEN_CAMERA:
                return "Камера";
            case OPEN_CALENDAR:
                return "Календарь";
            case OPEN_MUSIC:
                return "Музыка";
            case START_TIMER:
                return "Таймер";
            case OPEN_WIFI_SETTINGS:
                return "Wi-Fi";
            case OPEN_VPN_SETTINGS:
                return "VPN";
            case OPEN_FILES:
                return "Файлы";
            default:
                return actionId;
        }
    }

    public static String descriptionFor(String actionId) {
        switch (actionId) {
            case ANALYZE_NOTE:
                return "Разбирает текст и извлекает дату, город и смысл заметки.";
            case SHOW_WEATHER:
                return "Запрашивает погоду по найденному направлению.";
            case SHOW_TRAVEL:
                return "Подбирает варианты поездки и комбинированные маршруты.";
            case PREPARE_REMINDER:
                return "Подставляет текст в планировщик, чтобы быстро создать уведомление.";
            case OPEN_NEWS:
                return "Открывает веб-поиск новостей по текущему контексту.";
            case SEARCH_TRANSPORT:
                return "Ищет маршруты и билеты по транспорту.";
            case SEARCH_ANSWER:
                return "Открывает быстрый поиск ответа по тексту команды.";
            case OPEN_CAMERA:
                return "Открывает камеру для быстрого снимка.";
            case OPEN_CALENDAR:
                return "Открывает календарь или создание события.";
            case OPEN_MUSIC:
                return "Запускает музыкальное приложение.";
            case START_TIMER:
                return "Открывает таймер на 5 минут.";
            case OPEN_WIFI_SETTINGS:
                return "Открывает настройки Wi-Fi.";
            case OPEN_VPN_SETTINGS:
                return "Открывает настройки VPN.";
            case OPEN_FILES:
                return "Открывает системный выбор файлов.";
            default:
                return "";
        }
    }
}
