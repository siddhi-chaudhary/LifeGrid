package com.lifegrid.controller;

import com.lifegrid.dto.SavingsDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.SavingsGoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/savings-goals")
public class SavingsGoalController {

    private final SavingsGoalService savings;

    public SavingsGoalController(SavingsGoalService savings) {
        this.savings = savings;
    }

    @GetMapping
    public List<SavingsDtos.Response> list(@AuthenticationPrincipal LifeGridUserDetails me) {
        return savings.list(me.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavingsDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                       @Valid @RequestBody SavingsDtos.Request request) {
        return savings.create(me.getId(), request);
    }

    @PutMapping("/{id}")
    public SavingsDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                       @Valid @RequestBody SavingsDtos.Request request) {
        return savings.update(me.getId(), id, request);
    }

    @PatchMapping("/{id}/saved")
    public SavingsDtos.Response adjust(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                       @Valid @RequestBody SavingsDtos.AdjustRequest request) {
        return savings.adjust(me.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        savings.delete(me.getId(), id);
    }
}
