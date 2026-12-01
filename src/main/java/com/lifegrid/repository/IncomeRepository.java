package com.lifegrid.repository;

import com.lifegrid.entity.Income;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IncomeRepository extends JpaRepository<Income, Long>, JpaSpecificationExecutor<Income> {

    Optional<Income> findByIdAndUserId(Long id, Long userId);

    List<Income> findByUserIdAndIncomeDateOrderByIdDesc(Long userId, LocalDate date);

    /** Returns null when there are no rows. */
    @Query("select sum(i.amount) from Income i where i.user.id = :userId and i.incomeDate between :from and :to")
    BigDecimal sumBetween(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
