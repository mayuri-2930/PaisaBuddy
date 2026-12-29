package com.paisabuddy.backend.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.math.BigDecimal;

public class GoalResponse {

    private Long id;
    private String title;
    private String description;
    private BigDecimal targetAmount;
    private LocalDate targetDate;
    private LocalDateTime createdAt;
    private BigDecimal totalSaved;
    private BigDecimal remainingAmount;
    private Double progressPercent;
    private BigDecimal monthlyContributionSuggestion;
    private boolean feasible;
    private List<GoalContributionResponse> contributions;

    public GoalResponse(Long id,
                        String title,
                        BigDecimal targetAmount,
                        String description,
                        LocalDate targetDate,
                        LocalDateTime createdAt,
                        BigDecimal totalSaved,
                        BigDecimal remainingAmount,
                        Double progressPercent,
                        BigDecimal monthlyContributionSuggestion,
                        boolean feasible,
                        List<GoalContributionResponse> contributions) {
        this.id = id;
        this.title = title;
        this.targetAmount = targetAmount;
        this.description = description;
        this.targetDate = targetDate;
        this.createdAt = createdAt;
        this.totalSaved = totalSaved;
        this.remainingAmount = remainingAmount;
        this.progressPercent = progressPercent;
        this.monthlyContributionSuggestion = monthlyContributionSuggestion;
        this.feasible = feasible;
        this.contributions = contributions;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() { return description; }

    public BigDecimal getTargetAmount() {
        return targetAmount;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getTotalSaved() {
        return totalSaved;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    public Double getProgressPercent() {
        return progressPercent;
    }

    public BigDecimal getMonthlyContributionSuggestion() { return monthlyContributionSuggestion; }

    public boolean isFeasible() { return feasible; }

    public List<GoalContributionResponse> getContributions() {
        return contributions;
    }
}
