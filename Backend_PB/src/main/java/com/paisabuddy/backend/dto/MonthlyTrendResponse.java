package com.paisabuddy.backend.dto;

import java.math.BigDecimal;

public record MonthlyTrendResponse(String month, BigDecimal expenses) {}
