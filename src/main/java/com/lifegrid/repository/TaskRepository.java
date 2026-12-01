package com.lifegrid.repository;

import com.lifegrid.entity.Task;
import com.lifegrid.entity.TaskStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Optional<Task> findByIdAndUserId(Long id, Long userId);

    List<Task> findByUserIdAndPlannedDate(Long userId, LocalDate plannedDate);

    List<Task> findByUserIdAndPlannedDateBetween(Long userId, LocalDate from, LocalDate to);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, TaskStatus status);

    long countByUserIdAndPlannedDate(Long userId, LocalDate plannedDate);

    long countByUserIdAndPlannedDateAndStatus(Long userId, LocalDate plannedDate, TaskStatus status);

    /** Unfinished tasks from days before {@code date} (candidates for rescheduling). */
    List<Task> findByUserIdAndPlannedDateBeforeAndStatusNotOrderByPlannedDateDesc(
            Long userId, LocalDate date, TaskStatus status, Pageable pageable);

    @Query("select count(t) from Task t where t.user.id = :userId and t.status <> :done "
            + "and coalesce(t.dueDate, t.plannedDate) < :today")
    long countOverdue(@Param("userId") Long userId, @Param("done") TaskStatus done, @Param("today") LocalDate today);
}
