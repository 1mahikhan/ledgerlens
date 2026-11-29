package com.ledgerlens.importing;

import java.util.List;

public record ParsedCsv(BankFormat format, List<ParsedTransaction> rows) {
}
