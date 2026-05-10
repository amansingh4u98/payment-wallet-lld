package com.wallet.model;

import com.wallet.enums.TransactionStatus;
import com.wallet.enums.TransactionType;

import java.time.LocalDateTime;

/**
 * Immutable transaction record.
 * Uses Builder pattern — transactions have many optional fields
 * (counterpartyId for transfers, description) and Builder avoids
 * telescoping constructors while keeping the object immutable.
 */
public class Transaction {

    private final String transactionId;
    private final String walletId;
    private final String userId;
    private final double amount;
    private final TransactionType type;
    private final TransactionStatus status;
    private final LocalDateTime timestamp;
    private final String description;
    private final String counterpartyUserId; // for TRANSFER_IN / TRANSFER_OUT

    private Transaction(Builder builder) {
        this.transactionId      = builder.transactionId;
        this.walletId           = builder.walletId;
        this.userId             = builder.userId;
        this.amount             = builder.amount;
        this.type               = builder.type;
        this.status             = builder.status;
        this.timestamp          = builder.timestamp;
        this.description        = builder.description;
        this.counterpartyUserId = builder.counterpartyUserId;
    }

    public String getTransactionId()      { return transactionId; }
    public String getWalletId()           { return walletId; }
    public String getUserId()             { return userId; }
    public double getAmount()             { return amount; }
    public TransactionType getType()      { return type; }
    public TransactionStatus getStatus()  { return status; }
    public LocalDateTime getTimestamp()   { return timestamp; }
    public String getDescription()        { return description; }
    public String getCounterpartyUserId() { return counterpartyUserId; }

    @Override
    public String toString() {
        String cp = counterpartyUserId != null ? " | counterparty=" + counterpartyUserId : "";
        return String.format("Txn[id=%s, type=%-12s, amount=%8.2f, status=%-7s, time=%s, desc='%s'%s]",
                transactionId, type, amount, status, timestamp.toLocalTime(), description, cp);
    }

    // ── Builder ─────────────────────────────────────────────────────────────
    public static class Builder {
        private final String transactionId;
        private final String walletId;
        private final String userId;
        private final double amount;
        private final TransactionType type;
        private TransactionStatus status = TransactionStatus.SUCCESS;
        private LocalDateTime timestamp  = LocalDateTime.now();
        private String description       = "";
        private String counterpartyUserId;

        public Builder(String transactionId, String walletId, String userId,
                       double amount, TransactionType type) {
            this.transactionId = transactionId;
            this.walletId      = walletId;
            this.userId        = userId;
            this.amount        = amount;
            this.type          = type;
        }

        public Builder status(TransactionStatus status)           { this.status = status; return this; }
        public Builder timestamp(LocalDateTime ts)                { this.timestamp = ts;  return this; }
        public Builder description(String description)            { this.description = description; return this; }
        public Builder counterpartyUserId(String counterpartyId)  { this.counterpartyUserId = counterpartyId; return this; }

        public Transaction build() { return new Transaction(this); }
    }
}
