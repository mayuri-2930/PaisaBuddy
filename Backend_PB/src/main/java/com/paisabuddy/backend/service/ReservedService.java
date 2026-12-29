package com.paisabuddy.backend.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.paisabuddy.backend.dto.ReservedRequest;
import com.paisabuddy.backend.model.Reserved;
import com.paisabuddy.backend.model.Transaction;
import com.paisabuddy.backend.model.User;
import com.paisabuddy.backend.repository.ReservedRepository;
import com.paisabuddy.backend.repository.TransactionRepository;

@Service
public class ReservedService {

    private final ReservedRepository reservedRepository;
    private final TransactionRepository transactionRepository;
    private final UserService userService;
    private final FinancialCalculationService financialCalculationService;

    public ReservedService(ReservedRepository reservedRepository,
                           TransactionRepository transactionRepository,
                           UserService userService,
                           FinancialCalculationService financialCalculationService) {
        this.reservedRepository = reservedRepository;
        this.transactionRepository = transactionRepository;
        this.userService = userService;
        this.financialCalculationService = financialCalculationService;
    }

    @Transactional(readOnly = true)
    public boolean fitsCurrentMonthSpendable(User user, BigDecimal amount) {
        return amount.compareTo(financialCalculationService.getSpendable(user)) <= 0;
    }

    @Transactional
    public List<Reserved> addReserved(User owner, ReservedRequest request, boolean deferToNextMonth) {
        User user = userService.lockCurrentUser();
        if (!owner.getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot create reserved expenses for another user");
        }
        Reserved.Frequency frequency = request.frequency() == null
                ? Reserved.Frequency.ONE_TIME : request.frequency();
        BigDecimal amount = FinancialCalculationService.money(request.amount());
        LocalDate today = LocalDate.now();
        if (frequency == Reserved.Frequency.ONE_TIME) {
            LocalDate dueDate = request.dueDate() != null ? request.dueDate()
                    : request.paymentDate() != null ? request.paymentDate() : today;
            if (deferToNextMonth) dueDate = dueDate.plusMonths(1);
            Reserved reserved = buildInstance(request, user, frequency, dueDate, null, today, deferToNextMonth);
            reserved.setAmount(amount);
            return List.of(reservedRepository.save(reserved));
        }

        LocalDate start = request.startDate() == null ? today : request.startDate();
        if (deferToNextMonth) start = start.plusMonths(1);
        LocalDate end = request.endDate() == null ? today.withDayOfYear(today.lengthOfYear()) : request.endDate();
        if (end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recurring expense end date must be on or after its start date");
        }
        int preferredDay = request.paymentDate() == null ? start.getDayOfMonth() : request.paymentDate().getDayOfMonth();
        List<LocalDate> dates = buildDueDates(frequency, start, end, preferredDay);
        if (dates.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Recurring expense has no due dates in this range");
        }
        List<Reserved> instances = new ArrayList<>();
        Reserved first = buildInstance(request, user, frequency, dates.get(0), null, today, deferToNextMonth);
        first.setAmount(amount);
        first = reservedRepository.save(first);
        instances.add(first);
        for (int i = 1; i < dates.size(); i++) {
            Reserved instance = buildInstance(request, user, frequency, dates.get(i), first.getId(), today, false);
            instance.setAmount(amount);
            instances.add(reservedRepository.save(instance));
        }
        return instances;
    }

