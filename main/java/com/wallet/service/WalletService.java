package com.wallet.service;

import com.wallet.enums.SortOrder;
import com.wallet.enums.TransactionType;
import com.wallet.exception.SelfTransferException;
import com.wallet.model.Transaction;
import com.wallet.model.User;
import com.wallet.model.Wallet;
import com.wallet.observer.WalletObserver;
import com.wallet.repository.TransactionRepository;
import com.wallet.repository.UserRepository;
import com.wallet.repository.WalletRepository;
import com.wallet.strategy.SortStrategyFactory;
import com.wallet.strategy.TransactionFilter;
import com.wallet.strategy.TransactionSortStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * WalletService orchestrates all wallet operations.
 *
 * Patterns used:
 *  - Observer : notifies registered observers after each transaction
 *  - Strategy : delegates sorting to TransactionSortStrategy
 *  - Factory  : uses SortStrategyFactory to resolve strategy from SortOrder enum
 *  - Composite: filters chain via CompositeTransactionFilter (used by caller)
 */
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final List<WalletObserver> observers = new ArrayList<>();

    private int txnIdCounter  = 1;
    private int walletIdCounter = 1;

    public WalletService(WalletRepository walletRepository,
                         TransactionRepository transactionRepository,
                         UserRepository userRepository) {
        this.walletRepository       = walletRepository;
        this.transactionRepository  = transactionRepository;
        this.userRepository         = userRepository;
    }

    // ── Observer management ─────────────────────────────────────────────────
    public void registerObserver(WalletObserver observer) {
        observers.add(observer);
    }

    private void notifyObservers(Transaction txn) {
        observers.forEach(o -> o.onTransactionComplete(txn));
    }

    // ── Wallet creation ──────────────────────────────────────────────────────
    public Wallet createWallet(String userId) {
        userRepository.findById(userId); // validate user exists
        if (walletRepository.existsForUser(userId)) {
            throw new IllegalStateException("Wallet already exists for user: " + userId);
        }
        String walletId = "WLT" + walletIdCounter++;
        Wallet wallet = new Wallet(walletId, userId, 0.0);
        walletRepository.save(wallet);
        System.out.printf("[WalletService] Wallet created: %s for user: %s%n", walletId, userId);
        return wallet;
    }

    // ── Load money ───────────────────────────────────────────────────────────
    public Transaction loadMoney(String userId, double amount, String description) {
        validateAmount(amount);
        Wallet wallet = walletRepository.findByUserId(userId);
        wallet.credit(amount);

        Transaction txn = new Transaction.Builder(nextTxnId(), wallet.getWalletId(), userId, amount, TransactionType.LOAD)
                .description(description.isBlank() ? "Wallet top-up" : description)
                .build();

        transactionRepository.save(txn);
        notifyObservers(txn);

        System.out.printf("[WalletService] Loaded ₹%.2f for user %s. New balance: ₹%.2f%n",
                amount, userId, wallet.getBalance());
        return txn;
    }

    // ── Send money (peer-to-peer transfer) ───────────────────────────────────
    public void sendMoney(String fromUserId, String toUserId, double amount, String description) {
        if (fromUserId.equals(toUserId)) throw new SelfTransferException(fromUserId);
        validateAmount(amount);

        // Validate both users exist before touching balances
        userRepository.findById(fromUserId);
        userRepository.findById(toUserId);

        Wallet fromWallet = walletRepository.findByUserId(fromUserId);
        Wallet toWallet   = walletRepository.findByUserId(toUserId);

        // Atomic: debit first, then credit. Both must succeed.
        fromWallet.debit(amount);
        toWallet.credit(amount);

        String desc = description.isBlank() ? "Transfer" : description;

        Transaction debitTxn = new Transaction.Builder(nextTxnId(), fromWallet.getWalletId(), fromUserId, amount, TransactionType.TRANSFER_OUT)
                .description(desc)
                .counterpartyUserId(toUserId)
                .build();

        Transaction creditTxn = new Transaction.Builder(nextTxnId(), toWallet.getWalletId(), toUserId, amount, TransactionType.TRANSFER_IN)
                .description(desc)
                .counterpartyUserId(fromUserId)
                .build();

        transactionRepository.save(debitTxn);
        transactionRepository.save(creditTxn);
        notifyObservers(debitTxn);
        notifyObservers(creditTxn);

        System.out.printf("[WalletService] ₹%.2f transferred from %s → %s%n", amount, fromUserId, toUserId);
    }

    // ── Debit (order payment) ────────────────────────────────────────────────
    public Transaction debitMoney(String userId, double amount, String description) {
        validateAmount(amount);
        Wallet wallet = walletRepository.findByUserId(userId);
        wallet.debit(amount);

        Transaction txn = new Transaction.Builder(nextTxnId(), wallet.getWalletId(), userId, amount, TransactionType.DEBIT)
                .description(description.isBlank() ? "Payment" : description)
                .build();

        transactionRepository.save(txn);
        notifyObservers(txn);

        System.out.printf("[WalletService] Debited ₹%.2f from user %s. New balance: ₹%.2f%n",
                amount, userId, wallet.getBalance());
        return txn;
    }

    // ── Balance ──────────────────────────────────────────────────────────────
    public double getBalance(String userId) {
        return walletRepository.findByUserId(userId).getBalance();
    }

    // ── Transaction history with sort + filter ───────────────────────────────
    public List<Transaction> getTransactionHistory(String userId, SortOrder sortOrder, TransactionFilter filter) {
        Wallet wallet = walletRepository.findByUserId(userId);
        List<Transaction> txns = transactionRepository.findByWalletId(wallet.getWalletId());

        // Apply filter (may be null = no filter)
        if (filter != null) {
            txns = filter.filter(txns);
        }

        // Apply sort strategy via factory
        TransactionSortStrategy strategy = SortStrategyFactory.resolve(sortOrder);
        return strategy.sort(txns);
    }

    /** Overload: no filter, just sort */
    public List<Transaction> getTransactionHistory(String userId, SortOrder sortOrder) {
        return getTransactionHistory(userId, sortOrder, null);
    }

    // ── Statement print ──────────────────────────────────────────────────────
    public void printStatement(String userId) {
        User user = userRepository.findById(userId);
        double balance = getBalance(userId);
        List<Transaction> history = getTransactionHistory(userId, SortOrder.NEWEST_FIRST);

        System.out.printf("%n═══ Wallet Statement: %s (%s) ═══%n", user.getName(), userId);
        System.out.printf("Current Balance: ₹%.2f%n", balance);
        System.out.printf("Transactions (%d):%n", history.size());
        history.forEach(t -> System.out.printf("  %s%n", t));
        System.out.println("═".repeat(55));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private String nextTxnId() { return "TXN" + txnIdCounter++; }

    private void validateAmount(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive, got: " + amount);
    }
}
