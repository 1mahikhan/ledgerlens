package com.ledgerlens.report;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ledgerlens.budget.BudgetRepository;
import com.ledgerlens.common.BadRequestException;
import com.ledgerlens.transaction.Category;
import com.ledgerlens.transaction.Transaction;
import com.ledgerlens.transaction.TransactionRepository;

@Service
public class ReportService {

    private static final int MAX_MONTHS = 24;

    private final TransactionRepository transactions;
    private final BudgetRepository budgets;

    public ReportService(TransactionRepository transactions, BudgetRepository budgets) {
        this.transactions = transactions;
        this.budgets = budgets;
    }

    @Transactional(readOnly = true)
    public List<CategorySpending> spendingByCategory(Long userId, String month) {
        return spentPerCategory(userId, parseMonth(month)).entrySet().stream()
                .map(entry -> new CategorySpending(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(CategorySpending::spent).reversed())
                .toList();
    }

    // every month in the range is listed, even ones with no spending
    @Transactional(readOnly = true)
    public List<MonthlySpending> spendingByMonth(Long userId, String from, String to) {
        YearMonth start = parseMonth(from);
        YearMonth end = parseMonth(to);
        if (end.isBefore(start)) {
            throw new BadRequestException("to must not be before from");
        }
        if (end.isAfter(start.plusMonths(MAX_MONTHS - 1))) {
            throw new BadRequestException("range can be at most " + MAX_MONTHS + " months");
        }

        Map<YearMonth, BigDecimal> totals = new TreeMap<>();
        for (YearMonth month = start; !month.isAfter(end); month = month.plusMonths(1)) {
            totals.put(month, BigDecimal.ZERO);
        }
        for (Transaction t : transactions.findByAccountOwnerIdAndDateBetween(userId, start.atDay(1),
                end.atEndOfMonth())) {
            if (isSpending(t)) {
                totals.merge(YearMonth.from(t.getDate()), t.getAmount().negate(), BigDecimal::add);
            }
        }

        return totals.entrySet().stream()
                .map(entry -> new MonthlySpending(entry.getKey().toString(), entry.getValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BudgetVsActual> budgetVsActual(Long userId, String month) {
        YearMonth yearMonth = parseMonth(month);
        Map<Category, BigDecimal> spent = spentPerCategory(userId, yearMonth);

        return budgets.findByOwnerIdAndMonth(userId, yearMonth.toString()).stream()
                .map(budget -> BudgetVsActual.from(budget,
                        spent.getOrDefault(budget.getCategory(), BigDecimal.ZERO)))
                .sorted(Comparator.comparing(BudgetVsActual::category))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UnusualCharge> unusualCharges(Long userId) {
        return UnusualCharges.find(transactions.findByAccountOwnerId(userId));
    }

    private Map<Category, BigDecimal> spentPerCategory(Long userId, YearMonth month) {
        Map<Category, BigDecimal> totals = new EnumMap<>(Category.class);
        for (Transaction t : transactions.findByAccountOwnerIdAndDateBetween(userId, month.atDay(1),
                month.atEndOfMonth())) {
            if (isSpending(t)) {
                totals.merge(t.getCategory(), t.getAmount().negate(), BigDecimal::add);
            }
        }
        return totals;
    }

    // amounts are negative for money out, and a TRANSFER is just money moving between
    // your own accounts (like paying off a card), so it isn't counted as spending
    private boolean isSpending(Transaction t) {
        return t.getAmount().signum() < 0 && t.getCategory() != Category.TRANSFER;
    }

    private YearMonth parseMonth(String month) {
        if (!month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new BadRequestException("month must look like 2026-11");
        }
        return YearMonth.parse(month);
    }
}
