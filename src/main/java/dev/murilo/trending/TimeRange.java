package dev.murilo.trending;

import java.time.LocalDate;

public enum TimeRange {
    DAY,
    WEEK,
    MONTH,
    YEAR;

    public LocalDate cutoffDate(LocalDate today){
        return switch (this) {
            case DAY -> today.minusDays(1);
            case WEEK -> today.minusWeeks(1);
            case MONTH -> today.minusMonths(1);
            case YEAR -> today.minusYears(1);
        };
    }
}
