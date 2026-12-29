package com.paisabuddy.backend.dto;

import java.time.LocalDateTime;
import java.math.BigDecimal;

public class GoalContributionResponse {

    private Long id;
    private BigDecimal amount;
    private LocalDateTime contributedAt;

    public GoalContributionResponse(Long id, BigDecimal amount, LocalDateTime contributedAt) {
        this.id = id;
        this.amount = amount;
        this.contributedAt = contributedAt;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getContributedAt() {
        return contributedAt;
    }
}
