package com.lifegrid.controller;

import java.time.LocalDate;
import java.time.YearMonth;

/** Defaults for optional date parameters. */
final class ApiDates {
    private ApiDates() {}

    static LocalDate orToday(LocalDate value) {
        return value == null ? LocalDate.now() : value;
    }

    static YearMonth orCurrent(YearMonth value) {
        return value == null ? YearMonth.now() : value;
    }
}
