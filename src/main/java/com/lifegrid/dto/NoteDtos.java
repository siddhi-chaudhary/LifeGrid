package com.lifegrid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class NoteDtos {
    private NoteDtos() {}

    public record Request(
            @NotBlank(message = "Give the note a title") @Size(max = 150) String title,
            @Size(max = 20000) String content,
            @Size(max = 50) String category) {}

    public record Response(Long id, String title, String content, String category,
                           LocalDateTime createdAt, LocalDateTime updatedAt) {}
}
