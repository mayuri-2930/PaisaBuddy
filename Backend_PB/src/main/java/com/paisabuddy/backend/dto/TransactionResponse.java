package com.paisabuddy.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.paisabuddy.backend.model.Transaction;

public record TransactionResponse(Long id, BigDecimal amount, String category, String description,
                                  LocalDate date, Transaction.Type type, LocalDateTime createdAt) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getAmount(), transaction.getCategory(),
                transaction.getDescription(), transaction.getDate(), transaction.getType(), transaction.getCreatedAt());
    }
}
