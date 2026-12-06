package com.ledgerlens.report;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ledgerlens.common.BadRequestException;
import com.ledgerlens.transaction.Category;
import com.ledgerlens.transaction.Transaction;
import com.ledgerlens.transaction.TransactionRepository;

@Service
public class ReportService {

    private final TransactionRepository transactions;

    public ReportService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @Transactional(readOnly = true)
    public List<CategorySpending> spendingByCategory(Long userId, String month) {
        return spentPerCategory(userId, parseMonth(month)).entrySet().stream()
                .map(entry -> new CategorySpending(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(CategorySpending::spent).reversed())
                .toList();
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
