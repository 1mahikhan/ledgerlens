package com.ledgerlens.importing;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ParsedTransaction(LocalDate date, String description, String merchant, BigDecimal amount) {
}
