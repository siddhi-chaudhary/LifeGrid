package com.lifegrid.controller;

import com.lifegrid.dto.HabitDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.HabitService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/habits")
public class HabitController {

    private final HabitService habits;

    public HabitController(HabitService habits) {
        this.habits = habits;
    }

    @GetMapping
    public List<HabitDtos.Response> list(@AuthenticationPrincipal LifeGridUserDetails me,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.list(me.getId(), ApiDates.orToday(today));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                     @Valid @RequestBody HabitDtos.Request request,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.create(me.getId(), request, ApiDates.orToday(today));
    }

    @PutMapping("/{id}")
    public HabitDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                     @Valid @RequestBody HabitDtos.Request request,
                                     @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return habits.update(me.getId(), id, request, ApiDates.orToday(today));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        habits.delete(me.getId(), id);
    }

    @GetMapping("/daily")
    public List<HabitDtos.DailyItem> daily(@AuthenticationPrincipal LifeGridUserDetails me,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return habits.daily(me.getId(), date);
    }

    @GetMapping("/grid")
    public HabitDtos.Grid grid(@AuthenticationPrincipal LifeGridUserDetails me,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return habits.grid(me.getId(), from, to);
    }

    @PutMapping("/{id}/logs/{date}")
    public HabitDtos.DailyItem setCompletion(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                             @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                             @Valid @RequestBody HabitDtos.LogRequest request) {
        return habits.setCompletion(me.getId(), id, date, request);
    }

    @GetMapping("/{id}/history")
    public List<HabitDtos.HistoryEntry> history(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                                @RequestParam(defaultValue = "60") int limit) {
        return habits.history(me.getId(), id, limit);
    }
}
