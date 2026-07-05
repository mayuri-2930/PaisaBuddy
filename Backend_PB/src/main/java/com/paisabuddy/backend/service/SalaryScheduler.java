package com.paisabuddy.backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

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

    @Scheduled(cron = "0 5 0 1 * *")
    public void creditMonthlySalaries() {
        List<User> users = userRepository.findAll();
        LocalDate today = LocalDate.now();

        for (User user : users) {
            if (user.getMonthlyIncome() == null || user.getMonthlyIncome() <= 0) continue;

            Transaction salaryCredit = new Transaction();
            salaryCredit.setAmount(user.getMonthlyIncome());
            salaryCredit.setCategory("Salary");
            salaryCredit.setDescription("Monthly salary credited");
            salaryCredit.setType(Transaction.Type.CREDIT);
            salaryCredit.setDate(today);
            salaryCredit.setUser(user);
            transactionRepository.save(salaryCredit);

            reservedService.promoteDueThisMonthToPending(user);
        }
    }
}
