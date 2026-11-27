package com.ledgerlens.budget;

import java.math.BigDecimal;

import com.ledgerlens.transaction.Category;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public record BudgetRequest(
        @NotNull Category category,
        @NotNull @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "must look like 2026-11") String month,
        @NotNull @Positive BigDecimal limit) {
}
