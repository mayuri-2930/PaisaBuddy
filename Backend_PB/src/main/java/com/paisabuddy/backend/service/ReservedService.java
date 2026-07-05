package com.paisabuddy.backend.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.GoalContributionRepository;
import com.paisabuddy.backend.repository.ReservedRepository;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class ReservedService {

    private final ReservedRepository reservedRepository;
    private final TransactionRepository transactionRepository;
    private final UserService userService;
    private final GoalContributionRepository contributionRepo;

    public ReservedService(ReservedRepository reservedRepository,
                           TransactionRepository transactionRepository,
                           UserService userService,
                           GoalContributionRepository contributionRepo) {
        this.reservedRepository = reservedRepository;
        this.transactionRepository = transactionRepository;
        this.userService = userService;
        this.contributionRepo = contributionRepo;
    }

    /**
     * Checks whether a proposed reserved amount fits in the current month's
     * spendable balance. Computed locally (NOT via DashboardService) to avoid
     * a circular bean dependency — DashboardService already depends on
     * ReservedService, so ReservedService cannot depend back on DashboardService.
     */
    public boolean fitsCurrentMonthSpendable(Long userId, Double amount) {
        User user = userService.getUserById(userId);
        LocalDate today = LocalDate.now();

        double monthlySalary = user.getMonthlyIncome() != null ? user.getMonthlyIncome() : 0;

        double extraCredits = transactionRepository
                .findCreditsByUserAndMonth(user, today.getYear(), today.getMonthValue())
                .stream()
                .filter(t -> !"Salary".equals(t.getCategory()))
                .mapToDouble(Transaction::getAmount).sum();

        double totalBalance = monthlySalary + extraCredits;

        double totalSpent = transactionRepository
                .findDebitsByUserAndMonth(user, today.getYear(), today.getMonthValue())
                .stream().mapToDouble(Transaction::getAmount).sum();

        double totalReserved = getCurrentMonthReservedTotal(user);

        double goalSaved = contributionRepo.findAll().stream()
                .filter(c -> c.getGoal().getUser().getId().equals(user.getId()))
                .filter(c -> c.getContributedAt() != null
                        && c.getContributedAt().getYear() == today.getYear()
                        && c.getContributedAt().getMonthValue() == today.getMonthValue())
                .mapToDouble(c -> c.getAmount()).sum();

        double spendable = Math.max(totalBalance - totalSpent - totalReserved - goalSaved, 0);
        return amount <= spendable;
    }

    @Transactional
    public List<Reserved> addReserved(Long userId, Reserved reserved, boolean deferToNextMonth) {
        User user = userService.getUserById(userId);
        reserved.setUser(user);
        LocalDate today = LocalDate.now();

        if (reserved.getFrequency() == null || reserved.getFrequency() == Reserved.Frequency.ONE_TIME) {
            reserved.setFrequency(Reserved.Frequency.ONE_TIME);

            LocalDate due = reserved.getDueDate() != null ? reserved.getDueDate()
                    : (reserved.getPaymentDate() != null ? reserved.getPaymentDate() : today);

            if (deferToNextMonth) due = due.plusMonths(1);
            reserved.setDueDate(due);

            boolean dueThisMonth = isCurrentMonth(due, today);
            reserved.setStatus(dueThisMonth && !deferToNextMonth ? Reserved.Status.PENDING : Reserved.Status.UPCOMING);

            return List.of(reservedRepository.save(reserved));
        }

        LocalDate start = reserved.getStartDate() != null ? reserved.getStartDate() : today;
        if (deferToNextMonth) start = start.plusMonths(1);

        LocalDate end = reserved.getEndDate() != null ? reserved.getEndDate()
                : today.withDayOfYear(today.lengthOfYear());

        int preferredDay = (reserved.getPaymentDate() != null)
                ? reserved.getPaymentDate().getDayOfMonth() : start.getDayOfMonth();

        List<LocalDate> dueDates = buildDueDates(reserved.getFrequency(), start, end, preferredDay);
        if (dueDates.isEmpty()) return List.of();

        Reserved parent = buildInstance(reserved, user, dueDates.get(0), today, null, deferToNextMonth);
        parent = reservedRepository.save(parent);
        Long parentId = parent.getId();

        List<Reserved> all = new ArrayList<>();
        all.add(parent);
        for (int i = 1; i < dueDates.size(); i++) {
            all.add(reservedRepository.save(buildInstance(reserved, user, dueDates.get(i), today, parentId, false)));
        }
        return all;
    }

    public List<Reserved> getReserved(Long userId) {
        return reservedRepository.findByUser(userService.getUserById(userId));
    }

    public double getCurrentMonthReservedTotal(User user) {
        LocalDate today = LocalDate.now();
        return reservedRepository.findCurrentMonthPending(user, today.getYear(), today.getMonthValue())
                .stream().mapToDouble(Reserved::getAmount).sum();
    }

    @Transactional
    public Reserved markAsPaid(Long id) {
        Reserved r = reservedRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reserved not found: " + id));

        r.setStatus(Reserved.Status.PAID);
        r.setPaidDate(LocalDate.now());
        reservedRepository.save(r);

        Transaction tx = new Transaction();
        tx.setAmount(r.getAmount());
        tx.setDescription("[Reserved] " + r.getTitle());
        tx.setCategory(deriveCategory(r.getTitle()));
        tx.setDate(r.getPaidDate());
        tx.setType(Transaction.Type.DEBIT);
        tx.setUser(r.getUser());
        transactionRepository.save(tx);

        return r;
    }

    @Transactional
    public void deleteReserved(Long id) {
        Reserved r = reservedRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Reserved not found: " + id));
        List<Reserved> children = reservedRepository.findByParentId(id);
        if (!children.isEmpty()) reservedRepository.deleteAll(children);
        reservedRepository.delete(r);
    }

    @Transactional
    public void promoteDueThisMonthToPending(User user) {
        LocalDate today = LocalDate.now();
        List<Reserved> all = reservedRepository.findByUser(user);
        for (Reserved r : all) {
            if (r.getStatus() == Reserved.Status.UPCOMING
                    && r.getDueDate() != null
                    && isCurrentMonth(r.getDueDate(), today)) {
                r.setStatus(Reserved.Status.PENDING);
                reservedRepository.save(r);
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private String deriveCategory(String title) {
        if (title == null) return "Other";
        String t = title.toLowerCase();
        if (t.contains("rent") || t.contains("house") || t.contains("flat")) return "Rent";
        if (t.contains("travel") || t.contains("pass") || t.contains("metro") || t.contains("bus")) return "Travel";
        if (t.contains("laundry") || t.contains("wash")) return "Laundry";
        if (t.contains("internet") || t.contains("broadband") || t.contains("wifi")) return "Internet";
        if (t.contains("grocery") || t.contains("groceries")) return "Groceries";
        if (t.contains("food") || t.contains("lunch") || t.contains("dinner")) return "Food & Beverages";
        if (t.contains("emi") || t.contains("loan")) return "EMI";
        if (t.contains("electric") || t.contains("water") || t.contains("gas") || t.contains("bill")) return "Utilities";
        if (t.contains("phone") || t.contains("mobile")) return "Phone";
        if (t.contains("insurance")) return "Insurance";
        if (t.contains("chore") || t.contains("maid") || t.contains("clean")) return "Chores";
        return "Other";
    }

    private List<LocalDate> buildDueDates(Reserved.Frequency freq, LocalDate start, LocalDate end, int preferredDay) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate cursor = adjustDay(start, preferredDay);
        if (cursor.isBefore(start)) cursor = advanceByFrequency(cursor, freq);
        while (!cursor.isAfter(end)) { dates.add(cursor); cursor = advanceByFrequency(cursor, freq); }
        return dates;
    }

    private LocalDate advanceByFrequency(LocalDate date, Reserved.Frequency freq) {
        return switch (freq) {
            case MONTHLY -> date.plusMonths(1);
            case QUARTERLY -> date.plusMonths(3);
            case YEARLY -> date.plusYears(1);
            default -> date.plusYears(100);
        };
    }

    private LocalDate adjustDay(LocalDate base, int preferredDay) {
        return base.withDayOfMonth(Math.min(preferredDay, base.lengthOfMonth()));
    }

    private Reserved buildInstance(Reserved template, User user, LocalDate dueDate,
                                   LocalDate today, Long parentId, boolean forceUpcoming) {
        Reserved r = new Reserved();
        r.setTitle(template.getTitle()); r.setAmount(template.getAmount());
        r.setFrequency(template.getFrequency()); r.setStartDate(template.getStartDate());
        r.setEndDate(template.getEndDate()); r.setPaymentDate(template.getPaymentDate());
        r.setDueDate(dueDate); r.setUser(user); r.setParentId(parentId);

        if (forceUpcoming) {
            r.setStatus(Reserved.Status.UPCOMING);
        } else {
            r.setStatus((isCurrentMonth(dueDate, today) || dueDate.isBefore(today))
                    ? Reserved.Status.PENDING : Reserved.Status.UPCOMING);
        }
        return r;
    }

    private boolean isCurrentMonth(LocalDate date, LocalDate today) {
        return date.getYear() == today.getYear() && date.getMonthValue() == today.getMonthValue();
    }
}