package com.lifegrid.service;

import com.lifegrid.dto.*;
import com.lifegrid.entity.TaskStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/**
 * Builds the "My Day" page for one date by combining the other modules. Nothing is copied per day:
 * tasks, habits, money and events are all looked up by date.
 */
@Service
public class DiaryService {

    private static final int CARRIED_OVER_LIMIT = 15;
    private static final int UPCOMING_DAYS = 7;

    private final TaskService taskService;
    private final HabitService habitService;
    private final FinanceService financeService;
    private final CalendarService calendarService;
    private final JournalService journalService;

    public DiaryService(TaskService taskService, HabitService habitService, FinanceService financeService,
                        CalendarService calendarService, JournalService journalService) {
        this.taskService = taskService;
        this.habitService = habitService;
        this.financeService = financeService;
        this.calendarService = calendarService;
        this.journalService = journalService;
    }

    @Transactional(readOnly = true)
    public DiaryDtos.Response day(Long userId, LocalDate date) {
        List<TaskDtos.Response> tasks = taskService.forDate(userId, date);
        int tasksDone = (int) tasks.stream().filter(t -> t.status() == TaskStatus.COMPLETED).count();
        DiaryDtos.TaskSection taskSection = new DiaryDtos.TaskSection(tasks, tasks.size(), tasksDone,
                tasks.size() - tasksDone, percent(tasksDone, tasks.size()));

        List<HabitDtos.DailyItem> habits = habitService.daily(userId, date);
        int habitsDone = (int) habits.stream().filter(HabitDtos.DailyItem::completed).count();
        DiaryDtos.HabitSection habitSection = new DiaryDtos.HabitSection(habits, habits.size(), habitsDone,
                percent(habitsDone, habits.size()));

        List<FinanceDtos.ExpenseResponse> expenses = financeService.expensesOn(userId, date);
        List<FinanceDtos.IncomeResponse> incomes = financeService.incomeOn(userId, date);
        BigDecimal spent = expenses.stream().map(FinanceDtos.ExpenseResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal earned = incomes.stream().map(FinanceDtos.IncomeResponse::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        DiaryDtos.FinanceSection finance = new DiaryDtos.FinanceSection(expenses, incomes, spent, earned, earned.subtract(spent));

        List<EventDtos.Response> events = calendarService.eventsBetween(userId, date, date);
        List<EventDtos.Response> upcoming = calendarService.eventsBetween(userId, date.plusDays(1), date.plusDays(UPCOMING_DAYS));
        List<EventDtos.CalendarItem> deadlines = calendarService.goalDeadlines(userId, date, date);

        int overall = percent(tasksDone + habitsDone, tasks.size() + habits.size());

        return new DiaryDtos.Response(date, date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                taskSection, habitSection, finance, events, upcoming, deadlines,
                taskService.unfinishedBefore(userId, date, CARRIED_OVER_LIMIT),
                taskService.countForDate(userId, date.plusDays(1)),
                journalService.get(userId, date), overall);
    }

    private static int percent(int part, int whole) {
        return whole == 0 ? 0 : (int) Math.round(part * 100.0 / whole);
    }
}
