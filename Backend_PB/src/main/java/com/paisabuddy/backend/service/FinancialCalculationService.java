package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paisabuddy.backend.dto.DashboardResponse;
import com.paisabuddy.backend.model.Goal;
import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.GoalContributionRepository;
import com.paisabuddy.backend.repository.GoalRepository;
import com.paisabuddy.backend.repository.ReservedRepository;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class FinancialCalculationService {

    public static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final String SALARY_CATEGORY = "Salary";

    private final TransactionRepository transactionRepository;
    private final ReservedRepository reservedRepository;
    private final GoalRepository goalRepository;
    private final GoalContributionRepository contributionRepository;

    public FinancialCalculationService(TransactionRepository transactionRepository,
                                       ReservedRepository reservedRepository,
                                       GoalRepository goalRepository,
                                       GoalContributionRepository contributionRepository) {
        this.transactionRepository = transactionRepository;
        this.reservedRepository = reservedRepository;
        this.goalRepository = goalRepository;
        this.contributionRepository = contributionRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user) {
        return getDashboard(user, YearMonth.now());
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(User user, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.atStartOfDay();

        BigDecimal totalIncome = getMonthlyIncome(user, month);
        BigDecimal totalSpent = getMonthlyExpenses(user, month);
        BigDecimal totalReserved = getReservedTotal(user, month);
        BigDecimal goalSaved = money(contributionRepository.sumByUserAndContributedAtRange(user, startTime, endTime));
        BigDecimal spendable = totalIncome.subtract(totalSpent).subtract(totalReserved).subtract(goalSaved)
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        List<Goal> goals = goalRepository.findByUser(user);
        BigDecimal availableBalance = totalIncome.subtract(totalSpent).setScale(2, RoundingMode.HALF_UP);
        BigDecimal monthlySavings = availableBalance.subtract(totalReserved).setScale(2, RoundingMode.HALF_UP);
        BigDecimal savingsRate = totalIncome.signum() == 0 ? ZERO
                : monthlySavings.multiply(BigDecimal.valueOf(100)).divide(totalIncome, 2, RoundingMode.HALF_UP);

        DashboardResponse response = new DashboardResponse(totalIncome, totalSpent, totalReserved, goalSaved,
                spendable, (long) goals.size());
        response.setMonthlyIncome(totalIncome);
        response.setAvailableBalance(availableBalance);
        response.setMonthlySavings(monthlySavings);
        response.setSavingsRatePercent(savingsRate);
        return response;
    }

    @Transactional(readOnly = true)
    public BigDecimal getMonthlyIncome(User user, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        BigDecimal baselineIncome = money(user.getMonthlyIncome());
        BigDecimal additionalCredits = money(transactionRepository.sumNonSalaryCreditsByUserAndDateRange(
                user, Transaction.Type.CREDIT, start, end, SALARY_CATEGORY));
        return baselineIncome.add(additionalCredits).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public BigDecimal getMonthlyExpenses(User user, YearMonth month) {
        return money(transactionRepository.sumByUserAndTypeAndDateRange(
                user, Transaction.Type.DEBIT, month.atDay(1), month.plusMonths(1).atDay(1)));
    }

    @Transactional(readOnly = true)
    public BigDecimal getReservedTotal(User user, YearMonth month) {
        return reservedRepository.findCurrentMonthUnpaid(user, Reserved.Status.PAID,
                        month.atDay(1), month.plusMonths(1).atDay(1)).stream()
                .map(Reserved::getAmount).map(FinancialCalculationService::money)
                .reduce(ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public BigDecimal getMonthlySavingsCapacity(User user) {
        DashboardResponse current = getDashboard(user, YearMonth.now());
        return current.getMonthlySavings().max(ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public BigDecimal getUnclampedSpendable(User user, YearMonth month) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();
        BigDecimal goalSaved = money(contributionRepository.sumByUserAndContributedAtRange(user, start, end));
        return getMonthlyIncome(user, month).subtract(getMonthlyExpenses(user, month))
                .subtract(getReservedTotal(user, month)).subtract(goalSaved).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public BigDecimal getSpendable(User user) {
        return getDashboard(user).getSpendable();
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentMonthReservedTotal(User user) {
        return getReservedTotal(user, YearMonth.now());
    }

    public static BigDecimal money(BigDecimal value) {
        return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }
}
