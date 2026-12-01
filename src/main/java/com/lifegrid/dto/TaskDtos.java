package com.lifegrid.dto;

import com.lifegrid.entity.Priority;
import com.lifegrid.entity.Task;
import com.lifegrid.entity.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class TaskDtos {
    private TaskDtos() {}

    public record Request(
            @NotBlank(message = "Give the task a title") @Size(max = 150) String title,
            @Size(max = 2000) String description,
            @NotNull(message = "Pick the day you plan to do it") LocalDate plannedDate,
            LocalDate dueDate,
            LocalTime startTime,
            Priority priority,
            @Size(max = 50) String category,
            TaskStatus status,
            @Size(max = 5000) String notes) {}

    public record StatusRequest(@NotNull(message = "Status is required") TaskStatus status) {}

    public record RescheduleRequest(@NotNull(message = "Pick a new date") LocalDate plannedDate) {}

    public record Response(Long id, String title, String description, LocalDate plannedDate, LocalDate dueDate,
                           LocalTime startTime, Priority priority, String category, TaskStatus status,
                           String notes, LocalDateTime completedAt) {
        public static Response from(Task t) {
            return new Response(t.getId(), t.getTitle(), t.getDescription(), t.getPlannedDate(), t.getDueDate(),
                    t.getStartTime(), t.getPriority(), t.getCategory(), t.getStatus(), t.getNotes(), t.getCompletedAt());
        }
    }

    public record Stats(long total, long completed, long inProgress, long pending, long overdue,
                        long todayTotal, long todayCompleted, int completionPercent) {}
}
