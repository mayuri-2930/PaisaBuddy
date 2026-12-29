package com.paisabuddy.backend.dto;

import java.math.BigDecimal;

public record BudgetOverviewResponse(BigDecimal allocated, BigDecimal spent, BigDecimal remaining,
                                    BigDecimal usagePercent, boolean hasBudget, boolean overspent) {}
