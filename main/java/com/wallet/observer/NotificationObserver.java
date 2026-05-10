package com.wallet.observer;

import com.wallet.model.Transaction;

/** Simulates push/SMS notification after every transaction */
public class NotificationObserver implements WalletObserver {
    @Override
    public void onTransactionComplete(Transaction transaction) {
        System.out.printf("  [Notification] User %s: %s of ₹%.2f — %s%n",
                transaction.getUserId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getDescription());
    }
}
