package com.wallet.exception;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String userId, double required, double available) {
        super(String.format("Insufficient balance for user %s. Required: %.2f, Available: %.2f",
                userId, required, available));
    }
}
