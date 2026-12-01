package com.lifegrid.controller;

import com.lifegrid.dto.BudgetDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgets;

    public BudgetController(BudgetService budgets) {
        this.budgets = budgets;
    }

    @GetMapping
    public BudgetDtos.Overview overview(@AuthenticationPrincipal LifeGridUserDetails me,
                                        @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return budgets.overview(me.getId(), ApiDates.orCurrent(month));
    }

    /** Creates or updates the overall (category "ALL") or a category limit for a month. */
    @PutMapping
    public BudgetDtos.Overview set(@AuthenticationPrincipal LifeGridUserDetails me,
                                   @Valid @RequestBody BudgetDtos.SetRequest request) {
        return budgets.set(me.getId(), request);
    }

    @PostMapping("/copy-previous")
    public BudgetDtos.Overview copyPrevious(@AuthenticationPrincipal LifeGridUserDetails me,
                                            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return budgets.copyFromPreviousMonth(me.getId(), month);
    }

    @DeleteMapping("/{id}")
    public BudgetDtos.Overview delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        return budgets.delete(me.getId(), id);
    }
}
