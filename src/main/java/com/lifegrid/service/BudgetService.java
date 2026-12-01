package com.lifegrid.service;

import com.lifegrid.dto.BudgetDtos;
import com.lifegrid.entity.Budget;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.BudgetRepository;
import com.lifegrid.repository.CategoryTotal;
import com.lifegrid.repository.ExpenseRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.BudgetCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
public class BudgetService {

    /** Category value that marks the overall monthly budget. */
    public static final String OVERALL = "ALL";

    private final BudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final UserRepository users;

    public BudgetService(BudgetRepository budgets, ExpenseRepository expenses, UserRepository users) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public BudgetDtos.Overview overview(Long userId, YearMonth month) {
        Map<String, BigDecimal> spentByCategory = new HashMap<>();
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (CategoryTotal row : expenses.sumByCategory(userId, month.atDay(1), month.atEndOfMonth())) {
            spentByCategory.put(row.category(), row.total());
            totalSpent = totalSpent.add(row.total());
        }
        BudgetDtos.Item overall = null;
        List<BudgetDtos.Item> categories = new ArrayList<>();
        for (Budget b : budgets.findByUserIdAndMonthStart(userId, month.atDay(1))) {
            if (OVERALL.equals(b.getCategory())) {
                overall = toItem(b, totalSpent);
            } else {
                categories.add(toItem(b, spentByCategory.getOrDefault(b.getCategory(), BigDecimal.ZERO)));
            }
        }
        categories.sort(Comparator.comparing(BudgetDtos.Item::category));
        return new BudgetDtos.Overview(month.toString(), overall, totalSpent, categories);
    }

    @Transactional
    public BudgetDtos.Overview set(Long userId, BudgetDtos.SetRequest request) {
        String category = normaliseCategory(request.category());
        LocalDate start = request.month().atDay(1);
        Budget budget = budgets.findByUserIdAndMonthStartAndCategory(userId, start, category).orElseGet(() -> {
            Budget created = new Budget();
            created.setUser(users.getReferenceById(userId));
            created.setMonthStart(start);
            created.setCategory(category);
            return created;
        });
        budget.setLimitAmount(request.limitAmount());
        budgets.save(budget);
        return overview(userId, request.month());
    }

    @Transactional
    public BudgetDtos.Overview delete(Long userId, Long id) {
        Budget budget = budgets.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Budget"));
        YearMonth month = YearMonth.from(budget.getMonthStart());
        budgets.delete(budget);
        return overview(userId, month);
    }

    /** Copies last month's limits into {@code month} for any limit that is not set yet. */
    @Transactional
    public BudgetDtos.Overview copyFromPreviousMonth(Long userId, YearMonth month) {
        LocalDate start = month.atDay(1);
        List<Budget> previous = budgets.findByUserIdAndMonthStart(userId, month.minusMonths(1).atDay(1));
        if (previous.isEmpty()) {
            throw new BadRequestException("There is no budget in the previous month to copy");
        }
        for (Budget old : previous) {
            if (budgets.findByUserIdAndMonthStartAndCategory(userId, start, old.getCategory()).isEmpty()) {
                Budget copy = new Budget();
                copy.setUser(users.getReferenceById(userId));
                copy.setMonthStart(start);
                copy.setCategory(old.getCategory());
                copy.setLimitAmount(old.getLimitAmount());
                budgets.save(copy);
            }
        }
        return overview(userId, month);
    }

    /** Overall monthly limit, if one is set. */
    @Transactional(readOnly = true)
    public Optional<BigDecimal> overallLimit(Long userId, YearMonth month) {
        return budgets.findByUserIdAndMonthStartAndCategory(userId, month.atDay(1), OVERALL).map(Budget::getLimitAmount);
    }

    private String normaliseCategory(String category) {
        String cleaned = Text.clean(category);
        if (cleaned == null || cleaned.equalsIgnoreCase(OVERALL)) return OVERALL;
        return FinanceCategories.EXPENSE.stream().filter(c -> c.equalsIgnoreCase(cleaned)).findFirst()
                .orElseThrow(() -> new BadRequestException("Unknown expense category: " + cleaned));
    }

    private BudgetDtos.Item toItem(Budget b, BigDecimal spent) {
        BudgetCalculator.Status s = BudgetCalculator.evaluate(b.getLimitAmount(), spent);
        return new BudgetDtos.Item(b.getId(), b.getCategory(), s.limit(), s.spent(), s.remaining(), s.percentUsed(), s.level());
    }
}
