package com.lifegrid.service;

import com.lifegrid.dto.GoalDtos;
import com.lifegrid.entity.Goal;
import com.lifegrid.entity.GoalStatus;
import com.lifegrid.entity.Milestone;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.GoalRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.GoalProgressCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class GoalService {

    private final GoalRepository goals;
    private final UserRepository users;

    public GoalService(GoalRepository goals, UserRepository users) {
        this.goals = goals;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<GoalDtos.Response> list(Long userId) {
        return goals.findByUserIdOrderByIdDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public GoalDtos.Response create(Long userId, GoalDtos.Request request) {
        Goal goal = new Goal();
        goal.setUser(users.getReferenceById(userId));
        apply(goal, request);
        return toResponse(goals.save(goal));
    }

    @Transactional
    public GoalDtos.Response update(Long userId, Long id, GoalDtos.Request request) {
        Goal goal = find(userId, id);
        apply(goal, request);
        return toResponse(goal);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        goals.delete(find(userId, id));
    }

    @Transactional
    public GoalDtos.Response addMilestone(Long userId, Long goalId, GoalDtos.MilestoneRequest request) {
        Goal goal = find(userId, goalId);
        Milestone milestone = new Milestone();
        milestone.setTitle(request.title().trim());
        milestone.setCompleted(Boolean.TRUE.equals(request.completed()));
        goal.addMilestone(milestone);
        syncStatus(goal);
        goals.flush(); // assigns the new milestone id before the response is built
        return toResponse(goal);
    }

    @Transactional
    public GoalDtos.Response updateMilestone(Long userId, Long goalId, Long milestoneId, GoalDtos.MilestoneRequest request) {
        Goal goal = find(userId, goalId);
        Milestone milestone = findMilestone(goal, milestoneId);
        milestone.setTitle(request.title().trim());
        if (request.completed() != null) milestone.setCompleted(request.completed());
        syncStatus(goal);
        return toResponse(goal);
    }

    @Transactional
    public GoalDtos.Response deleteMilestone(Long userId, Long goalId, Long milestoneId) {
        Goal goal = find(userId, goalId);
        Milestone milestone = findMilestone(goal, milestoneId);
        goal.getMilestones().remove(milestone);
        syncStatus(goal);
        return toResponse(goal);
    }

    private Goal find(Long userId, Long id) {
        return goals.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Goal"));
    }

    private Milestone findMilestone(Goal goal, Long milestoneId) {
        return goal.getMilestones().stream().filter(m -> m.getId().equals(milestoneId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Milestone"));
    }

    private void apply(Goal goal, GoalDtos.Request request) {
        goal.setTitle(request.title().trim());
        goal.setDescription(Text.clean(request.description()));
        goal.setCategory(Text.cleanOr(request.category(), "General"));
        goal.setTargetDate(request.targetDate());
        if (request.status() != null) goal.setStatus(request.status());
    }

    private void syncStatus(Goal goal) {
        int done = (int) goal.getMilestones().stream().filter(Milestone::isCompleted).count();
        goal.setStatus(GoalProgressCalculator.statusAfterMilestoneChange(goal.getStatus(), done, goal.getMilestones().size()));
    }

    private GoalDtos.Response toResponse(Goal goal) {
        List<GoalDtos.MilestoneResponse> milestones = goal.getMilestones().stream()
                .map(m -> new GoalDtos.MilestoneResponse(m.getId(), m.getTitle(), m.isCompleted(), m.getCompletedAt()))
                .toList();
        int done = (int) milestones.stream().filter(GoalDtos.MilestoneResponse::completed).count();
        int percent = GoalProgressCalculator.percent(done, milestones.size(), goal.getStatus());
        return new GoalDtos.Response(goal.getId(), goal.getTitle(), goal.getDescription(), goal.getCategory(),
                goal.getTargetDate(), goal.getStatus(), percent, done, milestones.size(), milestones);
    }
}
