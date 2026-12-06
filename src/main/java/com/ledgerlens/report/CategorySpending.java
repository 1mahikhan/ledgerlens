package com.ledgerlens.report;

import java.math.BigDecimal;

import com.ledgerlens.transaction.Category;

public record CategorySpending(Category category, BigDecimal spent) {
}
