package com.lifegrid.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class FinanceDtos {
    private FinanceDtos() {}

    public record ExpenseRequest(
            @NotBlank(message = "What did you spend on?") @Size(max = 150) String title,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
            @Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places") BigDecimal amount,
            @NotBlank(message = "Choose a category") @Size(max = 50) String category,
            @NotNull(message = "Pick a date") LocalDate date,
            @Size(max = 30) String paymentMethod,
            @Size(max = 500) String notes) {}

    public record ExpenseResponse(Long id, String title, BigDecimal amount, String category, LocalDate date,
                                  String paymentMethod, String notes) {}

    public record IncomeRequest(
            @NotBlank(message = "Where did the money come from?") @Size(max = 150) String source,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
            @Digits(integer = 10, fraction = 2, message = "Use at most 2 decimal places") BigDecimal amount,
            @NotBlank(message = "Choose a category") @Size(max = 50) String category,
            @NotNull(message = "Pick a date") LocalDate date,
            @Size(max = 500) String notes) {}

    public record IncomeResponse(Long id, String source, BigDecimal amount, String category, LocalDate date, String notes) {}

    /** Expenses and income merged into one list for the transactions table. */
    public record Transaction(String type, Long id, String title, BigDecimal amount, String category,
                              LocalDate date, String paymentMethod, String notes) {}

    public record CategoryAmount(String category, BigDecimal amount, int percent) {}

    public record Summary(String month, BigDecimal totalExpenses, BigDecimal totalIncome, BigDecimal balance,
                          CategoryAmount highestCategory, List<CategoryAmount> categoryBreakdown) {}

    public record Meta(List<String> expenseCategories, List<String> incomeCategories, List<String> paymentMethods) {}
}
