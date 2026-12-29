package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paisabuddy.backend.dto.CategoryTotalResponse;
import com.paisabuddy.backend.dto.DashboardAnalyticsResponse;
import com.paisabuddy.backend.dto.MonthlyTrendResponse;
import com.paisabuddy.backend.dto.TransactionResponse;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class DashboardAnalyticsService {

    private final TransactionRepository transactionRepository;
    private final FinancialCalculationService financialCalculationService;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final TransactionService transactionService;

    public DashboardAnalyticsService(TransactionRepository transactionRepository,
                                     FinancialCalculationService financialCalculationService,
                                     BudgetService budgetService, GoalService goalService,
                                     TransactionService transactionService) {
        this.transactionRepository = transactionRepository;
        this.financialCalculationService = financialCalculationService;
        this.budgetService = budgetService;
        this.goalService = goalService;
        this.transactionService = transactionService;
    }

    @Transactional(readOnly = true)
    public DashboardAnalyticsResponse getAnalytics(User user) {
        YearMonth current = YearMonth.now();
        List<CategoryTotalResponse> categories = transactionRepository
                .sumByCategoryForUserAndTypeAndDateRange(user, Transaction.Type.DEBIT,
                        current.atDay(1), current.plusMonths(1).atDay(1)).stream()
                .map(row -> new CategoryTotalResponse((String) row[0], (BigDecimal) row[1]))
                .toList();

        List<MonthlyTrendResponse> trends = java.util.stream.IntStream.range(0, 6)
                .mapToObj(offset -> current.minusMonths(5L - offset))
                .map(month -> {
                    BigDecimal expenses = financialCalculationService.getMonthlyExpenses(user, month);
                    return new MonthlyTrendResponse(month.toString(), expenses);
                }).toList();

        List<TransactionResponse> recent = transactionService.getCurrentUserTransactions().stream()
                .limit(5).map(TransactionResponse::from).toList();

        return new DashboardAnalyticsResponse(categories, trends, goalService.getGoalSummaries(), recent,
                budgetService.getBudgets(user, current));
    }
}
