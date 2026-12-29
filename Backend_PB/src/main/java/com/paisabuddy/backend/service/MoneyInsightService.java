package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paisabuddy.backend.dto.BudgetResponse;
import com.paisabuddy.backend.dto.FinancialInsightResponse;
import com.paisabuddy.backend.dto.GoalResponse;
import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.ReservedRepository;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class MoneyInsightService {

    private static final BigDecimal LOW_SAVINGS_RATE = BigDecimal.TEN;
    private static final BigDecimal SPENDING_SPIKE_FACTOR = new BigDecimal("1.50");
    private final FinancialCalculationService financialCalculationService;
    private final TransactionRepository transactionRepository;
    private final ReservedRepository reservedRepository;
    private final BudgetService budgetService;
    private final GoalService goalService;

    public MoneyInsightService(FinancialCalculationService financialCalculationService,
                               TransactionRepository transactionRepository,
                               ReservedRepository reservedRepository, BudgetService budgetService,
                               GoalService goalService) {
        this.financialCalculationService = financialCalculationService;
        this.transactionRepository = transactionRepository;
        this.reservedRepository = reservedRepository;
        this.budgetService = budgetService;
        this.goalService = goalService;
    }

    @Transactional(readOnly = true)
    public List<FinancialInsightResponse> getInsights(User user) {
        YearMonth month = YearMonth.now();
        var dashboard = financialCalculationService.getDashboard(user, month);
        List<FinancialInsightResponse> insights = new ArrayList<>();

        for (BudgetResponse budget : budgetService.getBudgets(user, month)) {
            if (budget.overspent()) {
                String label = budget.category() == null ? "overall" : budget.category();
                insights.add(new FinancialInsightResponse("BUDGET_OVERSPENT", "WARNING",
                        "Budget exceeded", "Your " + label + " budget is over by ₹"
                        + budget.spent().subtract(budget.amount()).setScale(2).toPlainString() + "."));
            }
        }

        if (dashboard.getMonthlyIncome().signum() > 0
                && dashboard.getSavingsRatePercent().compareTo(LOW_SAVINGS_RATE) < 0) {
            insights.add(new FinancialInsightResponse("LOW_SAVINGS_RATE", "INFO", "Savings rate is low",
                    "Your estimated monthly surplus is below 10% of monthly income. Review spending and commitments."));
        }

        List<Object[]> currentCategories = transactionRepository.sumByCategoryForUserAndTypeAndDateRange(
                user, Transaction.Type.DEBIT, month.atDay(1), month.plusMonths(1).atDay(1));
        for (Object[] row : currentCategories) {
            String category = (String) row[0];
            BigDecimal current = (BigDecimal) row[1];
            BigDecimal previous = transactionRepository.sumByUserTypeCategoryDateRange(user, Transaction.Type.DEBIT,
                    category, month.minusMonths(1).atDay(1), month.atDay(1));
            if (previous != null && previous.signum() > 0
                    && current.compareTo(previous.multiply(SPENDING_SPIKE_FACTOR)) >= 0) {
                insights.add(new FinancialInsightResponse("CATEGORY_SPENDING_INCREASE", "NOTICE",
                        "Spending increased in " + category,
                        "Spending in this category is at least 50% higher than last month."));
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate nextWeek = today.plusDays(7);
        List<Reserved> upcoming = reservedRepository.findByUserOrderByDueDateAscIdAsc(user).stream()
                .filter(item -> item.getStatus() != Reserved.Status.PAID)
                .filter(item -> item.getDueDate() != null && !item.getDueDate().isBefore(today)
                        && !item.getDueDate().isAfter(nextWeek))
                .toList();
        if (!upcoming.isEmpty()) {
            BigDecimal total = upcoming.stream().map(Reserved::getAmount)
                    .map(FinancialCalculationService::money).reduce(FinancialCalculationService.ZERO, BigDecimal::add);
            insights.add(new FinancialInsightResponse("UPCOMING_RESERVED_PAYMENTS", "NOTICE",
                    "Payments due this week", upcoming.size() + " unpaid payment(s) totaling ₹"
                    + total.toPlainString() + " are due in the next 7 days."));
        }

        for (GoalResponse goal : goalService.getGoalSummaries()) {
            if (goal.getProgressPercent() != null && goal.getProgressPercent() >= 75.0
                    && goal.getProgressPercent() < 100.0) {
                insights.add(new FinancialInsightResponse("GOAL_NEAR_TARGET", "POSITIVE",
                        goal.getTitle() + " is close", "You have reached "
                        + BigDecimal.valueOf(goal.getProgressPercent()).setScale(0, java.math.RoundingMode.HALF_UP)
                            .toPlainString() + "% of this savings goal."));
            }
        }
        return insights;
    }
}
