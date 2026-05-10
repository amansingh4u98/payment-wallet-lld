package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.util.List;

/**
 * Filter strategy for transaction history queries.
 * Filters are composable: chain them via CompositeFilter.
 *
 * Interviewer question: "Can I filter by both type AND date range?"
 * Answer: Yes — use CompositeTransactionFilter to chain multiple filters.
 * Each filter is independent and single-responsibility.
 */
public interface TransactionFilter {
    List<Transaction> filter(List<Transaction> transactions);
}
