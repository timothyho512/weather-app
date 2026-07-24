package com.weather.backend.service.alert;

import com.weather.backend.domain.model.AlertType;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Severity;

import java.util.Optional;

/**
 * One weather-hazard check — the Strategy behind the alerts engine. Each implementation inspects a
 * single day and decides whether its hazard fires and how severely, and owns the wording of its own
 * message. Windowing, cross-day aggregation and sorting live in {@code AlertService}, so a rule
 * stays a pure per-day classifier. Adding a hazard is a new implementation with no edits to existing
 * code (Open/Closed).
 */
public interface AlertRule {

    /** The hazard this rule detects — the {@code type} of any alert it produces. */
    AlertType type();

    /** The severity this hazard reaches on a single day, or empty if it does not fire that day. */
    Optional<Severity> severityFor(DailyForecast day);

    /** The alert message for this hazard, given the earliest day it fired within the window. */
    String message(DailyForecast earliestMatch);
}
