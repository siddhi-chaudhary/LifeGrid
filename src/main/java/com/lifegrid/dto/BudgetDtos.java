package com.lifegrid.dto;

import com.lifegrid.service.calc.BudgetCalculator;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

public final class BudgetDtos {
    private BudgetDtos() {}

    /** {@code category} null or "ALL" sets the overall monthly budget. */
    public record SetRequest(
            @NotNull(message = "Month is required") YearMonth month,
            String category,
            @NotNull(message = "Enter a limit") @DecimalMin(value = "0.01", message = "Limit must be greater than zero")
            @Digits(integer = 10, fraction = 2) BigDecimal limitAmount) {}

    public record Item(Long id, String category, BigDecimal limit, BigDecimal spent, BigDecimal remaining,
                       int percentUsed, BudgetCalculator.Level level) {}

    public record Overview(String month, Item overall, BigDecimal totalSpent, List<Item> categories) {}
}
