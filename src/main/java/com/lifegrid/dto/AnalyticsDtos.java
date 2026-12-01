package com.lifegrid.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record DayPoint(LocalDate date, int total, int completed) {}

    public record WeekPoint(String label, int total, int completed, int percent) {}

    public record Productivity(int totalTasks, int completedTasks, int pendingTasks, int completionPercent,
                               List<DayPoint> daily, List<WeekPoint> weekly) {}

    public record HabitSummary(Long id, String name, int currentStreak, int longestStreak,
                               int monthlyPercent, int scheduled, int completed) {}

    public record Habits(int completionPercent, List<HabitSummary> habits, List<WeekPoint> weeklyConsistency) {}

    public record TrendPoint(String month, BigDecimal expenses, BigDecimal income) {}

    public record Finance(BigDecimal expenses, BigDecimal income, BigDecimal balance, BigDecimal budget,
                          BigDecimal remainingBudget, List<FinanceDtos.CategoryAmount> categories,
                          List<TrendPoint> trend) {}

    public record Response(String month, Productivity productivity, Habits habits, Finance finance) {}
}
