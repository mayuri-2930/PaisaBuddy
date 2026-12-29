package com.paisabuddy.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.paisabuddy.backend.model.Budget;

public record BudgetResponse(Long id, String month, String category, BigDecimal amount, BigDecimal spent,
                            BigDecimal remaining, BigDecimal usagePercent, boolean overspent,
                            LocalDateTime updatedAt) {
    public static BudgetResponse from(Budget budget, BigDecimal spent) {
        BigDecimal amount = FinancialMoney.money(budget.getAmount());
        BigDecimal spentAmount = FinancialMoney.money(spent);
        BigDecimal remaining = amount.subtract(spentAmount).setScale(2);
        BigDecimal percent = amount.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                : spentAmount.multiply(BigDecimal.valueOf(100)).divide(amount, 2, java.math.RoundingMode.HALF_UP);
        String category = Budget.OVERALL_CATEGORY_KEY.equals(budget.getCategoryKey()) ? null : budget.getCategoryLabel();
        return new BudgetResponse(budget.getId(), budget.getMonthStart().toString().substring(0, 7), category,
                amount, spentAmount, remaining, percent, spentAmount.compareTo(amount) > 0, budget.getUpdatedAt());
    }

    private static final class FinancialMoney {
        private static BigDecimal money(BigDecimal value) {
            return value == null ? new BigDecimal("0.00") : value.setScale(2, java.math.RoundingMode.HALF_UP);
        }
    }
}
