package com.ledgerlens.report;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.ledgerlens.transaction.Category;
import com.ledgerlens.transaction.Transaction;

// finds charges that look off: way bigger than usual for their category, or the same payment twice
public class UnusualCharges {

    public static final double Z_SCORE_THRESHOLD = 3.0;
    public static final int MIN_HISTORY = 5;
    public static final int DUPLICATE_DAYS = 3;

    public static List<UnusualCharge> find(List<Transaction> transactions) {
        List<Transaction> charges = transactions.stream()
                .filter(UnusualCharges::isCharge)
                .toList();

        List<UnusualCharge> flags = new ArrayList<>();
        flags.addAll(highForCategory(charges));
        flags.addAll(possibleDuplicates(charges));
        flags.sort(Comparator.comparing(UnusualCharge::date).reversed());
        return flags;
    }

    // each charge is compared to the other charges in its category, so one huge charge can't
    // pull the average up and hide itself. Categories with less than MIN_HISTORY other charges are skipped.
    static List<UnusualCharge> highForCategory(List<Transaction> charges) {
        Map<Category, List<Transaction>> byCategory = charges.stream()
                .collect(Collectors.groupingBy(Transaction::getCategory));

        List<UnusualCharge> flags = new ArrayList<>();
        for (Map.Entry<Category, List<Transaction>> entry : byCategory.entrySet()) {
            List<Transaction> group = entry.getValue();
            if (group.size() - 1 < MIN_HISTORY) {
                continue;
            }

            for (Transaction t : group) {
                List<Double> others = group.stream()
                        .filter(other -> other != t)
                        .map(UnusualCharges::chargeAmount)
                        .toList();
                double average = average(others);
                // at least 10% of the average, so a category where every charge is the same (like rent)
                // doesn't divide by zero or flag a few cents of difference
                double spread = Math.max(standardDeviation(others, average), average * 0.10);
                double zScore = (chargeAmount(t) - average) / spread;

                if (zScore >= Z_SCORE_THRESHOLD) {
                    String reason = String.format(Locale.US,
                            "$%.2f is %.1f standard deviations above your average %s charge of $%.2f",
                            chargeAmount(t), zScore, entry.getKey(), average);
                    flags.add(flag(t, UnusualChargeType.HIGH_FOR_CATEGORY, reason));
                }
            }
        }
        return flags;
    }

    static List<UnusualCharge> possibleDuplicates(List<Transaction> charges) {
        Map<String, List<Transaction>> sameMerchantAndAmount = charges.stream()
                .collect(Collectors.groupingBy(t -> merchant(t).toLowerCase() + "|"
                        + t.getAmount().stripTrailingZeros().toPlainString()));

        List<UnusualCharge> flags = new ArrayList<>();
        for (List<Transaction> group : sameMerchantAndAmount.values()) {
            List<Transaction> byDate = group.stream()
                    .sorted(Comparator.comparing(Transaction::getDate))
                    .toList();

            for (int i = 1; i < byDate.size(); i++) {
                Transaction previous = byDate.get(i - 1);
                Transaction t = byDate.get(i);
                long days = ChronoUnit.DAYS.between(previous.getDate(), t.getDate());

                if (days <= DUPLICATE_DAYS) {
                    String reason = String.format(Locale.US,
                            "Same merchant and amount as a charge on %s (%d %s earlier)",
                            previous.getDate(), days, days == 1 ? "day" : "days");
                    flags.add(flag(t, UnusualChargeType.POSSIBLE_DUPLICATE, reason));
                }
            }
        }
        return flags;
    }

    // same rule as the reports: money out, and not a transfer between your own accounts
    private static boolean isCharge(Transaction t) {
        return t.getAmount().signum() < 0 && t.getCategory() != Category.TRANSFER;
    }

    private static double chargeAmount(Transaction t) {
        return t.getAmount().negate().doubleValue();
    }

    // transactions added by hand might not have a merchant
    private static String merchant(Transaction t) {
        if (t.getMerchant() == null || t.getMerchant().isBlank()) {
            return t.getDescription();
        }
        return t.getMerchant();
    }

    private static double average(List<Double> values) {
        double sum = 0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.size();
    }

    private static double standardDeviation(List<Double> values, double average) {
        double sumOfSquares = 0;
        for (double value : values) {
            sumOfSquares += (value - average) * (value - average);
        }
        return Math.sqrt(sumOfSquares / values.size());
    }

    private static UnusualCharge flag(Transaction t, UnusualChargeType type, String reason) {
        BigDecimal amount = t.getAmount().negate();
        return new UnusualCharge(t.getId(), t.getDate(), merchant(t), amount, t.getCategory(), type, reason);
    }
}
