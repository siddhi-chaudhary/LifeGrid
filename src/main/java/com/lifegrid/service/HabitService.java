package com.lifegrid.service;

import com.lifegrid.dto.HabitDtos;
import com.lifegrid.entity.Habit;
import com.lifegrid.entity.HabitLog;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.HabitLogRepository;
import com.lifegrid.repository.HabitLogRow;
import com.lifegrid.repository.HabitRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.HabitStatsCalculator;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HabitService {

    private static final int MAX_GRID_DAYS = 62;

    private final HabitRepository habits;
    private final HabitLogRepository logs;
    private final UserRepository users;

    public HabitService(HabitRepository habits, HabitLogRepository logs, UserRepository users) {
        this.habits = habits;
        this.logs = logs;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<HabitDtos.Response> list(Long userId, LocalDate today) {
        Map<Long, Set<LocalDate>> done = completedDates(logs.findAllRows(userId));
        return habits.findByUserIdOrderByNameAsc(userId).stream()
                .map(h -> toResponse(h, done.getOrDefault(h.getId(), Set.of()), today))
                .toList();
    }

    @Transactional
    public HabitDtos.Response create(Long userId, HabitDtos.Request request, LocalDate today) {
        Habit habit = new Habit();
        habit.setUser(users.getReferenceById(userId));
        apply(habit, request);
        habit.setStartDate(request.startDate() == null ? today : request.startDate());
        return toResponse(habits.save(habit), Set.of(), today);
    }

    @Transactional
    public HabitDtos.Response update(Long userId, Long id, HabitDtos.Request request, LocalDate today) {
        Habit habit = find(userId, id);
        apply(habit, request);
        if (request.startDate() != null) habit.setStartDate(request.startDate());
        Set<LocalDate> done = completedDates(logs.findAllRows(userId)).getOrDefault(id, Set.of());
        return toResponse(habit, done, today);
    }

    /** Completion records are removed by the database (ON DELETE CASCADE). */
    @Transactional
    public void delete(Long userId, Long id) {
        habits.delete(find(userId, id));
    }

    /** Habits scheduled for {@code date} with their completion state on that date. */
    @Transactional(readOnly = true)
    public List<HabitDtos.DailyItem> daily(Long userId, LocalDate date) {
        Map<Long, HabitLogRow> rows = logs.findRowsBetween(userId, date, date).stream()
                .collect(Collectors.toMap(HabitLogRow::habitId, r -> r, (a, b) -> a));
        return habits.findByUserIdOrderByNameAsc(userId).stream()
                .filter(h -> isScheduled(h, date))
                .map(h -> toDailyItem(h, rows.get(h.getId())))
                .toList();
    }

    @Transactional
    public HabitDtos.DailyItem setCompletion(Long userId, Long habitId, LocalDate date, HabitDtos.LogRequest request) {
        Habit habit = find(userId, habitId);
        if (!isScheduled(habit, date)) {
            throw new BadRequestException("This habit is not scheduled on that day");
        }
        Optional<HabitLog> existing = logs.findByHabitIdAndLogDate(habitId, date);
        if (Boolean.TRUE.equals(request.completed())) {
            HabitLog log = existing.orElseGet(() -> {
                HabitLog created = new HabitLog();
                created.setHabit(habit);
                created.setLogDate(date);
                return created;
            });
            log.setLoggedValue(request.value());
            logs.save(log);
            return toDailyItem(habit, new HabitLogRow(habitId, date, request.value()));
        }
        existing.ifPresent(logs::delete);
        return toDailyItem(habit, null);
    }

    /** Day-by-day schedule and completion for every habit between {@code from} and {@code to}. */
    @Transactional(readOnly = true)
    public HabitDtos.Grid grid(Long userId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_GRID_DAYS) {
            throw new BadRequestException("Choose a date range of up to " + MAX_GRID_DAYS + " days");
        }
        Map<Long, Set<LocalDate>> done = completedDates(logs.findRowsBetween(userId, from, to));
        List<HabitDtos.GridHabit> result = new ArrayList<>();
        for (Habit h : habits.findByUserIdOrderByNameAsc(userId)) {
            Set<LocalDate> doneDays = done.getOrDefault(h.getId(), Set.of());
            List<HabitDtos.GridDay> days = new ArrayList<>();
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                boolean scheduled = isScheduled(h, d);
                days.add(new HabitDtos.GridDay(d, scheduled, scheduled && doneDays.contains(d)));
            }
            result.add(new HabitDtos.GridHabit(h.getId(), h.getName(), h.getCategory(), days));
        }
        return new HabitDtos.Grid(from, to, result);
    }

    @Transactional(readOnly = true)
    public List<HabitDtos.HistoryEntry> history(Long userId, Long habitId, int limit) {
        find(userId, habitId);
        int size = Math.max(1, Math.min(limit, 366));
        return logs.findByHabitIdOrderByLogDateDesc(habitId, PageRequest.of(0, size)).stream()
                .map(l -> new HabitDtos.HistoryEntry(l.getLogDate(), l.getLoggedValue()))
                .toList();
    }

    // ---- helpers shared with the analytics service

    /** Completed dates per habit id for all habits of the user. */
    @Transactional(readOnly = true)
    public Map<Long, Set<LocalDate>> allCompletedDates(Long userId) {
        return completedDates(logs.findAllRows(userId));
    }

    @Transactional(readOnly = true)
    public List<Habit> allHabits(Long userId) {
        return habits.findByUserIdOrderByNameAsc(userId);
    }

    private Habit find(Long userId, Long id) {
        return habits.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Habit"));
    }

    private void apply(Habit habit, HabitDtos.Request request) {
        habit.setName(request.name().trim());
        habit.setDescription(Text.clean(request.description()));
        habit.setCategory(Text.cleanOr(request.category(), "General"));
        habit.setWeekdays(HabitStatsCalculator.normaliseWeekdays(request.weekdays()));
        habit.setTargetValue(request.targetValue());
        habit.setTargetUnit(request.targetValue() == null ? null : Text.clean(request.targetUnit()));
    }

    private boolean isScheduled(Habit habit, LocalDate date) {
        return HabitStatsCalculator.isScheduled(habit.getStartDate(), HabitStatsCalculator.parseWeekdays(habit.getWeekdays()), date);
    }

    private static Map<Long, Set<LocalDate>> completedDates(List<HabitLogRow> rows) {
        Map<Long, Set<LocalDate>> map = new HashMap<>();
        for (HabitLogRow row : rows) {
            map.computeIfAbsent(row.habitId(), k -> new HashSet<>()).add(row.logDate());
        }
        return map;
    }

    private HabitDtos.DailyItem toDailyItem(Habit h, HabitLogRow row) {
        return new HabitDtos.DailyItem(h.getId(), h.getName(), h.getDescription(), h.getCategory(),
                h.getTargetValue(), h.getTargetUnit(), row != null, row == null ? null : row.value());
    }

    private HabitDtos.Response toResponse(Habit h, Set<LocalDate> done, LocalDate today) {
        Set<DayOfWeek> days = HabitStatsCalculator.parseWeekdays(h.getWeekdays());
        HabitStatsCalculator.Stats stats = HabitStatsCalculator.compute(h.getStartDate(), days, done, today);
        List<String> weekdayNames = Arrays.stream(DayOfWeek.values()).filter(days::contains)
                .map(d -> d.name().substring(0, 3)).toList();
        return new HabitDtos.Response(h.getId(), h.getName(), h.getDescription(), h.getCategory(), weekdayNames,
                h.getTargetValue(), h.getTargetUnit(), h.getStartDate(), stats.scheduledDays(), stats.completedDays(),
                stats.completionPercent(), stats.currentStreak(), stats.longestStreak());
    }
}
