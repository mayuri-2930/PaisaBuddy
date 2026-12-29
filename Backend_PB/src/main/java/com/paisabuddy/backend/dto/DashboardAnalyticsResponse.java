package com.paisabuddy.backend.dto;

import java.util.List;

public record DashboardAnalyticsResponse(List<CategoryTotalResponse> categoryExpenses,
                                        List<MonthlyTrendResponse> monthlyTrends,
                                        List<GoalResponse> goalProgress,
                                        List<TransactionResponse> recentTransactions,
                                        List<BudgetResponse> budgets) {}
