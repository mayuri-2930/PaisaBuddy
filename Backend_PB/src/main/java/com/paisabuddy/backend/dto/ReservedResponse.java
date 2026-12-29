package com.paisabuddy.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.paisabuddy.backend.model.Reserved;

public record ReservedResponse(Long id, String title, BigDecimal amount, LocalDate dueDate, LocalDate paidDate,
                              LocalDate paymentDate, Reserved.Status status, Reserved.Frequency frequency,
                              LocalDate startDate, LocalDate endDate, Long parentId, Long paymentTransactionId) {
    public static ReservedResponse from(Reserved reserved) {
        Long paymentId = reserved.getPaymentTransaction() == null ? null : reserved.getPaymentTransaction().getId();
        return new ReservedResponse(reserved.getId(), reserved.getTitle(), reserved.getAmount(), reserved.getDueDate(),
                reserved.getPaidDate(), reserved.getPaymentDate(), reserved.getStatus(), reserved.getFrequency(),
                reserved.getStartDate(), reserved.getEndDate(), reserved.getParentId(), paymentId);
    }
}
