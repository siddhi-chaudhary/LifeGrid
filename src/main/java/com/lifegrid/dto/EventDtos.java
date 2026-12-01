package com.lifegrid.dto;

import com.lifegrid.entity.EventCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public final class EventDtos {
    private EventDtos() {}

    public record Request(
            @NotBlank(message = "Give the event a title") @Size(max = 150) String title,
            @Size(max = 1000) String description,
            @NotNull(message = "Pick a date") LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            @NotNull(message = "Choose a category") EventCategory category) {}

    public record Response(Long id, String title, String description, LocalDate date, LocalTime startTime,
                           LocalTime endTime, EventCategory category) {}

    /** One entry on the calendar: an event, a planned task or a goal deadline. */
    public record CalendarItem(String type, Long id, String title, LocalDate date, LocalTime time,
                               String category, String status) {}
}
