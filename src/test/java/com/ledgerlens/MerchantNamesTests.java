package com.ledgerlens;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.ledgerlens.importing.MerchantNames;

class MerchantNamesTests {

    @Test
    void removesStoreNumbers() {
        assertEquals("Trader Joe's", MerchantNames.clean("TRADER JOE'S #552 QPS"));
        assertEquals("Starbucks", MerchantNames.clean("STARBUCKS STORE 12345"));
        assertEquals("Duane Reade", MerchantNames.clean("DUANE READE #14 NEW YORK NY"));
    }

    @Test
    void removesCardPrefixesAndDates() {
        assertEquals("Chipotle", MerchantNames.clean("CHECKCARD 1103 CHIPOTLE 1234 NEW YORK NY 24431065307"));
        assertEquals("Blue Bottle Coffee", MerchantNames.clean("SQ *BLUE BOTTLE COFFEE"));
        assertEquals("Joes Pizza", MerchantNames.clean("TST* JOES PIZZA"));
    }

    @Test
    void cutsAtStarAndAchDetails() {
        assertEquals("Amazon Mktpl", MerchantNames.clean("AMAZON MKTPL*2K4LM0ZX2"));
        assertEquals("Uber", MerchantNames.clean("UBER   *TRIP"));
        assertEquals("Con Ed", MerchantNames.clean("CON ED DES:BILL PAY ID:XXXXX12 INDN:MAHI KHAN CO ID:XXXX PPD"));
    }

    @Test
    void collapsesSpacesAndKeepsPlainNames() {
        assertEquals("Netflix.com", MerchantNames.clean("  NETFLIX.COM  "));
        assertEquals("Payment Thank You", MerchantNames.clean("Payment   Thank You"));
    }

    @Test
    void fallsBackToOriginalWhenNothingIsLeft() {
        assertEquals("12345", MerchantNames.clean("12345"));
        assertEquals("", MerchantNames.clean("   "));
    }
}
