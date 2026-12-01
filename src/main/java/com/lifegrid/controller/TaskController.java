package com.lifegrid.controller;

import com.lifegrid.dto.TaskDtos;
import com.lifegrid.entity.Priority;
import com.lifegrid.entity.TaskStatus;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.TaskService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService tasks;

    public TaskController(TaskService tasks) {
        this.tasks = tasks;
    }

    @GetMapping
    public List<TaskDtos.Response> list(
            @AuthenticationPrincipal LifeGridUserDetails me,
            @RequestParam(required = false) TaskService.View view,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return tasks.list(me.getId(), view, date, priority, status, category, q, ApiDates.orToday(today));
    }

    @GetMapping("/stats")
    public TaskDtos.Stats stats(@AuthenticationPrincipal LifeGridUserDetails me,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return tasks.stats(me.getId(), ApiDates.orToday(today));
    }

    @GetMapping("/{id}")
    public TaskDtos.Response get(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        return tasks.get(me.getId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                    @Valid @RequestBody TaskDtos.Request request) {
        return tasks.create(me.getId(), request);
    }

    @PutMapping("/{id}")
    public TaskDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                    @Valid @RequestBody TaskDtos.Request request) {
        return tasks.update(me.getId(), id, request);
    }

    @PatchMapping("/{id}/status")
    public TaskDtos.Response status(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                    @Valid @RequestBody TaskDtos.StatusRequest request) {
        return tasks.changeStatus(me.getId(), id, request.status());
    }

    @PatchMapping("/{id}/reschedule")
    public TaskDtos.Response reschedule(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                        @Valid @RequestBody TaskDtos.RescheduleRequest request) {
        return tasks.reschedule(me.getId(), id, request.plannedDate());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        tasks.delete(me.getId(), id);
    }
}
