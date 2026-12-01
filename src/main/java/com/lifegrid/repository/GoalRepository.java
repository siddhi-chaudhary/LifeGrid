package com.lifegrid.repository;

import com.lifegrid.entity.Goal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, Long> {

    @EntityGraph(attributePaths = "milestones")
    Optional<Goal> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "milestones")
    List<Goal> findByUserIdOrderByIdDesc(Long userId);

    List<Goal> findByUserIdAndTargetDateBetween(Long userId, LocalDate from, LocalDate to);
}
