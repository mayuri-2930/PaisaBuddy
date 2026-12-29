package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.time.YearMonth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.paisabuddy.backend.dto.CreditRequest;
import com.paisabuddy.backend.dto.TransactionRequest;
import com.paisabuddy.backend.dto.TransactionUpdateRequest;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserService userService;
    private final FinancialCalculationService financialCalculationService;

    public TransactionService(TransactionRepository transactionRepository,
                              UserService userService,
                              FinancialCalculationService financialCalculationService) {
        this.transactionRepository = transactionRepository;
        this.userService = userService;
        this.financialCalculationService = financialCalculationService;
    }

    @Transactional
    public Transaction addExpense(TransactionRequest request) {
        User user = userService.lockCurrentUser();
        BigDecimal amount = FinancialCalculationService.money(request.amount());
        BigDecimal spendable = financialCalculationService.getSpendable(user);
        if (amount.compareTo(spendable) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Expense exceeds your available spendable balance");
        }
        Transaction transaction = new Transaction(amount, request.category().trim(), request.description().trim(),
                request.date() == null ? LocalDate.now() : request.date(), Transaction.Type.DEBIT, user);
        return transactionRepository.save(transaction);
    }

    @Transactional
    public Transaction addCredit(CreditRequest request) {
        User user = userService.lockCurrentUser();
        String category = request.category() == null || request.category().isBlank() ? "Credit" : request.category().trim();
        String description = request.description() == null || request.description().isBlank()
                ? category : request.description().trim();
        Transaction transaction = new Transaction(FinancialCalculationService.money(request.amount()), category,
                description, request.date() == null ? LocalDate.now() : request.date(), Transaction.Type.CREDIT, user);
        return transactionRepository.save(transaction);
    }

    @Transactional
    public Transaction updateTransaction(Long id, TransactionUpdateRequest request) {
        User user = userService.lockCurrentUser();
        Transaction transaction = findOwnedForUpdate(id, user);
        ensureUserManaged(transaction);

        BigDecimal amount = FinancialCalculationService.money(request.amount());
        if (transaction.getType() == Transaction.Type.DEBIT) {
            BigDecimal currentRawSpendable = financialCalculationService.getUnclampedSpendable(user, YearMonth.now());
            BigDecimal projectedSpendable = currentRawSpendable;
            if (isCurrentMonth(transaction.getDate())) projectedSpendable = projectedSpendable.add(transaction.getAmount());
            if (isCurrentMonth(request.date())) projectedSpendable = projectedSpendable.subtract(amount);
            if (projectedSpendable.compareTo(currentRawSpendable.min(BigDecimal.ZERO)) < 0) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,
                        "Updated expense exceeds your available spendable balance");
            }
        }

        transaction.setAmount(amount);
        transaction.setCategory(request.category().trim());
        transaction.setDescription(request.description().trim());
        transaction.setDate(request.date());
        return transactionRepository.save(transaction);
    }

    @Transactional
    public void deleteTransaction(Long id) {
        User user = userService.lockCurrentUser();
        Transaction transaction = findOwnedForUpdate(id, user);
        ensureUserManaged(transaction);
        transactionRepository.delete(transaction);
    }

    @Transactional
    public Transaction addSystemCredit(User user, BigDecimal amount, String category, String description, String sourceKey) {
        if (sourceKey != null) {
            return transactionRepository.findBySourceKey(sourceKey).orElseGet(() ->
                    saveSystemCredit(user, amount, category, description, sourceKey));
        }
        return saveSystemCredit(user, amount, category, description, null);
    }

    private Transaction saveSystemCredit(User user, BigDecimal amount, String category, String description,
                                         String sourceKey) {
        Transaction transaction = new Transaction(FinancialCalculationService.money(amount), category, description,
                LocalDate.now(), Transaction.Type.CREDIT, user);
        transaction.setSourceKey(sourceKey);
        return transactionRepository.save(transaction);
    }

    @Transactional(readOnly = true)
    public List<Transaction> getCurrentUserTransactions() {
        return transactionRepository.findByUserOrderByDateDescCreatedAtDesc(userService.getCurrentUser());
    }

    @Transactional(readOnly = true)
    public List<Transaction> searchCurrentUserTransactions(Transaction.Type type, String category,
                                                            LocalDate from, LocalDate to, String search) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "from date must be on or before to date");
        }
        return transactionRepository.searchByUser(userService.getCurrentUser(), type,
                blankToNull(category), from, to, blankToNull(search));
    }

    private Transaction findOwnedForUpdate(Long id, User user) {
        return transactionRepository.findByIdAndUserForUpdate(id, user).orElseGet(() -> {
            if (transactionRepository.existsById(id)) {
                throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,
                        "You cannot access another user's transaction");
            }
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Transaction was not found");
        });
    }

    private void ensureUserManaged(Transaction transaction) {
        boolean protectedSalary = transaction.getType() == Transaction.Type.CREDIT
                && "salary".equalsIgnoreCase(transaction.getCategory());
        if (transaction.getSourceKey() != null || protectedSalary) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,
                    "System-generated salary and reserved-payment history cannot be edited or deleted here");
        }
    }

    private boolean isCurrentMonth(LocalDate date) {
        return date != null && YearMonth.from(date).equals(YearMonth.now());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
