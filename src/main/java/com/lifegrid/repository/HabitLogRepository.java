package com.lifegrid.repository;

import com.lifegrid.entity.HabitLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HabitLogRepository extends JpaRepository<HabitLog, Long> {

    Optional<HabitLog> findByHabitIdAndLogDate(Long habitId, LocalDate logDate);

    List<HabitLog> findByHabitIdOrderByLogDateDesc(Long habitId, Pageable pageable);

    @Query("select new com.lifegrid.repository.HabitLogRow(l.habit.id, l.logDate, l.loggedValue) from HabitLog l "
            + "where l.habit.user.id = :userId")
    List<HabitLogRow> findAllRows(@Param("userId") Long userId);

    @Query("select new com.lifegrid.repository.HabitLogRow(l.habit.id, l.logDate, l.loggedValue) from HabitLog l "
            + "where l.habit.user.id = :userId and l.logDate between :from and :to")
    List<HabitLogRow> findRowsBetween(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
