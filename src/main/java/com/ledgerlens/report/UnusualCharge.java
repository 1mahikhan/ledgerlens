package com.ledgerlens.report;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.ledgerlens.transaction.Category;

// amount is shown as a positive number, like the other reports
public record UnusualCharge(
        Long transactionId,
        LocalDate date,
        String merchant,
        BigDecimal amount,
        Category category,
        UnusualChargeType type,
        String reason) {
}
