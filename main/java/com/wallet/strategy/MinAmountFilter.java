package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.util.List;
import java.util.stream.Collectors;

/** Filter by minimum amount */
public class MinAmountFilter implements TransactionFilter {
    private final double minAmount;
    public MinAmountFilter(double minAmount) { this.minAmount = minAmount; }

    @Override
    public List<Transaction> filter(List<Transaction> transactions) {
        return transactions.stream()
                .filter(t -> t.getAmount() >= minAmount)
                .collect(Collectors.toList());
    }
}
