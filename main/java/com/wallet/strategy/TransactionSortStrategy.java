package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.util.List;

/**
 * Strategy pattern for transaction sorting.
 *
 * Interviewer question: "Why Strategy here instead of just an if-else?"
 * Answer: Open/Closed principle — adding a new sort order (e.g. AMOUNT_ASC)
 * requires only a new class, zero changes to WalletService or existing strategies.
 * The caller just injects a different Comparator.
 */
public interface TransactionSortStrategy {
    List<Transaction> sort(List<Transaction> transactions);
}
