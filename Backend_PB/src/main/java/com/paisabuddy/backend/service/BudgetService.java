package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.paisabuddy.backend.dto.BudgetOverviewResponse;
import com.paisabuddy.backend.dto.BudgetRequest;
import com.paisabuddy.backend.dto.BudgetResponse;
import com.paisabuddy.backend.model.Budget;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.BudgetRepository;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final UserService userService;

    public BudgetService(BudgetRepository budgetRepository, TransactionRepository transactionRepository,
                         UserService userService) {
        this.budgetRepository = budgetRepository;
        this.transactionRepository = transactionRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(String monthValue) {
        User user = userService.getCurrentUser();
        YearMonth month = parseMonth(monthValue);
        return getBudgets(user, month);
    }

    @Transactional
    public BudgetResponse saveBudget(BudgetRequest request) {
        User user = userService.lockCurrentUser();
        YearMonth month = parseMonth(request.month());
        String label = categoryLabel(request.category());
        String key = categoryKey(label);
        java.util.Optional<Budget> existing = budgetRepository.findByUserAndMonthStartAndCategoryKey(
                user, month.atDay(1), key);
        Budget budget = existing.orElseGet(() -> new Budget(user, month.atDay(1), key, label, request.amount()));
        budget.setAmount(FinancialCalculationService.money(request.amount()));
        budget = budgetRepository.save(budget);
        return toResponse(user, budget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        User user = userService.lockCurrentUser();
        Budget budget = budgetRepository.findByIdAndUserForUpdate(id, user).orElseGet(() -> {
            if (budgetRepository.existsById(id)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete another user's budget");
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Budget was not found");
        });
        budgetRepository.delete(budget);
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(User user, YearMonth month) {
        return budgetRepository.findByUserAndMonthStartOrderByCategoryKeyAsc(user, month.atDay(1)).stream()
                .map(budget -> toResponse(user, budget)).toList();
    }

    @Transactional(readOnly = true)
    public BudgetOverviewResponse getOverview(User user, YearMonth month) {
        List<Budget> budgets = budgetRepository.findByUserAndMonthStartOrderByCategoryKeyAsc(user, month.atDay(1));
        if (budgets.isEmpty()) {
            return new BudgetOverviewResponse(zero(), sumExpenses(user, month), zero(), zero(), false, false);
        }

        Budget overall = budgets.stream().filter(b -> Budget.OVERALL_CATEGORY_KEY.equals(b.getCategoryKey()))
                .findFirst().orElse(null);
        BigDecimal allocated = overall == null
                ? budgets.stream().map(Budget::getAmount).map(FinancialCalculationService::money)
                    .reduce(zero(), BigDecimal::add)
                : FinancialCalculationService.money(overall.getAmount());
        BigDecimal spent = overall == null
                ? budgets.stream().filter(b -> !Budget.OVERALL_CATEGORY_KEY.equals(b.getCategoryKey()))
                    .map(b -> spentForCategory(user, month, b.getCategoryLabel())).reduce(zero(), BigDecimal::add)
                : sumExpenses(user, month);
        BigDecimal remaining = allocated.subtract(spent).setScale(2, RoundingMode.HALF_UP);
        BigDecimal usage = allocated.signum() == 0 ? zero()
                : spent.multiply(BigDecimal.valueOf(100)).divide(allocated, 2, RoundingMode.HALF_UP);
        return new BudgetOverviewResponse(allocated, spent, remaining, usage, true, spent.compareTo(allocated) > 0);
    }

    private BudgetResponse toResponse(User user, Budget budget) {
        BigDecimal spent = Budget.OVERALL_CATEGORY_KEY.equals(budget.getCategoryKey())
                ? sumExpenses(user, YearMonth.from(budget.getMonthStart()))
                : spentForCategory(user, YearMonth.from(budget.getMonthStart()), budget.getCategoryLabel());
        return BudgetResponse.from(budget, spent);
    }

    private BigDecimal sumExpenses(User user, YearMonth month) {
        return FinancialCalculationService.money(transactionRepository.sumByUserAndTypeAndDateRange(
                user, Transaction.Type.DEBIT, month.atDay(1), month.plusMonths(1).atDay(1)));
    }

    private BigDecimal spentForCategory(User user, YearMonth month, String category) {
        return FinancialCalculationService.money(transactionRepository.sumByUserTypeCategoryDateRange(
                user, Transaction.Type.DEBIT, category, month.atDay(1), month.plusMonths(1).atDay(1)));
    }

    private String categoryLabel(String category) {
        if (category == null || category.isBlank()) return null;
        String trimmed = category.trim();
        if (trimmed.equalsIgnoreCase(Budget.OVERALL_CATEGORY_KEY)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "That category name is reserved");
        }
        return trimmed;
    }

    private String categoryKey(String categoryLabel) {
        if (categoryLabel == null) return Budget.OVERALL_CATEGORY_KEY;
        return categoryLabel.toLowerCase(java.util.Locale.ROOT);
    }

    private YearMonth parseMonth(String value) {
        if (value == null || value.isBlank()) return YearMonth.now();
        try {
            return YearMonth.parse(value);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "month must use yyyy-MM format");
        }
    }

    private BigDecimal zero() { return FinancialCalculationService.ZERO; }
}
