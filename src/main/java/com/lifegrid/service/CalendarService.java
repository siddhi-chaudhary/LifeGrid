package com.lifegrid.service;

import com.lifegrid.dto.EventDtos;
import com.lifegrid.entity.CalendarEvent;
import com.lifegrid.entity.Goal;
import com.lifegrid.entity.Task;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.CalendarEventRepository;
import com.lifegrid.repository.GoalRepository;
import com.lifegrid.repository.TaskRepository;
import com.lifegrid.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class CalendarService {

    private static final int MAX_RANGE_DAYS = 62;

    private final CalendarEventRepository events;
    private final TaskRepository tasks;
    private final GoalRepository goals;
    private final UserRepository users;

    public CalendarService(CalendarEventRepository events, TaskRepository tasks, GoalRepository goals, UserRepository users) {
        this.events = events;
        this.tasks = tasks;
        this.goals = goals;
        this.users = users;
    }

    @Transactional
    public EventDtos.Response create(Long userId, EventDtos.Request request) {
        CalendarEvent event = new CalendarEvent();
        event.setUser(users.getReferenceById(userId));
        apply(event, request);
        return toResponse(events.save(event));
    }

    @Transactional
    public EventDtos.Response update(Long userId, Long id, EventDtos.Request request) {
        CalendarEvent event = find(userId, id);
        apply(event, request);
        return toResponse(event);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        events.delete(find(userId, id));
    }

    @Transactional(readOnly = true)
    public EventDtos.Response get(Long userId, Long id) {
        return toResponse(find(userId, id));
    }

    @Transactional(readOnly = true)
    public List<EventDtos.Response> eventsBetween(Long userId, LocalDate from, LocalDate to) {
        return events.findByUserIdAndEventDateBetweenOrderByEventDateAscStartTimeAsc(userId, from, to)
                .stream().map(this::toResponse).toList();
    }

    /** Events, planned tasks and goal deadlines in one list for the calendar views. */
    @Transactional(readOnly = true)
    public List<EventDtos.CalendarItem> items(Long userId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= MAX_RANGE_DAYS) {
            throw new BadRequestException("Choose a date range of up to " + MAX_RANGE_DAYS + " days");
        }
        List<EventDtos.CalendarItem> items = new ArrayList<>();
        for (CalendarEvent e : events.findByUserIdAndEventDateBetweenOrderByEventDateAscStartTimeAsc(userId, from, to)) {
            items.add(new EventDtos.CalendarItem("EVENT", e.getId(), e.getTitle(), e.getEventDate(), e.getStartTime(),
                    e.getCategory().name(), null));
        }
        for (Task t : tasks.findByUserIdAndPlannedDateBetween(userId, from, to)) {
            items.add(new EventDtos.CalendarItem("TASK", t.getId(), t.getTitle(), t.getPlannedDate(), t.getStartTime(),
                    t.getCategory(), t.getStatus().name()));
        }
        items.addAll(goalDeadlines(userId, from, to));
        items.sort(Comparator.comparing(EventDtos.CalendarItem::date)
                .thenComparing(EventDtos.CalendarItem::time, Comparator.nullsFirst(Comparator.<LocalTime>naturalOrder())));
        return items;
    }

    @Transactional(readOnly = true)
    public List<EventDtos.CalendarItem> goalDeadlines(Long userId, LocalDate from, LocalDate to) {
        List<EventDtos.CalendarItem> result = new ArrayList<>();
        for (Goal g : goals.findByUserIdAndTargetDateBetween(userId, from, to)) {
            result.add(new EventDtos.CalendarItem("GOAL_DEADLINE", g.getId(), g.getTitle(), g.getTargetDate(), null,
                    g.getCategory(), g.getStatus().name()));
        }
        return result;
    }

    private CalendarEvent find(Long userId, Long id) {
        return events.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Event"));
    }

    private void apply(CalendarEvent event, EventDtos.Request request) {
        if (request.startTime() != null && request.endTime() != null && !request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("The end time must be after the start time");
        }
        event.setTitle(request.title().trim());
        event.setDescription(Text.clean(request.description()));
        event.setEventDate(request.date());
        event.setStartTime(request.startTime());
        event.setEndTime(request.endTime());
        event.setCategory(request.category());
    }

    private EventDtos.Response toResponse(CalendarEvent e) {
        return new EventDtos.Response(e.getId(), e.getTitle(), e.getDescription(), e.getEventDate(),
                e.getStartTime(), e.getEndTime(), e.getCategory());
    }
}
