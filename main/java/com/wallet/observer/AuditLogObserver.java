package com.wallet.observer;

import com.wallet.model.Transaction;

/** Writes every transaction to an audit trail (simulated) */
public class AuditLogObserver implements WalletObserver {
    @Override
    public void onTransactionComplete(Transaction transaction) {
        System.out.printf("  [AuditLog]     txnId=%s | wallet=%s | type=%-12s | amount=%.2f | status=%s%n",
                transaction.getTransactionId(),
                transaction.getWalletId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getStatus());
    }
}
