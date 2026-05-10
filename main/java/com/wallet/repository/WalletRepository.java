package com.wallet.repository;

import com.wallet.exception.WalletNotFoundException;
import com.wallet.model.Wallet;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class WalletRepository {

    // keyed by userId for fast lookup (one wallet per user)
    private final Map<String, Wallet> store = new HashMap<>();

    public void save(Wallet wallet) {
        store.put(wallet.getUserId(), wallet);
    }

    public Wallet findByUserId(String userId) {
        return Optional.ofNullable(store.get(userId))
                .orElseThrow(() -> new WalletNotFoundException(userId));
    }

    public boolean existsForUser(String userId) {
        return store.containsKey(userId);
    }
}
