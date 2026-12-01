package com.lifegrid.controller;

import com.lifegrid.dto.GoalDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalService goals;

    public GoalController(GoalService goals) {
        this.goals = goals;
    }

    @GetMapping
    public List<GoalDtos.Response> list(@AuthenticationPrincipal LifeGridUserDetails me) {
        return goals.list(me.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalDtos.Response create(@AuthenticationPrincipal LifeGridUserDetails me,
                                    @Valid @RequestBody GoalDtos.Request request) {
        return goals.create(me.getId(), request);
    }

    @PutMapping("/{id}")
    public GoalDtos.Response update(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                    @Valid @RequestBody GoalDtos.Request request) {
        return goals.update(me.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id) {
        goals.delete(me.getId(), id);
    }

    @PostMapping("/{id}/milestones")
    @ResponseStatus(HttpStatus.CREATED)
    public GoalDtos.Response addMilestone(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                          @Valid @RequestBody GoalDtos.MilestoneRequest request) {
        return goals.addMilestone(me.getId(), id, request);
    }

    @PutMapping("/{id}/milestones/{milestoneId}")
    public GoalDtos.Response updateMilestone(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                             @PathVariable Long milestoneId,
                                             @Valid @RequestBody GoalDtos.MilestoneRequest request) {
        return goals.updateMilestone(me.getId(), id, milestoneId, request);
    }

    @DeleteMapping("/{id}/milestones/{milestoneId}")
    public GoalDtos.Response deleteMilestone(@AuthenticationPrincipal LifeGridUserDetails me, @PathVariable Long id,
                                             @PathVariable Long milestoneId) {
        return goals.deleteMilestone(me.getId(), id, milestoneId);
    }
}
