package com.paisabuddy.backend.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import jakarta.persistence.LockModeType;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByUserOrderByDateDescCreatedAtDesc(User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.id = :id and t.user = :user")
    Optional<Transaction> findByIdAndUserForUpdate(@Param("id") Long id, @Param("user") User user);

    @Query("""
        select t from Transaction t
        where t.user = :user
          and (:type is null or t.type = :type)
          and (:category is null or lower(t.category) = lower(:category))
          and (:fromDate is null or t.date >= :fromDate)
          and (:toDate is null or t.date <= :toDate)
          and (:search is null or lower(t.description) like lower(concat('%', :search, '%'))
               or lower(t.category) like lower(concat('%', :search, '%')))
        order by t.date desc, t.createdAt desc
        """)
    List<Transaction> searchByUser(@Param("user") User user,
                                   @Param("type") Transaction.Type type,
                                   @Param("category") String category,
                                   @Param("fromDate") LocalDate fromDate,
                                   @Param("toDate") LocalDate toDate,
                                   @Param("search") String search);

    List<Transaction> findByUserAndTypeAndDateGreaterThanEqualAndDateLessThanOrderByDateDescCreatedAtDesc(
            User user, Transaction.Type type, LocalDate start, LocalDate endExclusive);

    boolean existsBySourceKey(String sourceKey);

    Optional<Transaction> findBySourceKey(String sourceKey);

    @Query("""
        select coalesce(sum(t.amount), 0) from Transaction t
        where t.user = :user and t.type = :type and t.date >= :start and t.date < :endExclusive
        """)
    BigDecimal sumByUserAndTypeAndDateRange(@Param("user") User user,
                                            @Param("type") Transaction.Type type,
                                            @Param("start") LocalDate start,
                                            @Param("endExclusive") LocalDate endExclusive);

    @Query("""
        select coalesce(sum(t.amount), 0) from Transaction t
        where t.user = :user and t.type = :type and lower(t.category) = lower(:category)
          and t.date >= :start and t.date < :endExclusive
        """)
    BigDecimal sumByUserTypeCategoryDateRange(@Param("user") User user,
                                               @Param("type") Transaction.Type type,
                                               @Param("category") String category,
                                               @Param("start") LocalDate start,
                                               @Param("endExclusive") LocalDate endExclusive);

    @Query("""
        select t.category, coalesce(sum(t.amount), 0) from Transaction t
        where t.user = :user and t.type = :type and t.date >= :start and t.date < :endExclusive
        group by t.category order by sum(t.amount) desc
        """)
    List<Object[]> sumByCategoryForUserAndTypeAndDateRange(@Param("user") User user,
                                                            @Param("type") Transaction.Type type,
                                                            @Param("start") LocalDate start,
                                                            @Param("endExclusive") LocalDate endExclusive);

    @Query("""
        select coalesce(sum(t.amount), 0) from Transaction t
        where t.user = :user and t.type = :type
          and t.date >= :start and t.date < :endExclusive
          and lower(t.category) <> lower(:excludedCategory)
        """)
    BigDecimal sumNonSalaryCreditsByUserAndDateRange(@Param("user") User user,
                                                      @Param("type") Transaction.Type type,
                                                      @Param("start") LocalDate start,
                                                      @Param("endExclusive") LocalDate endExclusive,
                                                      @Param("excludedCategory") String excludedCategory);
}
