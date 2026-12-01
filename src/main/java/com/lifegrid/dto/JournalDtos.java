package com.lifegrid.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class JournalDtos {
    private JournalDtos() {}

    /** Only fields that are present (non-null) are changed; an empty string clears a field. */
    public record Request(
            @Pattern(regexp = "|AMAZING|HAPPY|CALM|OKAY|SAD|STRESSED", message = "Unknown mood") String mood,
            @Size(max = 10000) String dailyNotes,
            @Size(max = 10000) String thoughts,
            @Size(max = 10000) String feeling,
            @Size(max = 10000) String wentWell,
            @Size(max = 10000) String couldImprove,
            @Size(max = 10000) String highlights,
            @Size(max = 10000) String reflection) {}

    public record Response(LocalDate date, String mood, String dailyNotes, String thoughts, String feeling,
                           String wentWell, String couldImprove, String highlights, String reflection) {}
}
