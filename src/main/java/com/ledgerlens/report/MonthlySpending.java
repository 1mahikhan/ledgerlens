package com.ledgerlens.report;

import java.math.BigDecimal;

public record MonthlySpending(String month, BigDecimal spent) {
}
