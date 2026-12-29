package com.paisabuddy.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.paisabuddy.backend.model.Goal;
import com.paisabuddy.backend.model.GoalContribution;
import com.paisabuddy.backend.model.User;

public interface GoalContributionRepository extends JpaRepository<GoalContribution, Long> {
    List<GoalContribution> findByGoalOrderByContributedAtDesc(Goal goal);

    @Query("""
        select coalesce(sum(c.amount), 0) from GoalContribution c
        where c.goal.user = :user and c.contributedAt >= :start and c.contributedAt < :endExclusive
        """)
    BigDecimal sumByUserAndContributedAtRange(@Param("user") User user,
                                              @Param("start") LocalDateTime start,
                                              @Param("endExclusive") LocalDateTime endExclusive);

    @Query("select coalesce(sum(c.amount), 0) from GoalContribution c where c.goal = :goal")
    BigDecimal sumByGoal(@Param("goal") Goal goal);
}
