package com.lifegrid.repository;

import com.lifegrid.entity.CalendarEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, Long> {
    Optional<CalendarEvent> findByIdAndUserId(Long id, Long userId);
    List<CalendarEvent> findByUserIdAndEventDateBetweenOrderByEventDateAscStartTimeAsc(Long userId, LocalDate from, LocalDate to);
}
