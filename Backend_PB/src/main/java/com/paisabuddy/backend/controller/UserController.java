package com.paisabuddy.backend.controller;

import java.math.BigDecimal;

import com.paisabuddy.backend.dto.CreditRequest;
import com.paisabuddy.backend.dto.ProfileUpdateRequest;
import com.paisabuddy.backend.dto.TransactionResponse;
import com.paisabuddy.backend.dto.UserResponse;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.service.TransactionService;
import com.paisabuddy.backend.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

@Validated
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final TransactionService transactionService;

    public UserController(UserService userService, TransactionService transactionService) {
        this.userService = userService;
        this.transactionService = transactionService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser() {
        return UserResponse.from(userService.getCurrentUser());
    }

    /** Kept for compatibility; the authenticated user must own the supplied ID. */
    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Long id) {
        return UserResponse.from(userService.requireCurrentUserId(id));
    }

    @PutMapping("/me")
    @Transactional
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        User user = userService.lockCurrentUser();
        BigDecimal previous = user.getMonthlyIncome() == null ? BigDecimal.ZERO : user.getMonthlyIncome();
        BigDecimal delta = request.monthlyIncome().subtract(previous);
        User updated = userService.updateProfile(user, request.name(), request.monthlyIncome());
        if (delta.signum() > 0) {
            transactionService.addSystemCredit(updated, delta, "Salary", "Salary increment", null);
        }
        return UserResponse.from(updated);
    }

    @PutMapping("/me/income")
    @Transactional
    public UserResponse updateCurrentIncome(@Valid @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2)
                                             @RequestBody BigDecimal income) {
        return UserResponse.from(updateIncomeForCurrentUser(income));
    }

    /** Kept for compatibility; the supplied ID is checked against authenticated identity. */
    @PutMapping("/{id}/income")
    @Transactional
    public UserResponse updateIncome(@PathVariable Long id,
                                     @Valid @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2)
                                     @RequestBody BigDecimal income) {
        userService.requireCurrentUserId(id);
        return UserResponse.from(updateIncomeForCurrentUser(income));
    }

    @PostMapping("/credit")
    public TransactionResponse addCredit(@Valid @RequestBody CreditRequest request) {
        return TransactionResponse.from(transactionService.addCredit(request));
    }

    private User updateIncomeForCurrentUser(BigDecimal income) {
        User user = userService.lockCurrentUser();
        BigDecimal previous = user.getMonthlyIncome() == null ? BigDecimal.ZERO : user.getMonthlyIncome();
        BigDecimal delta = income.subtract(previous);
        User updated = userService.updateIncome(user, income);
        if (delta.signum() > 0) {
            transactionService.addSystemCredit(updated, delta, "Salary", "Salary increment", "SALARY_UPDATE:" + updated.getId() + ":" + java.time.YearMonth.now());
        }
        return updated;
    }
}
