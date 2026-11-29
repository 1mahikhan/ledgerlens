package com.ledgerlens.importing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

// amounts come out as negative = money out, positive = money in, same as the rest of the API
public class BankCsvParser {

    private static final DateTimeFormatter US_DATE = DateTimeFormatter.ofPattern("M/d/yyyy");

    public static ParsedCsv parse(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("File is empty");
        }
        if (content.startsWith("﻿")) {
            content = content.substring(1);
        }
        String[] lines = content.split("\\r?\\n");

        int headerIndex = -1;
        BankFormat format = null;
        for (int i = 0; i < lines.length && format == null; i++) {
            for (BankFormat f : BankFormat.values()) {
                if (lines[i].trim().startsWith(f.getHeaderStart())) {
                    format = f;
                    headerIndex = i;
                }
            }
        }
        if (format == null) {
            throw new IllegalArgumentException("Unknown CSV format, expected a Chase or Bank of America export");
        }

        List<String> header = splitLine(lines[headerIndex]);
        int dateColumn = header.indexOf(format.getDateColumn());
        int descriptionColumn = header.indexOf(format.getDescriptionColumn());
        int amountColumn = header.indexOf(format.getAmountColumn());

        List<ParsedTransaction> rows = new ArrayList<>();
        for (int i = headerIndex + 1; i < lines.length; i++) {
            if (lines[i].isBlank()) {
                continue;
            }
            List<String> cells = splitLine(lines[i]);
            if (cells.size() <= amountColumn) {
                throw new IllegalArgumentException("Line " + (i + 1) + " has too few columns");
            }

            // Bank of America puts a "Beginning balance" row with no amount right under the header
            BigDecimal amount = parseAmount(cells.get(amountColumn));
            if (amount == null) {
                continue;
            }

            String description = cells.get(descriptionColumn).trim().replaceAll("\\s+", " ");
            LocalDate date = parseDate(cells.get(dateColumn), i + 1);
            rows.add(new ParsedTransaction(date, description, MerchantNames.clean(description), amount));
        }
        return new ParsedCsv(format, rows);
    }

    // handles "$1,250.00", "-42.17" and accounting style "(12.00)"
    private static BigDecimal parseAmount(String text) {
        String cleaned = text.trim().replace("$", "").replace(",", "").replace(" ", "");
        if (cleaned.isEmpty()) {
            return null;
        }

        boolean negative = false;
        if (cleaned.startsWith("(") && cleaned.endsWith(")")) {
            negative = true;
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        }

        try {
            BigDecimal amount = new BigDecimal(cleaned);
            if (negative) {
                amount = amount.negate();
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Can't read amount \"" + text + "\"");
        }
    }

    private static LocalDate parseDate(String text, int lineNumber) {
        try {
            return LocalDate.parse(text.trim(), US_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Line " + lineNumber + " has a bad date: " + text);
        }
    }

    // splits on commas but not inside quotes, so "1,250.00" stays one cell
    private static List<String> splitLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                cells.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        cells.add(current.toString());
        return cells;
    }
}
