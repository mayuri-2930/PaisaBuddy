package com.paisabuddy.backend.controller;

import java.util.List;
import java.time.LocalDate;

import com.paisabuddy.backend.dto.CreditRequest;
import com.paisabuddy.backend.dto.TransactionRequest;
import com.paisabuddy.backend.dto.TransactionResponse;
import com.paisabuddy.backend.dto.TransactionUpdateRequest;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transaction")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> addExpense(@Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransactionResponse.from(transactionService.addExpense(request)));
    }

    @PostMapping("/credit")
    public ResponseEntity<TransactionResponse> addCredit(@Valid @RequestBody CreditRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TransactionResponse.from(transactionService.addCredit(request)));
    }

    @GetMapping
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @RequestParam(required = false) Transaction.Type type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(transactionService.searchCurrentUserTransactions(type, category, from, to, search).stream()
                .map(TransactionResponse::from).toList());
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody TransactionUpdateRequest request) {
        return ResponseEntity.ok(TransactionResponse.from(transactionService.updateTransaction(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        transactionService.deleteTransaction(id);
        return ResponseEntity.noContent().build();
    }
}
