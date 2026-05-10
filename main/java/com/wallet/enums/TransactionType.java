package com.wallet.enums;

public enum TransactionType {
    LOAD,       // money added to wallet
    DEBIT,      // money spent (order payment)
    TRANSFER_IN,  // received from another user
    TRANSFER_OUT  // sent to another user
}
