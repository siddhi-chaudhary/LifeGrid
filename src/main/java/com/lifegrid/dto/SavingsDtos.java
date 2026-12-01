package com.lifegrid.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class SavingsDtos {
    private SavingsDtos() {}

    public enum Mode { ADD, WITHDRAW, SET }

    public record Request(
            @NotBlank(message = "Name your savings goal") @Size(max = 100) String name,
            @NotNull(message = "Enter a target") @DecimalMin(value = "0.01", message = "Target must be greater than zero")
            @Digits(integer = 10, fraction = 2) BigDecimal targetAmount,
            @DecimalMin(value = "0", message = "Saved amount cannot be negative") @Digits(integer = 10, fraction = 2) BigDecimal savedAmount,
            LocalDate targetDate) {}

    public record AdjustRequest(
            @NotNull(message = "Choose an action") Mode mode,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0", message = "Amount cannot be negative")
            @Digits(integer = 10, fraction = 2) BigDecimal amount) {}

    public record Response(Long id, String name, BigDecimal targetAmount, BigDecimal savedAmount, BigDecimal remaining,
                           LocalDate targetDate, int progressPercent, boolean reached) {}
}
