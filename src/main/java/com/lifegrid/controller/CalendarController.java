package com.lifegrid.controller;

import com.lifegrid.dto.EventDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.CalendarService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
public class CalendarController {

    private final CalendarService calendar;

    public CalendarController(CalendarService calendar) {
        this.calendar = calendar;
    }

    /** Events, planned tasks and goal deadlines between two dates (max 62 days). */
    @GetMapping("/api/calendar")
    public List<EventDtos.CalendarItem> items(@AuthenticationPrincipal LifeGridUserDetails me,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return calendar.items(me.getId(), from, to);
    }

    @GetMapping("/api/events/{id}")
    public EventDtos.Response get(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        return calendar.get(me.getId(), id);
    }

    @PostMapping("/api/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                     @Valid @RequestBody EventDtos.Request request) {
        return calendar.create(me.getId(), request);
    }

    @PutMapping("/api/events/{id}")
    public EventDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                     @Valid @RequestBody EventDtos.Request request) {
        return calendar.update(me.getId(), id, request);
    }

    @DeleteMapping("/api/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        calendar.delete(me.getId(), id);
    }
}
