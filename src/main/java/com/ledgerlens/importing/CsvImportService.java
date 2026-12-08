package com.ledgerlens.importing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ledgerlens.account.Account;
import com.ledgerlens.account.AccountRepository;
import com.ledgerlens.common.NotFoundException;
import com.ledgerlens.transaction.Category;
import com.ledgerlens.transaction.Transaction;
import com.ledgerlens.transaction.TransactionRepository;

@Service
public class CsvImportService {

    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final CategoryClassifier classifier;

    public CsvImportService(AccountRepository accounts, TransactionRepository transactions,
            CategoryClassifier classifier) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.classifier = classifier;
    }

    // only rows that were already saved before this upload count as duplicates,
    // two real coffees on the same day in one file are both kept
    @Transactional
    public ImportResult importCsv(Long userId, Long accountId, String content) {
        Account account = accounts.findByIdAndOwnerId(accountId, userId)
                .orElseThrow(() -> new NotFoundException("Account " + accountId + " not found"));
        ParsedCsv csv = BankCsvParser.parse(content);

        Set<String> existing = new HashSet<>();
        for (Transaction t : transactions.findByAccountIdOrderByDateDesc(accountId)) {
            existing.add(key(t.getDate(), t.getAmount(), t.getDescription()));
        }

        List<ParsedTransaction> newRows = new ArrayList<>();
        List<String> descriptions = new ArrayList<>();
        int skipped = 0;
        for (ParsedTransaction row : csv.rows()) {
            String description = shorten(row.description(), 255);
            if (existing.contains(key(row.date(), row.amount(), description))) {
                skipped++;
                continue;
            }
            newRows.add(row);
            descriptions.add(description);
        }

        List<Category> categories = classifier.classify(descriptions);
        List<Transaction> toSave = new ArrayList<>();
        for (int i = 0; i < newRows.size(); i++) {
            ParsedTransaction row = newRows.get(i);
            toSave.add(new Transaction(account, row.date(), descriptions.get(i), shorten(row.merchant(), 100),
                    row.amount(), categories.get(i)));
        }

        transactions.saveAll(toSave);
        return new ImportResult(csv.format(), toSave.size(), skipped);
    }

    // stripTrailingZeros so -6.5 from a file matches -6.50 from the database
    private String key(LocalDate date, BigDecimal amount, String description) {
        return date + "|" + amount.stripTrailingZeros().toPlainString() + "|" + description;
    }

    private String shorten(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}
