package com.lifegrid.service;

import com.lifegrid.dto.BudgetDtos;
import com.lifegrid.dto.FinanceDtos;
import com.lifegrid.entity.Budget;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.repository.BudgetRepository;
import com.lifegrid.repository.CategoryTotal;
import com.lifegrid.repository.ExpenseRepository;
import com.lifegrid.repository.IncomeRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.BudgetCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceAndBudgetServiceTest {

    private static final YearMonth NOV = YearMonth.of(2026, 11);
    private static final LocalDate NOV_START = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_END = LocalDate.of(2026, 11, 30);

    @Mock ExpenseRepository expenses;
    @Mock IncomeRepository incomes;
    @Mock BudgetRepository budgets;
    @Mock UserRepository users;

    @Test
    void summaryComputesBalanceAndHighestSpendingCategory() {
        FinanceService service = new FinanceService(expenses, incomes, users);
        when(expenses.sumBetween(1L, NOV_START, NOV_END)).thenReturn(new BigDecimal("1200.00"));
        when(incomes.sumBetween(1L, NOV_START, NOV_END)).thenReturn(new BigDecimal("5000.00"));
        when(expenses.sumByCategory(1L, NOV_START, NOV_END)).thenReturn(List.of(
                new CategoryTotal("Food", new BigDecimal("900.00")),
                new CategoryTotal("Transport", new BigDecimal("300.00"))));

        FinanceDtos.Summary summary = service.summary(1L, NOV);

        assertThat(summary.totalExpenses()).isEqualByComparingTo("1200");
        assertThat(summary.totalIncome()).isEqualByComparingTo("5000");
        assertThat(summary.balance()).isEqualByComparingTo("3800");
        assertThat(summary.highestCategory().category()).isEqualTo("Food");
        assertThat(summary.highestCategory().percent()).isEqualTo(75);
    }

    @Test
    void summaryOfAnEmptyMonthIsZeroNotNull() {
        FinanceService service = new FinanceService(expenses, incomes, users);
        when(expenses.sumBetween(1L, NOV_START, NOV_END)).thenReturn(null);
        when(incomes.sumBetween(1L, NOV_START, NOV_END)).thenReturn(null);
        when(expenses.sumByCategory(1L, NOV_START, NOV_END)).thenReturn(List.of());

        FinanceDtos.Summary summary = service.summary(1L, NOV);

        assertThat(summary.balance()).isEqualByComparingTo("0");
        assertThat(summary.highestCategory()).isNull();
    }

    @Test
    void budgetOverviewTracksActualSpendingAgainstLimits() {
        BudgetService service = new BudgetService(budgets, expenses, users);
        when(expenses.sumByCategory(1L, NOV_START, NOV_END)).thenReturn(List.of(
                new CategoryTotal("Food", new BigDecimal("800")),
                new CategoryTotal("Shopping", new BigDecimal("300"))));
        when(budgets.findByUserIdAndMonthStart(1L, NOV_START)).thenReturn(List.of(
                budget("ALL", "1000"), budget("Food", "1000"), budget("Transport", "500")));

        BudgetDtos.Overview overview = service.overview(1L, NOV);

        assertThat(overview.totalSpent()).isEqualByComparingTo("1100");
        assertThat(overview.overall().level()).isEqualTo(BudgetCalculator.Level.EXCEEDED);
        assertThat(overview.overall().remaining()).isEqualByComparingTo("-100");
        assertThat(overview.categories()).extracting(BudgetDtos.Item::category).containsExactly("Food", "Transport");
        assertThat(overview.categories().get(0).level()).isEqualTo(BudgetCalculator.Level.WARNING);
        assertThat(overview.categories().get(1).spent()).isEqualByComparingTo("0");
        assertThat(overview.categories().get(1).level()).isEqualTo(BudgetCalculator.Level.OK);
    }

    @Test
    void unknownBudgetCategoryIsRejected() {
        BudgetService service = new BudgetService(budgets, expenses, users);
        BudgetDtos.SetRequest request = new BudgetDtos.SetRequest(NOV, "Spaceships", new BigDecimal("100"));

        assertThatThrownBy(() -> service.set(1L, request)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void copyingFromAMonthWithoutBudgetsFails() {
        BudgetService service = new BudgetService(budgets, expenses, users);
        when(budgets.findByUserIdAndMonthStart(1L, LocalDate.of(2026, 10, 1))).thenReturn(List.of());

        assertThatThrownBy(() -> service.copyFromPreviousMonth(1L, NOV)).isInstanceOf(BadRequestException.class);
    }

    private static Budget budget(String category, String limit) {
        Budget b = new Budget();
        b.setCategory(category);
        b.setMonthStart(NOV_START);
        b.setLimitAmount(new BigDecimal(limit));
        return b;
    }
}
