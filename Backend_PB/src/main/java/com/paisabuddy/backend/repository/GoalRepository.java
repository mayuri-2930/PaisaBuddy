package com.paisabuddy.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.paisabuddy.backend.model.Goal;
import com.paisabuddy.backend.model.User;
import jakarta.persistence.LockModeType;

public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByUser(User user);
    Optional<Goal> findByIdAndUser(Long id, User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Goal g where g.id = :id and g.user = :user")
    Optional<Goal> findByIdAndUserForUpdate(@Param("id") Long id, @Param("user") User user);
}
