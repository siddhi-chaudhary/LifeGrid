package com.lifegrid.controller;

import com.lifegrid.dto.FinanceDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.FinanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService finance;

    public FinanceController(FinanceService finance) {
        this.finance = finance;
    }

    @GetMapping("/meta")
    public FinanceDtos.Meta meta() {
        return finance.meta();
    }

    @GetMapping("/summary")
    public FinanceDtos.Summary summary(@AuthenticationPrincipal LifeGridUserDetails me,
                                       @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return finance.summary(me.getId(), ApiDates.orCurrent(month));
    }

    /** All transactions of a month, or of a single day when {@code date} is given. */
    @GetMapping("/transactions")
    public List<FinanceDtos.Transaction> transactions(
            @AuthenticationPrincipal LifeGridUserDetails me,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type) {
        return finance.transactions(me.getId(), ApiDates.orCurrent(month), date, category, q, type);
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public FinanceDtos.ExpenseResponse createExpense(@AuthenticationPrincipal LifeGridUserDetails me,
                                                     @Valid @RequestBody FinanceDtos.ExpenseRequest request) {
        return finance.createExpense(me.getId(), request);
    }

    @PutMapping("/expenses/{id}")
    public FinanceDtos.ExpenseResponse updateExpense(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                                     @Valid @RequestBody FinanceDtos.ExpenseRequest request) {
        return finance.updateExpense(me.getId(), id, request);
    }

    @DeleteMapping("/expenses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        finance.deleteExpense(me.getId(), id);
    }

    @PostMapping("/incomes")
    @ResponseStatus(HttpStatus.CREATED)
    public FinanceDtos.IncomeResponse createIncome(@AuthenticationPrincipal LifeGridUserDetails me,
                                                   @Valid @RequestBody FinanceDtos.IncomeRequest request) {
        return finance.createIncome(me.getId(), request);
    }

    @PutMapping("/incomes/{id}")
    public FinanceDtos.IncomeResponse updateIncome(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                                   @Valid @RequestBody FinanceDtos.IncomeRequest request) {
        return finance.updateIncome(me.getId(), id, request);
    }

    @DeleteMapping("/incomes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIncome(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        finance.deleteIncome(me.getId(), id);
    }
}
