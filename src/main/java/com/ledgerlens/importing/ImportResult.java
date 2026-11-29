package com.ledgerlens.importing;

public record ImportResult(BankFormat format, int imported, int skippedDuplicates) {
}
