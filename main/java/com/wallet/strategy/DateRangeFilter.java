package com.wallet.strategy;

import com.wallet.model.Transaction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Filter by date range (inclusive) */
public class DateRangeFilter implements TransactionFilter {
    private final LocalDateTime from;
    private final LocalDateTime to;

    public DateRangeFilter(LocalDateTime from, LocalDateTime to) {
        this.from = from;
        this.to   = to;
    }

    @Override
    public List<Transaction> filter(List<Transaction> transactions) {
        return transactions.stream()
                .filter(t -> !t.getTimestamp().isBefore(from) && !t.getTimestamp().isAfter(to))
                .collect(Collectors.toList());
    }
}
