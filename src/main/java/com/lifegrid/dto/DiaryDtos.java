package com.lifegrid.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DiaryDtos {
    private DiaryDtos() {}

    public record TaskSection(List<TaskDtos.Response> items, int total, int completed, int pending, int percent) {}

    public record HabitSection(List<HabitDtos.DailyItem> items, int total, int completed, int percent) {}

    public record FinanceSection(List<FinanceDtos.ExpenseResponse> expenses, List<FinanceDtos.IncomeResponse> incomes,
                                 BigDecimal totalExpenses, BigDecimal totalIncome, BigDecimal net) {}

    public record Response(LocalDate date, String dayName, TaskSection tasks, HabitSection habits,
                           FinanceSection finance, List<EventDtos.Response> events,
                           List<EventDtos.Response> upcomingEvents, List<EventDtos.CalendarItem> goalDeadlines,
                           List<TaskDtos.Response> carriedOver, long tomorrowTaskCount,
                           JournalDtos.Response journal, int overallProgress) {}
}
