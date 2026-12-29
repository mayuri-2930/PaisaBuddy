package com.paisabuddy.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.paisabuddy.backend.model.Reserved;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservedRequest(
        @NotBlank @Size(max = 160) String title,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        LocalDate dueDate,
        LocalDate paymentDate,
        Reserved.Frequency frequency,
        LocalDate startDate,
        LocalDate endDate) {
}
