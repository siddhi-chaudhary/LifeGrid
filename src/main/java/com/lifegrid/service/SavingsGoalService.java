package com.lifegrid.service;

import com.lifegrid.dto.SavingsDtos;
import com.lifegrid.entity.SavingsGoal;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ResourceNotFoundException;
import com.lifegrid.repository.SavingsGoalRepository;
import com.lifegrid.repository.UserRepository;
import com.lifegrid.service.calc.BudgetCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SavingsGoalService {

    private final SavingsGoalRepository goals;
    private final UserRepository users;

    public SavingsGoalService(SavingsGoalRepository goals, UserRepository users) {
        this.goals = goals;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<SavingsDtos.Response> list(Long userId) {
        return goals.findByUserIdOrderByIdDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public SavingsDtos.Response create(Long userId, SavingsDtos.Request request) {
        SavingsGoal goal = new SavingsGoal();
        goal.setUser(users.getReferenceById(userId));
        apply(goal, request);
        return toResponse(goals.save(goal));
    }

    @Transactional
    public SavingsDtos.Response update(Long userId, Long id, SavingsDtos.Request request) {
        SavingsGoal goal = find(userId, id);
        apply(goal, request);
        return toResponse(goal);
    }

    /** Manual update of the saved amount: add money, withdraw money, or set an exact value. */
    @Transactional
    public SavingsDtos.Response adjust(Long userId, Long id, SavingsDtos.AdjustRequest request) {
        SavingsGoal goal = find(userId, id);
        BigDecimal current = goal.getSavedAmount();
        BigDecimal updated = switch (request.mode()) {
            case ADD -> current.add(request.amount());
            case WITHDRAW -> current.subtract(request.amount());
            case SET -> request.amount();
        };
        if (updated.signum() < 0) {
            throw new BadRequestException("You cannot withdraw more than the amount saved");
        }
        goal.setSavedAmount(updated);
        return toResponse(goal);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        goals.delete(find(userId, id));
    }

    private SavingsGoal find(Long userId, Long id) {
        return goals.findByIdAndUserId(id, userId).orElseThrow(() -> new ResourceNotFoundException("Savings goal"));
    }

    private void apply(SavingsGoal goal, SavingsDtos.Request request) {
        goal.setName(request.name().trim());
        goal.setTargetAmount(request.targetAmount());
        goal.setSavedAmount(request.savedAmount() == null ? BigDecimal.ZERO : request.savedAmount());
        goal.setTargetDate(request.targetDate());
    }

    private SavingsDtos.Response toResponse(SavingsGoal g) {
        int percent = Math.min(100, BudgetCalculator.percent(g.getSavedAmount(), g.getTargetAmount()));
        BigDecimal remaining = g.getTargetAmount().subtract(g.getSavedAmount()).max(BigDecimal.ZERO);
        return new SavingsDtos.Response(g.getId(), g.getName(), g.getTargetAmount(), g.getSavedAmount(), remaining,
                g.getTargetDate(), percent, g.getSavedAmount().compareTo(g.getTargetAmount()) >= 0);
    }
}
