package com.wallet.repository;

import com.wallet.enums.TransactionType;
import com.wallet.model.Transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TransactionRepository {

    // walletId → list of transactions (insertion order preserved)
    private final Map<String, List<Transaction>> store = new HashMap<>();

    public void save(Transaction txn) {
        store.computeIfAbsent(txn.getWalletId(), k -> new ArrayList<>()).add(txn);
    }

    public List<Transaction> findByWalletId(String walletId) {
        return new ArrayList<>(store.getOrDefault(walletId, List.of()));
    }

    public List<Transaction> findByUserId(String userId, String walletId) {
        return store.getOrDefault(walletId, List.of()).stream()
                .filter(t -> t.getUserId().equals(userId))
                .collect(Collectors.toList());
    }

    public List<Transaction> findByType(String walletId, TransactionType type) {
        return store.getOrDefault(walletId, List.of()).stream()
                .filter(t -> t.getType() == type)
                .collect(Collectors.toList());
    }

    public List<Transaction> findAll() {
        return store.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }
}
