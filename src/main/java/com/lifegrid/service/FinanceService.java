package com.lifegrid.service;

import com.lifegrid.dto.FinanceDtos;
import com.lifegrid.entity.Expense;
import com.lifegrid.entity.Income;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.CategoryTotal;
import com.lifegrid.repository.ExpenseRepository;
import com.lifegrid.repository.IncomeRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.BudgetCalculator;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class FinanceService {

    private final ExpenseRepository expenses;
    private final IncomeRepository incomes;
    private final UserRepository users;

    public FinanceService(ExpenseRepository expenses, IncomeRepository incomes, UserRepository users) {
        this.expenses = expenses;
        this.incomes = incomes;
        this.users = users;
    }

    public FinanceDtos.Meta meta() {
        return new FinanceDtos.Meta(FinanceCategories.EXPENSE, FinanceCategories.INCOME, FinanceCategories.PAYMENT_METHODS);
    }

    // ---------------------------------------------------------------- expenses

    @Transactional
    public FinanceDtos.ExpenseResponse createExpense(Long userId, FinanceDtos.ExpenseRequest request) {
        Expense expense = new Expense();
        expense.setUser(users.getReferenceById(userId));
        apply(expense, request);
        return toResponse(expenses.save(expense));
    }

    @Transactional
    public FinanceDtos.ExpenseResponse updateExpense(Long userId, Long id, FinanceDtos.ExpenseRequest request) {
        Expense expense = findExpense(userId, id);
        apply(expense, request);
        return toResponse(expense);
    }

    @Transactional
    public void deleteExpense(Long userId, Long id) {
        expenses.delete(findExpense(userId, id));
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.ExpenseResponse> expensesOn(Long userId, LocalDate date) {
        return expenses.findByUserIdAndExpenseDateOrderByIdDesc(userId, date).stream().map(this::toResponse).toList();
    }

    // ----------------------------------------------------------------- income

    @Transactional
    public FinanceDtos.IncomeResponse createIncome(Long userId, FinanceDtos.IncomeRequest request) {
        Income income = new Income();
        income.setUser(users.getReferenceById(userId));
        apply(income, request);
        return toResponse(incomes.save(income));
    }

    @Transactional
    public FinanceDtos.IncomeResponse updateIncome(Long userId, Long id, FinanceDtos.IncomeRequest request) {
        Income income = findIncome(userId, id);
        apply(income, request);
        return toResponse(income);
    }

    @Transactional
    public void deleteIncome(Long userId, Long id) {
        incomes.delete(findIncome(userId, id));
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.IncomeResponse> incomeOn(Long userId, LocalDate date) {
        return incomes.findByUserIdAndIncomeDateOrderByIdDesc(userId, date).stream().map(this::toResponse).toList();
    }

    // ----------------------------------------------------------- combined views

    /**
     * Transactions for one day ({@code date}) or otherwise for the whole month, newest first.
     * {@code type} may be EXPENSE or INCOME to show only one side.
     */
    @Transactional(readOnly = true)
    public List<FinanceDtos.Transaction> transactions(Long userId, YearMonth month, LocalDate date, String category,
                                                      String q, String type) {
        LocalDate from = date != null ? date : month.atDay(1);
        LocalDate to = date != null ? date : month.atEndOfMonth();
        List<FinanceDtos.Transaction> result = new ArrayList<>();
        boolean wantExpenses = type == null || type.isBlank() || type.equalsIgnoreCase("EXPENSE");
        boolean wantIncome = type == null || type.isBlank() || type.equalsIgnoreCase("INCOME");
        if (wantExpenses) {
            Specification<Expense> spec = spec(userId, "expenseDate", from, to, category, q, "title", "notes");
            for (Expense e : expenses.findAll(spec, Sort.by(Sort.Direction.DESC, "expenseDate", "id"))) {
                result.add(new FinanceDtos.Transaction("EXPENSE", e.getId(), e.getTitle(), e.getAmount(), e.getCategory(),
                        e.getExpenseDate(), e.getPaymentMethod(), e.getNotes()));
            }
        }
        if (wantIncome) {
            Specification<Income> spec = spec(userId, "incomeDate", from, to, category, q, "source", "notes");
            for (Income i : incomes.findAll(spec, Sort.by(Sort.Direction.DESC, "incomeDate", "id"))) {
                result.add(new FinanceDtos.Transaction("INCOME", i.getId(), i.getSource(), i.getAmount(), i.getCategory(),
                        i.getIncomeDate(), null, i.getNotes()));
            }
        }
        result.sort(Comparator.comparing(FinanceDtos.Transaction::date).reversed()
                .thenComparing(Comparator.comparing(FinanceDtos.Transaction::id).reversed()));
        return result;
    }

    @Transactional(readOnly = true)
    public FinanceDtos.Summary summary(Long userId, YearMonth month) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        BigDecimal totalExpenses = orZero(expenses.sumBetween(userId, from, to));
        BigDecimal totalIncome = orZero(incomes.sumBetween(userId, from, to));
        List<FinanceDtos.CategoryAmount> breakdown = categoryBreakdown(userId, month, totalExpenses);
        FinanceDtos.CategoryAmount highest = breakdown.isEmpty() ? null : breakdown.get(0);
        return new FinanceDtos.Summary(month.toString(), totalExpenses, totalIncome,
                totalIncome.subtract(totalExpenses), highest, breakdown);
    }

    /** Spending per category for a month, highest first. */
    @Transactional(readOnly = true)
    public List<FinanceDtos.CategoryAmount> categoryBreakdown(Long userId, YearMonth month, BigDecimal totalExpenses) {
        List<FinanceDtos.CategoryAmount> list = new ArrayList<>();
        for (CategoryTotal row : expenses.sumByCategory(userId, month.atDay(1), month.atEndOfMonth())) {
            list.add(new FinanceDtos.CategoryAmount(row.category(), row.total(),
                    BudgetCalculator.percent(row.total(), totalExpenses)));
        }
        return list;
    }

    @Transactional(readOnly = true)
    public BigDecimal totalExpenses(Long userId, YearMonth month) {
        return orZero(expenses.sumBetween(userId, month.atDay(1), month.atEndOfMonth()));
    }

    @Transactional(readOnly = true)
    public BigDecimal totalIncome(Long userId, YearMonth month) {
        return orZero(incomes.sumBetween(userId, month.atDay(1), month.atEndOfMonth()));
    }

    // ----------------------------------------------------------------- helpers

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private <T> Specification<T> spec(Long userId, String dateField, LocalDate from, LocalDate to,
                                      String category, String q, String... textFields) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("user").get("id"), userId));
            p.add(cb.between(root.<LocalDate>get(dateField), from, to));
            String cat = Text.clean(category);
            if (cat != null) p.add(cb.equal(cb.lower(root.<String>get("category")), cat.toLowerCase()));
            String text = Text.clean(q);
            if (text != null) {
                String like = "%" + text.toLowerCase() + "%";
                Predicate[] any = new Predicate[textFields.length];
                for (int i = 0; i < textFields.length; i++) {
                    any[i] = cb.like(cb.lower(root.<String>get(textFields[i])), like);
                }
                p.add(cb.or(any));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private Expense findExpense(Long userId, Long id) {
        return expenses.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Expense"));
    }

    private Income findIncome(Long userId, Long id) {
        return incomes.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Income"));
    }

    private void apply(Expense e, FinanceDtos.ExpenseRequest r) {
        e.setTitle(r.title().trim());
        e.setAmount(r.amount());
        e.setCategory(r.category().trim());
        e.setExpenseDate(r.date());
        e.setPaymentMethod(Text.clean(r.paymentMethod()));
        e.setNotes(Text.clean(r.notes()));
    }

    private void apply(Income i, FinanceDtos.IncomeRequest r) {
        i.setSource(r.source().trim());
        i.setAmount(r.amount());
        i.setCategory(r.category().trim());
        i.setIncomeDate(r.date());
        i.setNotes(Text.clean(r.notes()));
    }

    private FinanceDtos.ExpenseResponse toResponse(Expense e) {
        return new FinanceDtos.ExpenseResponse(e.getId(), e.getTitle(), e.getAmount(), e.getCategory(),
                e.getExpenseDate(), e.getPaymentMethod(), e.getNotes());
    }

    private FinanceDtos.IncomeResponse toResponse(Income i) {
        return new FinanceDtos.IncomeResponse(i.getId(), i.getSource(), i.getAmount(), i.getCategory(),
                i.getIncomeDate(), i.getNotes());
    }
}
