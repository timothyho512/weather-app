package com.weather.backend.domain.model;

import java.time.LocalDate;

/** One alert derived from a forecast by an alert rule. */
public record Alert(
        AlertType type,
        Severity severity,
        LocalDate date,
        String message) {
}
