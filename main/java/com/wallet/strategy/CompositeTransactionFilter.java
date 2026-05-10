package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.util.Arrays;
import java.util.List;

/**
 * Composite pattern: applies multiple filters in sequence.
 * Each filter's output feeds into the next filter's input.
 *
 * Usage: new CompositeTransactionFilter(new TypeFilter(LOAD), new MinAmountFilter(500))
 *
 * Interviewer question: "What pattern is CompositeTransactionFilter?"
 * Answer: Composite pattern — treats a group of filters identically to a single filter
 * by implementing the same TransactionFilter interface.
 */
public class CompositeTransactionFilter implements TransactionFilter {

    private final List<TransactionFilter> filters;

    public CompositeTransactionFilter(TransactionFilter... filters) {
        this.filters = Arrays.asList(filters);
    }

    @Override
    public List<Transaction> filter(List<Transaction> transactions) {
        List<Transaction> result = transactions;
        for (TransactionFilter f : filters) {
            result = f.filter(result);
        }
        return result;
    }
}
