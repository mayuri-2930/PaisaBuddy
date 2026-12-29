package com.paisabuddy.backend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.paisabuddy.backend.model.Budget;
import com.paisabuddy.backend.model.User;
import jakarta.persistence.LockModeType;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByUserAndMonthStartOrderByCategoryKeyAsc(User user, LocalDate monthStart);
    Optional<Budget> findByUserAndMonthStartAndCategoryKey(User user, LocalDate monthStart, String categoryKey);
    boolean existsByUserAndMonthStartAndCategoryKey(User user, LocalDate monthStart, String categoryKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Budget b where b.id = :id and b.user = :user")
    Optional<Budget> findByIdAndUserForUpdate(@Param("id") Long id, @Param("user") User user);
}
