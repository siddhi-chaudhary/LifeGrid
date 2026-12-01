package com.lifegrid.dto;

import com.lifegrid.validation.ValidWeekdays;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class HabitDtos {
    private HabitDtos() {}

    public record Request(
            @NotBlank(message = "Give the habit a name") @Size(max = 100) String name,
            @Size(max = 500) String description,
            @Size(max = 50) String category,
            @NotBlank(message = "Choose how often") @ValidWeekdays String weekdays,
            @DecimalMin(value = "0.01", message = "Target must be greater than zero") BigDecimal targetValue,
            @Size(max = 30) String targetUnit,
            LocalDate startDate) {}

    public record Response(Long id, String name, String description, String category, List<String> weekdays,
                           BigDecimal targetValue, String targetUnit, LocalDate startDate,
                           int scheduledDays, int completedDays, int completionPercent,
                           int currentStreak, int longestStreak) {}

    /** A habit as it appears on one particular date. */
    public record DailyItem(Long id, String name, String description, String category,
                            BigDecimal targetValue, String targetUnit, boolean completed, BigDecimal value) {}

    public record LogRequest(@NotNull(message = "completed is required") Boolean completed, @DecimalMin("0") BigDecimal value) {}

    public record GridDay(LocalDate date, boolean scheduled, boolean completed) {}

    public record GridHabit(Long id, String name, String category, List<GridDay> days) {}

    public record Grid(LocalDate from, LocalDate to, List<GridHabit> habits) {}

    public record HistoryEntry(LocalDate date, BigDecimal value) {}
}
