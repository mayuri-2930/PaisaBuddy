package com.paisabuddy.backend.controller;

import java.util.List;

import com.paisabuddy.backend.dto.BudgetRequest;
import com.paisabuddy.backend.dto.BudgetResponse;
import com.paisabuddy.backend.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) { this.budgetService = budgetService; }

    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getBudgets(@RequestParam(required = false) String month) {
        return ResponseEntity.ok(budgetService.getBudgets(month));
    }

    /** Idempotent upsert keyed by the authenticated user, month and category (blank category means overall). */
    @PutMapping
    public ResponseEntity<BudgetResponse> saveBudget(@Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(budgetService.saveBudget(request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBudget(@PathVariable Long id) {
        budgetService.deleteBudget(id);
        return ResponseEntity.noContent().build();
    }
}
