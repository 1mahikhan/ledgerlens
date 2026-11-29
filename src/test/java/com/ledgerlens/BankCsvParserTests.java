package com.ledgerlens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.ledgerlens.importing.BankCsvParser;
import com.ledgerlens.importing.BankFormat;
import com.ledgerlens.importing.ParsedCsv;
import com.ledgerlens.importing.ParsedTransaction;

class BankCsvParserTests {

    @Test
    void readsChaseCardExport() throws Exception {
        ParsedCsv csv = BankCsvParser.parse(readFile("/csv/chase-card.csv"));

        assertEquals(BankFormat.CHASE_CARD, csv.format());
        assertEquals(6, csv.rows().size());

        ParsedTransaction first = csv.rows().get(0);
        assertEquals(LocalDate.of(2026, 11, 3), first.date());
        assertEquals(new BigDecimal("-42.17"), first.amount());
        assertEquals("TRADER JOE'S #552 QPS", first.description());
        assertEquals("Trader Joe's", first.merchant());

        assertEquals(new BigDecimal("250.00"), csv.rows().get(5).amount());
    }

    @Test
    void readsBankOfAmericaExportAndSkipsSummary() throws Exception {
        ParsedCsv csv = BankCsvParser.parse(readFile("/csv/bofa-checking.csv"));

        assertEquals(BankFormat.BOFA_CHECKING, csv.format());
        assertEquals(5, csv.rows().size());
        assertEquals("Chipotle", csv.rows().get(0).merchant());
        assertEquals(new BigDecimal("2400.00"), csv.rows().get(1).amount());
        assertEquals("Payroll", csv.rows().get(1).merchant());
        assertEquals(new BigDecimal("-1250.00"), csv.rows().get(4).amount());
    }

    @Test
    void handlesDollarSignsParenthesesAndWindowsLineEndings() {
        String content = "Date,Description,Amount,Running Bal.\r\n"
                + "1/4/2026,Refund,\"$1,020.50\",\r\n"
                + "1/5/2026,Fee,(12.00),\r\n";

        ParsedCsv csv = BankCsvParser.parse(content);

        assertEquals(new BigDecimal("1020.50"), csv.rows().get(0).amount());
        assertEquals(new BigDecimal("-12.00"), csv.rows().get(1).amount());
        assertEquals(LocalDate.of(2026, 1, 4), csv.rows().get(0).date());
    }

    @Test
    void rejectsUnknownFormat() {
        assertThrows(IllegalArgumentException.class,
                () -> BankCsvParser.parse("when,what,how much\n11/01/2026,Coffee,-3.00\n"));
    }

    @Test
    void rejectsBadDate() {
        String content = "Date,Description,Amount\n2026-13-45,Coffee,-3.00\n";

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> BankCsvParser.parse(content));
        assertEquals("Line 2 has a bad date: 2026-13-45", e.getMessage());
    }

    private String readFile(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
