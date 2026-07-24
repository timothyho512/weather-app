package com.weather.backend.service;

import com.weather.backend.domain.model.Alert;
import com.weather.backend.domain.model.DailyForecast;
import com.weather.backend.domain.model.Forecast;
import com.weather.backend.domain.model.Severity;
import com.weather.backend.service.alert.AlertRule;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Derives weather alerts for a favourite from its forecast — the app's rules engine. It owns the
 * type-agnostic aggregation (scan the near-term window, collapse each firing type into one alert,
 * sort WARNING-first) and delegates every hazard decision to the injected {@link AlertRule}
 * strategies. A pure function of the forecast: no I/O, deterministic, trivially unit-testable.
 */
@Service
public class AlertService {

    // Alerts must be actionable; a warning six days out is noise.
    private static final int ALERT_WINDOW_DAYS = 3;

    // WARNING sorts before WATCH.
    private static final Comparator<Alert> BY_SEVERITY_DESC =
            Comparator.comparing(Alert::severity, Comparator.reverseOrder());

    private final List<AlertRule> rules;

    public AlertService(List<AlertRule> rules) {
        this.rules = rules;
    }

    public List<Alert> evaluate(Forecast forecast) {
        List<DailyForecast> window = forecast.daily().stream().limit(ALERT_WINDOW_DAYS).toList();
        return rules.stream()
                .flatMap(rule -> aggregate(rule, window).stream())
                .sorted(BY_SEVERITY_DESC)
                .toList();
    }

    /**
     * Collapses one rule's hits across the window into a single alert: the max severity it reached,
     * anchored to the earliest day that reaches that severity so the badge, date and message all
     * speak from one day. Empty when the rule never fires.
     */
    private static Optional<Alert> aggregate(AlertRule rule, List<DailyForecast> window) {
        List<Match> matches = window.stream()
                .flatMap(day -> rule.severityFor(day).stream().map(severity -> new Match(day, severity)))
                .toList();
        if (matches.isEmpty()) {
            return Optional.empty();
        }
        Severity maxSeverity = matches.stream()
                .map(Match::severity)
                .max(Comparator.naturalOrder())
                .orElseThrow();
        DailyForecast anchor = matches.stream()
                .filter(match -> match.severity() == maxSeverity)
                .findFirst()          // matches stay date-ascending → the earliest day at that severity
                .orElseThrow()
                .day();
        return Optional.of(new Alert(rule.type(), maxSeverity, anchor.date(), rule.message(anchor)));
    }

    private record Match(DailyForecast day, Severity severity) {
    }
}
