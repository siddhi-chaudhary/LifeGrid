package com.lifegrid.repository;

import com.lifegrid.entity.Habit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    Optional<Habit> findByIdAndUserId(Long id, Long userId);
    List<Habit> findByUserIdOrderByNameAsc(Long userId);
}
