package com.paisabuddy.backend.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.TransactionRepository;
import com.paisabuddy.backend.repository.UserRepository;

@Service
public class SalaryScheduler {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final ReservedService reservedService;

    public SalaryScheduler(UserRepository userRepository,
                           TransactionRepository transactionRepository,
                           ReservedService reservedService) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.reservedService = reservedService;
    }

    @Transactional
    @Scheduled(cron = "0 5 0 1 * *")
    public void creditMonthlySalaries() {
        LocalDate today = LocalDate.now();
        String period = YearMonth.from(today).toString();
        List<Long> userIds = userRepository.findAll().stream().map(User::getId).toList();
        for (Long userId : userIds) {
            User user = userRepository.findByIdForUpdate(userId).orElse(null);
            if (user == null) continue;
            if (user.getMonthlyIncome() != null && user.getMonthlyIncome().signum() > 0) {
                String sourceKey = "MONTHLY_SALARY:" + user.getId() + ":" + period;
                if (!transactionRepository.existsBySourceKey(sourceKey)) {
                    Transaction salaryCredit = new Transaction(user.getMonthlyIncome(), "Salary",
                            "Monthly salary credited", today, Transaction.Type.CREDIT, user);
                    salaryCredit.setSourceKey(sourceKey);
                    transactionRepository.save(salaryCredit);
                }
            }
            reservedService.promoteDueThisMonthToPending(user);
        }
    }
}
