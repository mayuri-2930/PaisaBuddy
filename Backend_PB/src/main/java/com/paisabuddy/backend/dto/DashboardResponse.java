package com.paisabuddy.backend.dto;

import java.math.BigDecimal;

public class DashboardResponse {

    private BigDecimal totalBalance;
    private BigDecimal totalSpent;
    private BigDecimal totalReserved;
    private BigDecimal goalSaved;
    private BigDecimal spendable;
    private Long activeGoals;
    private BigDecimal monthlyIncome;
    private BigDecimal availableBalance;
    private BigDecimal monthlySavings;
    private BigDecimal savingsRatePercent;
    private BigDecimal budgetAllocated = BigDecimal.ZERO.setScale(2);
    private BigDecimal budgetSpent = BigDecimal.ZERO.setScale(2);
    private BigDecimal budgetRemaining = BigDecimal.ZERO.setScale(2);
    private BigDecimal budgetUsagePercent = BigDecimal.ZERO.setScale(2);
    private boolean hasBudget;
    private boolean budgetOverspent;

    public DashboardResponse(BigDecimal totalBalance,
                             BigDecimal totalSpent,
                             BigDecimal totalReserved,
                             BigDecimal goalSaved,
                             BigDecimal spendable,
                             Long activeGoals) {
        this.totalBalance = totalBalance;
        this.totalSpent = totalSpent;
        this.totalReserved = totalReserved;
        this.goalSaved = goalSaved;
        this.spendable = spendable;
        this.activeGoals = activeGoals;
        this.monthlyIncome = totalBalance;
        this.availableBalance = totalBalance.subtract(totalSpent);
        this.monthlySavings = this.availableBalance.subtract(totalReserved);
        this.savingsRatePercent = totalBalance.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                : monthlySavings.multiply(BigDecimal.valueOf(100)).divide(totalBalance, 2, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getTotalBalance() { return totalBalance; }
    public BigDecimal getTotalSpent() { return totalSpent; }
    public BigDecimal getTotalReserved() { return totalReserved; }
    public BigDecimal getGoalSaved() { return goalSaved; }
    public BigDecimal getSpendable() { return spendable; }
    public Long getActiveGoals() { return activeGoals; }
    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
    public BigDecimal getAvailableBalance() { return availableBalance; }
    public BigDecimal getMonthlySavings() { return monthlySavings; }
    public BigDecimal getSavingsRatePercent() { return savingsRatePercent; }
    public BigDecimal getBudgetAllocated() { return budgetAllocated; }
    public BigDecimal getBudgetSpent() { return budgetSpent; }
    public BigDecimal getBudgetRemaining() { return budgetRemaining; }
    public BigDecimal getBudgetUsagePercent() { return budgetUsagePercent; }
    public boolean isHasBudget() { return hasBudget; }
    public boolean isBudgetOverspent() { return budgetOverspent; }

    public void setMonthlyIncome(BigDecimal value) { monthlyIncome = value; }
    public void setAvailableBalance(BigDecimal value) { availableBalance = value; }
    public void setMonthlySavings(BigDecimal value) { monthlySavings = value; }
    public void setSavingsRatePercent(BigDecimal value) { savingsRatePercent = value; }
    public void setBudgetOverview(BudgetOverviewResponse overview) {
        budgetAllocated = overview.allocated();
        budgetSpent = overview.spent();
        budgetRemaining = overview.remaining();
        budgetUsagePercent = overview.usagePercent();
        hasBudget = overview.hasBudget();
        budgetOverspent = overview.overspent();
    }
}
