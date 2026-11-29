package com.ledgerlens.importing;

// each bank names its columns differently, the header row tells us which bank the file came from
public enum BankFormat {

    CHASE_CARD("Transaction Date,Post Date,Description", "Transaction Date", "Description", "Amount"),
    BOFA_CHECKING("Date,Description,Amount", "Date", "Description", "Amount");

    private final String headerStart;
    private final String dateColumn;
    private final String descriptionColumn;
    private final String amountColumn;

    BankFormat(String headerStart, String dateColumn, String descriptionColumn, String amountColumn) {
        this.headerStart = headerStart;
        this.dateColumn = dateColumn;
        this.descriptionColumn = descriptionColumn;
        this.amountColumn = amountColumn;
    }

    public String getHeaderStart() {
        return headerStart;
    }

    public String getDateColumn() {
        return dateColumn;
    }

    public String getDescriptionColumn() {
        return descriptionColumn;
    }

    public String getAmountColumn() {
        return amountColumn;
    }
}
