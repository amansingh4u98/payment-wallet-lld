package com.wallet.observer;

import com.wallet.model.Transaction;

/**
 * Observer pattern: decouples transaction event producers from consumers.
 *
 * Interviewer question: "How would you notify users after a transfer?"
 * Answer: Implement WalletObserver and register it in WalletService.
 * WalletService fires onTransactionComplete() after every successful txn —
 * observers handle notification independently, so adding SMS/email/push
 * requires zero changes to WalletService.
 *
 * In production: observers would publish to a Kafka topic; downstream
 * services (notification, ledger, fraud detection) consume asynchronously.
 */
public interface WalletObserver {
    void onTransactionComplete(Transaction transaction);
}
