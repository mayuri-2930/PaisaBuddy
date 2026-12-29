package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.paisabuddy.backend.dto.GoalContributionResponse;
import com.paisabuddy.backend.dto.GoalRequest;
import com.paisabuddy.backend.dto.GoalResponse;
import com.paisabuddy.backend.model.Goal;
import com.paisabuddy.backend.model.GoalContribution;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.GoalContributionRepository;
import com.paisabuddy.backend.repository.GoalRepository;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final GoalContributionRepository contributionRepository;
    private final UserService userService;
    private final FinancialCalculationService financialCalculationService;

    public GoalService(GoalRepository goalRepository,
                       GoalContributionRepository contributionRepository,
                       UserService userService,
                       FinancialCalculationService financialCalculationService) {
        this.goalRepository = goalRepository;
        this.contributionRepository = contributionRepository;
        this.userService = userService;
        this.financialCalculationService = financialCalculationService;
    }

    @Transactional
    public GoalResponse createGoal(GoalRequest request) {
        User user = userService.getCurrentUser();
        Goal goal = new Goal();
        goal.setTitle(request.getTitle().trim());
        goal.setDescription(request.getDescription() == null || request.getDescription().isBlank()
                ? null : request.getDescription().trim());
        goal.setTargetAmount(FinancialCalculationService.money(request.getTargetAmount()));
        goal.setTargetDate(request.getTargetDate());
        goal.setUser(user);
        return toGoalResponse(goalRepository.save(goal));
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> getGoalSummaries() {
        User user = userService.getCurrentUser();
        return goalRepository.findByUser(user).stream().map(this::toGoalResponse).toList();
    }

    @Transactional
    public GoalResponse contributeAndSummarize(Long goalId, BigDecimal requestedAmount) {
        if (requestedAmount == null || requestedAmount.signum() <= 0
                || requestedAmount.scale() > 2 || requestedAmount.precision() > 19) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contribution must be a positive amount with at most two decimal places");
        }

        User user = userService.lockCurrentUser();
        Goal goal = goalRepository.findByIdAndUserForUpdate(goalId, user).orElseGet(() -> {
            if (goalRepository.existsById(goalId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot contribute to another user's goal");
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Savings goal was not found");
        });

        BigDecimal amount = FinancialCalculationService.money(requestedAmount);
        BigDecimal spendable = financialCalculationService.getSpendable(user);
        if (amount.compareTo(spendable) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contribution exceeds your available spendable balance");
        }

        contributionRepository.save(new GoalContribution(amount, goal));
        return toGoalResponse(goal);
    }

    private GoalResponse toGoalResponse(Goal goal) {
        BigDecimal targetAmount = FinancialCalculationService.money(goal.getTargetAmount());
        BigDecimal totalSaved = FinancialCalculationService.money(contributionRepository.sumByGoal(goal));
        BigDecimal remainingAmount = targetAmount.subtract(totalSaved).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        YearMonth currentMonth = YearMonth.now();
        YearMonth targetMonth = YearMonth.from(goal.getTargetDate());
        long months = Math.max(1, ChronoUnit.MONTHS.between(currentMonth, targetMonth) + 1);
        BigDecimal monthlySuggestion = remainingAmount.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                : remainingAmount.divide(BigDecimal.valueOf(months), 2, RoundingMode.CEILING);
        BigDecimal monthlyCapacity = financialCalculationService.getMonthlySavingsCapacity(goal.getUser());
        boolean feasible = monthlySuggestion.compareTo(monthlyCapacity) <= 0;
        double progressPercent = targetAmount.signum() > 0
                ? totalSaved.multiply(BigDecimal.valueOf(100)).divide(targetAmount, 2, RoundingMode.HALF_UP)
                    .min(BigDecimal.valueOf(100)).doubleValue()
                : 0.0;
        List<GoalContributionResponse> contributions = contributionRepository
                .findByGoalOrderByContributedAtDesc(goal).stream()
                .map(c -> new GoalContributionResponse(c.getId(), c.getAmount(), c.getContributedAt()))
                .toList();

        return new GoalResponse(goal.getId(), goal.getTitle(), goal.getTargetAmount(), goal.getDescription(),
                goal.getTargetDate(), goal.getCreatedAt(), totalSaved, remainingAmount, progressPercent,
                monthlySuggestion, feasible, contributions);
    }
}
