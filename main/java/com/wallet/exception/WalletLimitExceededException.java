package com.wallet.exception;

public class WalletLimitExceededException extends RuntimeException {
    public WalletLimitExceededException(String userId, double current, double adding, double limit) {
        super(String.format(
                "Wallet limit exceeded for user %s. Current: %.2f + Adding: %.2f > Limit: %.2f",
                userId, current, adding, limit));
    }
}
