package com.paisabuddy.backend.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "budgets", uniqueConstraints = @UniqueConstraint(name = "uk_budgets_user_month_category",
        columnNames = {"user_id", "month_start", "category_key"}))
public class Budget {

    public static final String OVERALL_CATEGORY_KEY = "__OVERALL__";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "month_start", nullable = false)
    private LocalDate monthStart;

    @Column(name = "category_key", nullable = false, length = 100)
    private String categoryKey;

    @Column(name = "category_label", length = 100)
    private String categoryLabel;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Budget() {}

    public Budget(User user, LocalDate monthStart, String categoryKey, String categoryLabel, BigDecimal amount) {
        this.user = user;
        this.monthStart = monthStart;
        this.categoryKey = categoryKey;
        this.categoryLabel = categoryLabel;
        this.amount = amount;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public LocalDate getMonthStart() { return monthStart; }
    public String getCategoryKey() { return categoryKey; }
    public String getCategoryLabel() { return categoryLabel; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setMonthStart(LocalDate monthStart) { this.monthStart = monthStart; }
    public void setCategoryKey(String categoryKey) { this.categoryKey = categoryKey; }
    public void setCategoryLabel(String categoryLabel) { this.categoryLabel = categoryLabel; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
