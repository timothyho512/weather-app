package com.weather.backend.service.alert;

import com.weather.backend.domain.model.DailyForecast;

import java.time.format.TextStyle;
import java.util.Locale;

/** Shared message formatting so every rule names the day identically (e.g. {@code "Thu"}). */
final class AlertMessages {

    private AlertMessages() {
    }

    static String dayName(DailyForecast day) {
        return day.date().getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }
}
