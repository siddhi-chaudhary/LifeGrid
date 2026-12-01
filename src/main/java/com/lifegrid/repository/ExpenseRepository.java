package com.lifegrid.repository;

import com.lifegrid.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    Optional<Expense> findByIdAndUserId(Long id, Long userId);

    List<Expense> findByUserIdAndExpenseDateOrderByIdDesc(Long userId, LocalDate date);

    /** Returns null when there are no rows. */
    @Query("select sum(e.amount) from Expense e where e.user.id = :userId and e.expenseDate between :from and :to")
    BigDecimal sumBetween(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select new com.lifegrid.repository.CategoryTotal(e.category, sum(e.amount)) from Expense e "
            + "where e.user.id = :userId and e.expenseDate between :from and :to "
            + "group by e.category order by sum(e.amount) desc")
    List<CategoryTotal> sumByCategory(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
