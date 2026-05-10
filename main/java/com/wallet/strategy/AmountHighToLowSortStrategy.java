package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class AmountHighToLowSortStrategy implements TransactionSortStrategy {
    @Override
    public List<Transaction> sort(List<Transaction> transactions) {
        return transactions.stream()
                .sorted(Comparator.comparingDouble(Transaction::getAmount).reversed())
                .collect(Collectors.toList());
    }
}
