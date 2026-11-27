package com.ledgerlens.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TransactionRequest(
        @NotNull LocalDate date,
        @NotBlank @Size(max = 255) String description,
        @Size(max = 100) String merchant,
        @NotNull @Digits(integer = 10, fraction = 2) BigDecimal amount,
        Category category) {
}
