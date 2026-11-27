package com.ledgerlens.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

// what the API sends back, so we don't serialize the whole Account inside every transaction
public record TransactionResponse(
        Long id,
        Long accountId,
        LocalDate date,
        String description,
        String merchant,
        BigDecimal amount,
        Category category) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(t.getId(), t.getAccount().getId(), t.getDate(),
                t.getDescription(), t.getMerchant(), t.getAmount(), t.getCategory());
    }
}
