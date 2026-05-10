package com.wallet.model;

import com.wallet.exception.InsufficientBalanceException;
import com.wallet.exception.WalletLimitExceededException;

public class Wallet {

    private final String walletId;
    private final String userId;
    private double balance;
    private static final double MAX_BALANCE = 100_000.0; // RBI wallet limit

    public Wallet(String walletId, String userId, double initialBalance) {
        this.walletId = walletId;
        this.userId = userId;
        this.balance = initialBalance;
    }

    public String getWalletId()  { return walletId; }
    public String getUserId()    { return userId; }
    public double getBalance()   { return balance; }
    public double getMaxBalance(){ return MAX_BALANCE; }

    public void credit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Credit amount must be positive");
        if (balance + amount > MAX_BALANCE)
            throw new WalletLimitExceededException(userId, balance, amount, MAX_BALANCE);
        this.balance += amount;
    }

    public void debit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Debit amount must be positive");
        if (amount > balance)
            throw new InsufficientBalanceException(userId, amount, balance);
        this.balance -= amount;
    }

    @Override
    public String toString() {
        return String.format("Wallet[id=%s, userId=%s, balance=%.2f]", walletId, userId, balance);
    }
}
