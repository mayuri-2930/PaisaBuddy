package com.paisabuddy.backend.model;

import java.math.BigDecimal;

/**
 * Legacy response class retained for source compatibility. The active API uses
 * the DTO in the dto package; monetary values use BigDecimal in both shapes.
 */
public class DashboardResponse {

    private BigDecimal totalSpent;
    private BigDecimal totalReserved;
    private BigDecimal remainingBalance;
    private BigDecimal monthlyIncome;

    public DashboardResponse(BigDecimal totalSpent, BigDecimal totalReserved,
                             BigDecimal remainingBalance, BigDecimal monthlyIncome) {
        this.totalSpent = totalSpent;
        this.totalReserved = totalReserved;
        this.remainingBalance = remainingBalance;
        this.monthlyIncome = monthlyIncome;
    }

    public BigDecimal getTotalSpent() { return totalSpent; }
    public BigDecimal getTotalReserved() { return totalReserved; }
    public BigDecimal getRemainingBalance() { return remainingBalance; }
    public BigDecimal getMonthlyIncome() { return monthlyIncome; }
}
