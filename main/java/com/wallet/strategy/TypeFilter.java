package com.wallet.strategy;

import com.wallet.enums.TransactionType;
import com.wallet.model.Transaction;

import java.util.List;
import java.util.stream.Collectors;

/** Filter by transaction type */
public class TypeFilter implements TransactionFilter {
    private final TransactionType type;
    public TypeFilter(TransactionType type) { this.type = type; }

    @Override
    public List<Transaction> filter(List<Transaction> transactions) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .collect(Collectors.toList());
    }
}
