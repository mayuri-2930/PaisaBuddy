package com.paisabuddy.backend.dto;

import java.math.BigDecimal;

import com.paisabuddy.backend.model.User;

public record UserResponse(Long id, String name, String email, BigDecimal monthlyIncome) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getMonthlyIncome());
    }
}
