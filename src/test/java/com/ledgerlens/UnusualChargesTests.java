package com.ledgerlens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.ledgerlens.report.UnusualCharge;
import com.ledgerlens.report.UnusualChargeType;
import com.ledgerlens.report.UnusualCharges;
import com.ledgerlens.transaction.Category;
import com.ledgerlens.transaction.Transaction;

class UnusualChargesTests {

    // average 24.00, standard deviation 3.74
    private List<Transaction> usualDining() {
        List<Transaction> list = new ArrayList<>();
        list.add(charge("2026-10-01", "Chipotle", "-20.00", Category.DINING));
        list.add(charge("2026-10-08", "Sweetgreen", "-25.00", Category.DINING));
        list.add(charge("2026-10-15", "Joes Pizza", "-30.00", Category.DINING));
        list.add(charge("2026-10-22", "Chipotle", "-20.00", Category.DINING));
        list.add(charge("2026-10-29", "Sweetgreen", "-25.00", Category.DINING));
        return list;
    }

    @Test
    void flagsChargeFarAboveCategoryAverage() {
        List<Transaction> list = usualDining();
        list.add(charge("2026-11-05", "Steakhouse", "-60.00", Category.DINING));

        List<UnusualCharge> flags = UnusualCharges.find(list);

        assertEquals(1, flags.size());
        assertEquals("Steakhouse", flags.get(0).merchant());
        assertEquals(new BigDecimal("60.00"), flags.get(0).amount());
        assertEquals(UnusualChargeType.HIGH_FOR_CATEGORY, flags.get(0).type());
        assertEquals("$60.00 is 9.6 standard deviations above your average DINING charge of $24.00",
                flags.get(0).reason());
    }

    @Test
    void thresholdIsThreeStandardDeviations() {
        List<Transaction> justUnder = usualDining();
        justUnder.add(charge("2026-11-05", "Ramen", "-35.00", Category.DINING));
        assertTrue(UnusualCharges.find(justUnder).isEmpty());

        List<Transaction> justOver = usualDining();
        justOver.add(charge("2026-11-05", "Ramen", "-36.00", Category.DINING));
        assertEquals(1, UnusualCharges.find(justOver).size());
    }

    @Test
    void needsFiveOtherChargesInTheCategory() {
        List<Transaction> list = usualDining();
        list.remove(0);
        list.add(charge("2026-11-05", "Steakhouse", "-500.00", Category.DINING));

        assertTrue(UnusualCharges.find(list).isEmpty());
    }

    @Test
    void comparesOnlyWithinTheSameCategory() {
        List<Transaction> list = usualDining();
        list.add(charge("2026-11-01", "Landlord", "-1500.00", Category.RENT));

        assertTrue(UnusualCharges.find(list).isEmpty());
    }

    @Test
    void smallChangeInSteadyCategoryIsNotFlagged() {
        List<Transaction> list = new ArrayList<>();
        for (int month = 1; month <= 5; month++) {
            list.add(charge("2026-0" + month + "-01", "Landlord", "-1500.00", Category.RENT));
        }
        list.add(charge("2026-06-01", "Landlord", "-1550.00", Category.RENT));
        assertTrue(UnusualCharges.find(list).isEmpty());

        list.add(charge("2026-07-01", "Landlord", "-2000.00", Category.RENT));
        assertEquals(1, UnusualCharges.find(list).size());
    }

    @Test
    void flagsSameMerchantAndAmountWithinThreeDays() {
        List<Transaction> list = List.of(
                charge("2026-11-01", "Netflix", "-15.49", Category.ENTERTAINMENT),
                charge("2026-11-03", "NETFLIX", "-15.49", Category.ENTERTAINMENT));

        List<UnusualCharge> flags = UnusualCharges.find(list);

        assertEquals(1, flags.size());
        assertEquals(LocalDate.parse("2026-11-03"), flags.get(0).date());
        assertEquals(UnusualChargeType.POSSIBLE_DUPLICATE, flags.get(0).type());
        assertEquals("Same merchant and amount as a charge on 2026-11-01 (2 days earlier)", flags.get(0).reason());
    }

    @Test
    void notADuplicateWhenFarApartOrDifferentAmount() {
        List<Transaction> list = List.of(
                charge("2026-10-01", "Netflix", "-15.49", Category.ENTERTAINMENT),
                charge("2026-11-01", "Netflix", "-15.49", Category.ENTERTAINMENT),
                charge("2026-11-02", "Netflix", "-22.99", Category.ENTERTAINMENT),
                charge("2026-11-02", "Hulu", "-15.49", Category.ENTERTAINMENT));

        assertTrue(UnusualCharges.find(list).isEmpty());
    }

    @Test
    void ignoresIncomeAndTransfers() {
        List<Transaction> list = List.of(
                charge("2026-11-01", "Employer", "2000.00", Category.INCOME),
                charge("2026-11-01", "Employer", "2000.00", Category.INCOME),
                charge("2026-11-02", "Card Payment", "-300.00", Category.TRANSFER),
                charge("2026-11-02", "Card Payment", "-300.00", Category.TRANSFER));

        assertTrue(UnusualCharges.find(list).isEmpty());
    }

    private Transaction charge(String date, String merchant, String amount, Category category) {
        return new Transaction(null, LocalDate.parse(date), merchant, merchant, new BigDecimal(amount), category);
    }
}
