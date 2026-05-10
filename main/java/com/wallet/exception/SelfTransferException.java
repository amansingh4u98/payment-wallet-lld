package com.wallet.exception;

public class SelfTransferException extends RuntimeException {
    public SelfTransferException(String userId) {
        super("Cannot transfer money to yourself: " + userId);
    }
}
