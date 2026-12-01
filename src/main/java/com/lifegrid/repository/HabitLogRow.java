package com.lifegrid.repository;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Lightweight projection of a habit completion record. */
public record HabitLogRow(Long habitId, LocalDate logDate, BigDecimal value) {}
