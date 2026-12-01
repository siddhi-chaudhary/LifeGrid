package com.lifegrid.dto;

import com.lifegrid.entity.GoalStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class GoalDtos {
    private GoalDtos() {}

    public record Request(
            @NotBlank(message = "Give the goal a title") @Size(max = 150) String title,
            @Size(max = 5000) String description,
            @Size(max = 50) String category,
            LocalDate targetDate,
            GoalStatus status) {}

    public record MilestoneRequest(@NotBlank(message = "Milestone title is required") @Size(max = 150) String title,
                                   Boolean completed) {}

    public record MilestoneResponse(Long id, String title, boolean completed, LocalDateTime completedAt) {}

    public record Response(Long id, String title, String description, String category, LocalDate targetDate,
                           GoalStatus status, int progressPercent, int milestonesDone, int milestonesTotal,
                           List<MilestoneResponse> milestones) {}
}
