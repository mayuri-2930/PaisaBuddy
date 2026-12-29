package com.paisabuddy.backend.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.User;
import jakarta.persistence.LockModeType;

public interface ReservedRepository extends JpaRepository<Reserved, Long> {

    List<Reserved> findByUserOrderByDueDateAscIdAsc(User user);

    @Query("""
        select r from Reserved r
        where r.user = :user and r.status <> :paid
          and r.dueDate >= :start and r.dueDate < :endExclusive
        """)
    List<Reserved> findCurrentMonthUnpaid(@Param("user") User user,
                                          @Param("paid") Reserved.Status paid,
                                          @Param("start") LocalDate start,
                                          @Param("endExclusive") LocalDate endExclusive);

    List<Reserved> findByParentIdAndUser(Long parentId, User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reserved r where r.id = :id and r.user = :user")
    Optional<Reserved> findByIdAndUserForUpdate(@Param("id") Long id, @Param("user") User user);
}
