package com.lifegrid.service.calc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Pure habit maths. A habit is "scheduled" on a day when the day is on/after its start date and its
 * weekday is selected. Unscheduled days are ignored completely: they never break a streak and never
 * count as missed. Today only counts once it is completed (a pending today does not hurt anything).
 */
public final class HabitStatsCalculator {

    private HabitStatsCalculator() {}

    public record RangeCount(int scheduled, int completed) {
        public int percent() { return scheduled == 0 ? 0 : (int) Math.round(completed * 100.0 / scheduled); }
    }

    public record Stats(int scheduledDays, int completedDays, int completionPercent, int currentStreak, int longestStreak) {}

    public static Set<DayOfWeek> parseWeekdays(String csv) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        if (csv == null) return days;
        for (String token : csv.split(",")) {
            String t = token.trim().toUpperCase(Locale.ROOT);
            if (t.equals("DAILY")) return EnumSet.allOf(DayOfWeek.class);
            if (t.length() >= 3) {
                for (DayOfWeek d : DayOfWeek.values()) {
                    if (d.name().startsWith(t.substring(0, 3))) days.add(d);
                }
            }
        }
        return days;
    }

    /** Normalises input such as "daily" or "mon, wed" to "MON,WED" (Monday-first order). */
    public static String normaliseWeekdays(String csv) {
        Set<DayOfWeek> days = parseWeekdays(csv);
        StringBuilder sb = new StringBuilder();
        for (DayOfWeek d : DayOfWeek.values()) {
            if (days.contains(d)) {
                if (sb.length() > 0) sb.append(',');
                sb.append(d.name(), 0, 3);
            }
        }
        return sb.toString();
    }

    public static boolean isScheduled(LocalDate startDate, Set<DayOfWeek> days, LocalDate date) {
        return !date.isBefore(startDate) && days.contains(date.getDayOfWeek());
    }

    /** Scheduled / completed counts between {@code from} and {@code to} (inclusive), never beyond today. */
    public static RangeCount count(LocalDate startDate, Set<DayOfWeek> days, Set<LocalDate> completed,
                                   LocalDate from, LocalDate to, LocalDate today) {
        LocalDate begin = from.isBefore(startDate) ? startDate : from;
        LocalDate end = to.isAfter(today) ? today : to;
        int scheduled = 0;
        int done = 0;
        for (LocalDate d = begin; !d.isAfter(end); d = d.plusDays(1)) {
            if (!days.contains(d.getDayOfWeek())) continue;
            boolean isDone = completed.contains(d);
            if (isDone) { scheduled++; done++; }
            else if (d.isBefore(today)) scheduled++;
        }
        return new RangeCount(scheduled, done);
    }

    public static Stats compute(LocalDate startDate, Set<DayOfWeek> days, Set<LocalDate> completed, LocalDate today) {
        RangeCount total = count(startDate, days, completed, startDate, today, today);
        int run = 0;
        int longest = 0;
        for (LocalDate d = startDate; !d.isAfter(today); d = d.plusDays(1)) {
            if (!days.contains(d.getDayOfWeek())) continue;
            if (completed.contains(d)) {
                run++;
                longest = Math.max(longest, run);
            } else if (d.isBefore(today)) {
                run = 0;
            }
            // today still pending: neither extends nor breaks the streak
        }
        return new Stats(total.scheduled(), total.completed(), total.percent(), run, longest);
    }
}
