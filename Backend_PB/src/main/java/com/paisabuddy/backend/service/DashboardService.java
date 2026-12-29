package com.paisabuddy.backend.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import com.paisabuddy.backend.dto.DashboardResponse;
import com.paisabuddy.backend.model.User;
import java.time.YearMonth;

@Service
public class DashboardService {

    private final FinancialCalculationService financialCalculationService;
    private final BudgetService budgetService;

    public DashboardService(FinancialCalculationService financialCalculationService, BudgetService budgetService) {
        this.financialCalculationService = financialCalculationService;
        this.budgetService = budgetService;
    }

    public DashboardResponse getDashboard(User user) {
        DashboardResponse response = financialCalculationService.getDashboard(user);
        response.setBudgetOverview(budgetService.getOverview(user, YearMonth.now()));
        return response;
    }

    public BigDecimal getSpendable(User user) {
        return financialCalculationService.getSpendable(user);
    }
}
