package com.lifegrid.service;

import com.lifegrid.dto.AnalyticsDtos;
import com.lifegrid.dto.FinanceDtos;
import com.lifegrid.entity.Habit;
import com.lifegrid.entity.Task;
import com.lifegrid.entity.TaskStatus;
import com.lifegrid.repository.TaskRepository;
import com.lifegrid.service.calc.HabitStatsCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

/** Every figure is computed from stored records for the selected month. */
@Service
public class AnalyticsService {

    private static final int TREND_MONTHS = 6;

    private final TaskRepository tasks;
    private final HabitService habitService;
    private final FinanceService financeService;
    private final BudgetService budgetService;

    public AnalyticsService(TaskRepository tasks, HabitService habitService, FinanceService financeService,
                            BudgetService budgetService) {
        this.tasks = tasks;
        this.habitService = habitService;
        this.financeService = financeService;
        this.budgetService = budgetService;
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.Response analytics(Long userId, YearMonth month, LocalDate today) {
        return new AnalyticsDtos.Response(month.toString(),
                productivity(userId, month),
                habits(userId, month, today),
                finance(userId, month));
    }

    private AnalyticsDtos.Productivity productivity(Long userId, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        List<Task> monthTasks = tasks.findByUserIdAndPlannedDateBetween(userId, from, to);
        int[] total = new int[month.lengthOfMonth() + 1];
        int[] done = new int[month.lengthOfMonth() + 1];
        int completed = 0;
        for (Task t : monthTasks) {
            int day = t.getPlannedDate().getDayOfMonth();
            total[day]++;
            if (t.getStatus() == TaskStatus.COMPLETED) {
                done[day]++;
                completed++;
            }
        }
        List<AnalyticsDtos.DayPoint> daily = new ArrayList<>();
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            daily.add(new AnalyticsDtos.DayPoint(month.atDay(d), total[d], done[d]));
        }
        List<AnalyticsDtos.WeekPoint> weekly = new ArrayList<>();
        for (int start = 1; start <= month.lengthOfMonth(); start += 7) {
            int end = Math.min(start + 6, month.lengthOfMonth());
            int t = 0;
            int c = 0;
            for (int d = start; d <= end; d++) {
                t += total[d];
                c += done[d];
            }
            weekly.add(new AnalyticsDtos.WeekPoint(start + "-" + end, t, c, percent(c, t)));
        }
        return new AnalyticsDtos.Productivity(monthTasks.size(), completed, monthTasks.size() - completed,
                percent(completed, monthTasks.size()), daily, weekly);
    }

    private AnalyticsDtos.Habits habits(Long userId, YearMonth month, LocalDate today) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        List<Habit> habits = habitService.allHabits(userId);
        Map<Long, Set<LocalDate>> done = habitService.allCompletedDates(userId);

        List<AnalyticsDtos.HabitSummary> summaries = new ArrayList<>();
        int scheduledTotal = 0;
        int completedTotal = 0;
        List<int[]> weekTotals = new ArrayList<>();
        List<String> weekLabels = new ArrayList<>();
        for (int start = 1; start <= month.lengthOfMonth(); start += 7) {
            weekLabels.add(start + "-" + Math.min(start + 6, month.lengthOfMonth()));
            weekTotals.add(new int[2]);
        }

        for (Habit h : habits) {
            Set<DayOfWeek> days = HabitStatsCalculator.parseWeekdays(h.getWeekdays());
            Set<LocalDate> completed = done.getOrDefault(h.getId(), Set.of());
            HabitStatsCalculator.Stats allTime = HabitStatsCalculator.compute(h.getStartDate(), days, completed, today);
            HabitStatsCalculator.RangeCount inMonth = HabitStatsCalculator.count(h.getStartDate(), days, completed, from, to, today);
            summaries.add(new AnalyticsDtos.HabitSummary(h.getId(), h.getName(), allTime.currentStreak(),
                    allTime.longestStreak(), inMonth.percent(), inMonth.scheduled(), inMonth.completed()));
            scheduledTotal += inMonth.scheduled();
            completedTotal += inMonth.completed();
            for (int w = 0; w < weekTotals.size(); w++) {
                LocalDate weekStart = from.plusDays(7L * w);
                LocalDate weekEnd = weekStart.plusDays(6).isAfter(to) ? to : weekStart.plusDays(6);
                HabitStatsCalculator.RangeCount rc = HabitStatsCalculator.count(h.getStartDate(), days, completed, weekStart, weekEnd, today);
                weekTotals.get(w)[0] += rc.scheduled();
                weekTotals.get(w)[1] += rc.completed();
            }
        }
        List<AnalyticsDtos.WeekPoint> weekly = new ArrayList<>();
        for (int w = 0; w < weekTotals.size(); w++) {
            int s = weekTotals.get(w)[0];
            int c = weekTotals.get(w)[1];
            weekly.add(new AnalyticsDtos.WeekPoint(weekLabels.get(w), s, c, percent(c, s)));
        }
        return new AnalyticsDtos.Habits(percent(completedTotal, scheduledTotal), summaries, weekly);
    }

    private AnalyticsDtos.Finance finance(Long userId, YearMonth month) {
        BigDecimal expenses = financeService.totalExpenses(userId, month);
        BigDecimal income = financeService.totalIncome(userId, month);
        BigDecimal budget = budgetService.overallLimit(userId, month).orElse(null);
        BigDecimal remaining = budget == null ? null : budget.subtract(expenses);
        List<FinanceDtos.CategoryAmount> categories = financeService.categoryBreakdown(userId, month, expenses);
        List<AnalyticsDtos.TrendPoint> trend = new ArrayList<>();
        for (int i = TREND_MONTHS - 1; i >= 0; i--) {
            YearMonth m = month.minusMonths(i);
            trend.add(new AnalyticsDtos.TrendPoint(m.toString(), financeService.totalExpenses(userId, m),
                    financeService.totalIncome(userId, m)));
        }
        return new AnalyticsDtos.Finance(expenses, income, income.subtract(expenses), budget, remaining, categories, trend);
    }

    private static int percent(int part, int whole) {
        return whole == 0 ? 0 : (int) Math.round(part * 100.0 / whole);
    }
}
