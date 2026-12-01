package com.lifegrid.repository;

import com.lifegrid.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    Optional<Budget> findByIdAndUserId(Long id, Long userId);
    List<Budget> findByUserIdAndMonthStart(Long userId, LocalDate monthStart);
    Optional<Budget> findByUserIdAndMonthStartAndCategory(Long userId, LocalDate monthStart, String category);
}