    @Transactional(readOnly = true)
    public List<Reserved> getReserved(User user) {
        return reservedRepository.findByUserOrderByDueDateAscIdAsc(user);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCurrentMonthReservedTotal(User user) {
        return financialCalculationService.getCurrentMonthReservedTotal(user);
    }

    @Transactional
    public Reserved markAsPaid(User requestedOwner, Long id) {
        User user = userService.lockCurrentUser();
        if (!requestedOwner.getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot pay another user's reserved expense");
        }
        Reserved reserved = reservedRepository.findByIdAndUserForUpdate(id, user).orElseGet(() -> {
            if (reservedRepository.existsById(id)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another user's reserved expense");
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserved expense was not found");
        });

        if (reserved.getStatus() == Reserved.Status.PAID) {
            return reserved;
        }

        if (!isCurrentMonth(reserved.getDueDate(), LocalDate.now())) {
            BigDecimal spendable = financialCalculationService.getSpendable(user);
            if (reserved.getAmount().compareTo(spendable) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Payment exceeds your available spendable balance; the reserved amount was not deducted for this month");
            }
        }

        String sourceKey = "RESERVED_PAYMENT:" + reserved.getId();
        Transaction payment = transactionRepository.findBySourceKey(sourceKey).orElseGet(() -> {
            Transaction transaction = new Transaction(reserved.getAmount(), deriveCategory(reserved.getTitle()),
                    "[Reserved] " + reserved.getTitle(), LocalDate.now(), Transaction.Type.DEBIT, user);
            transaction.setSourceKey(sourceKey);
            return transactionRepository.save(transaction);
        });
        reserved.setPaymentTransaction(payment);
        reserved.setStatus(Reserved.Status.PAID);
        reserved.setPaidDate(LocalDate.now());
        return reservedRepository.save(reserved);
    }

    @Transactional
    public void deleteReserved(User owner, Long id) {
        User user = userService.lockCurrentUser();
        if (!owner.getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete another user's reserved expense");
        }
        Reserved reserved = reservedRepository.findByIdAndUserForUpdate(id, user).orElseGet(() -> {
            if (reservedRepository.existsById(id)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another user's reserved expense");
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Reserved expense was not found");
        });
        List<Reserved> children = reservedRepository.findByParentIdAndUser(id, user);
        if (reserved.getStatus() == Reserved.Status.PAID
                || children.stream().anyMatch(child -> child.getStatus() == Reserved.Status.PAID)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Paid reserved expenses are retained in payment history");
        }
        reservedRepository.deleteAll(children);
        reservedRepository.delete(reserved);
    }

    @Transactional
    public void promoteDueThisMonthToPending(User user) {
        LocalDate today = LocalDate.now();
        LocalDate start = today.withDayOfMonth(1);
        LocalDate endExclusive = start.plusMonths(1);
        for (Reserved reserved : reservedRepository.findByUserOrderByDueDateAscIdAsc(user)) {
            if (reserved.getStatus() == Reserved.Status.UPCOMING && reserved.getDueDate() != null
                    && !reserved.getDueDate().isBefore(start) && reserved.getDueDate().isBefore(endExclusive)) {
                reserved.setStatus(Reserved.Status.PENDING);
            }
        }
    }

    private Reserved buildInstance(ReservedRequest request, User user, Reserved.Frequency frequency,
                                   LocalDate dueDate, Long parentId, LocalDate today, boolean forceUpcoming) {
        Reserved reserved = new Reserved();
        reserved.setTitle(request.title().trim());
        reserved.setAmount(FinancialCalculationService.money(request.amount()));
        reserved.setFrequency(frequency);
        reserved.setStartDate(request.startDate());
        reserved.setEndDate(request.endDate());
        reserved.setPaymentDate(request.paymentDate());
        reserved.setDueDate(dueDate);
        reserved.setUser(user);
        reserved.setParentId(parentId);
        reserved.setStatus(forceUpcoming ? Reserved.Status.UPCOMING
                : (isCurrentMonth(dueDate, today) || dueDate.isBefore(today))
                    ? Reserved.Status.PENDING : Reserved.Status.UPCOMING);
        return reserved;
    }

    private List<LocalDate> buildDueDates(Reserved.Frequency frequency, LocalDate start, LocalDate end, int preferredDay) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate cursor = adjustDay(start, preferredDay);
        if (cursor.isBefore(start)) cursor = advanceByFrequency(cursor, frequency);
        while (!cursor.isAfter(end)) {
            dates.add(cursor);
            cursor = advanceByFrequency(cursor, frequency);
        }
        return dates;
    }

    private LocalDate advanceByFrequency(LocalDate date, Reserved.Frequency frequency) {
        return switch (frequency) {
            case MONTHLY -> date.plusMonths(1);
            case QUARTERLY -> date.plusMonths(3);
            case YEARLY -> date.plusYears(1);
            case ONE_TIME -> date.plusYears(100);
        };
    }

    private LocalDate adjustDay(LocalDate base, int preferredDay) {
        return base.withDayOfMonth(Math.min(preferredDay, base.lengthOfMonth()));
    }

    private String deriveCategory(String title) {
        if (title == null) return "Other";
        String text = title.toLowerCase();
        if (text.contains("rent") || text.contains("house") || text.contains("flat")) return "Rent";
        if (text.contains("travel") || text.contains("pass") || text.contains("metro") || text.contains("bus")) return "Travel";
        if (text.contains("laundry") || text.contains("wash")) return "Laundry";
        if (text.contains("internet") || text.contains("broadband") || text.contains("wifi")) return "Internet";
        if (text.contains("grocery")) return "Groceries";
        if (text.contains("food") || text.contains("lunch") || text.contains("dinner")) return "Food & Beverages";
        if (text.contains("emi") || text.contains("loan")) return "EMI";
        if (text.contains("electric") || text.contains("water") || text.contains("gas") || text.contains("bill")) return "Utilities";
        if (text.contains("phone") || text.contains("mobile")) return "Phone";
        if (text.contains("insurance")) return "Insurance";
        if (text.contains("chore") || text.contains("maid") || text.contains("clean")) return "Chores";
        return "Other";
    }

    private boolean isCurrentMonth(LocalDate date, LocalDate today) {
        return date != null && date.getYear() == today.getYear() && date.getMonthValue() == today.getMonthValue();
    }

}
