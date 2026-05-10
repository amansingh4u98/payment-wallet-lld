package com.wallet.driver;

import com.wallet.enums.SortOrder;
import com.wallet.enums.TransactionType;
import com.wallet.model.Transaction;
import com.wallet.model.User;
import com.wallet.observer.AuditLogObserver;
import com.wallet.observer.NotificationObserver;
import com.wallet.exception.InsufficientBalanceException;
import com.wallet.exception.SelfTransferException;
import com.wallet.exception.WalletLimitExceededException;
import com.wallet.repository.TransactionRepository;
import com.wallet.repository.UserRepository;
import com.wallet.repository.WalletRepository;
import com.wallet.service.UserService;
import com.wallet.service.WalletService;
import com.wallet.strategy.*;
import com.wallet.strategy.CompositeTransactionFilter;
import com.wallet.strategy.MinAmountFilter;
import com.wallet.strategy.TransactionFilter;
import com.wallet.strategy.TypeFilter;

import java.util.List;

public class WalletDriver {

    // ── Dependency wiring ────────────────────────────────────────────────────
    private static final UserRepository        userRepo   = new UserRepository();
    private static final WalletRepository      walletRepo = new WalletRepository();
    private static final TransactionRepository txnRepo    = new TransactionRepository();

    private static final UserService   userService   = new UserService(userRepo);
    private static final WalletService walletService = new WalletService(walletRepo, txnRepo, userRepo);

    public static void main(String[] args) {
        // Register observers once — all subsequent transactions notify them
        walletService.registerObserver(new NotificationObserver());
        walletService.registerObserver(new AuditLogObserver());

        testTC1_CreateWalletAndLoadMoney();
        testTC2_DebitMoney();
        testTC3_PeerToPeerTransfer();
        testTC4_InsufficientBalanceOnDebit();
        testTC5_InsufficientBalanceOnTransfer();
        testTC6_SelfTransferRejected();
        testTC7_WalletLimitExceeded();
        testTC8_SortByNewestFirst();
        testTC9_SortByAmountHighToLow();
        testTC10_FilterByTransactionType();
        testTC11_CompositeFilterTypeAndMinAmount();
        testTC12_FullStatementPrint();
    }

    // ── TC1: create wallet + load money ─────────────────────────────────────
    private static void testTC1_CreateWalletAndLoadMoney() {
        sep("TC1: Create wallet and load money");
        User alice = userService.registerUser("Alice", "9876543210");
        walletService.createWallet(alice.getUserId());
        walletService.loadMoney(alice.getUserId(), 5000.0, "Salary credit");

        double balance = walletService.getBalance(alice.getUserId());
        assert balance == 5000.0 : "FAIL: Expected 5000.0, got " + balance;
        ok("Balance after load: ₹" + balance);
    }

    // ── TC2: debit money (order payment) ────────────────────────────────────
    private static void testTC2_DebitMoney() {
        sep("TC2: Debit money for order payment");
        User bob = userService.registerUser("Bob", "9123456789");
        walletService.createWallet(bob.getUserId());
        walletService.loadMoney(bob.getUserId(), 3000.0, "Top-up");
        walletService.debitMoney(bob.getUserId(), 1200.0, "Order #FK-101");

        double balance = walletService.getBalance(bob.getUserId());
        assert balance == 1800.0 : "FAIL: Expected 1800.0, got " + balance;
        ok("Balance after debit: ₹" + balance);
    }

    // ── TC3: peer-to-peer transfer ───────────────────────────────────────────
    private static void testTC3_PeerToPeerTransfer() {
        sep("TC3: Peer-to-peer transfer");
        User charlie = userService.registerUser("Charlie", "9000000001");
        User diana   = userService.registerUser("Diana",   "9000000002");
        walletService.createWallet(charlie.getUserId());
        walletService.createWallet(diana.getUserId());

        walletService.loadMoney(charlie.getUserId(), 2000.0, "Top-up");
        walletService.sendMoney(charlie.getUserId(), diana.getUserId(), 800.0, "Split dinner");

        assert walletService.getBalance(charlie.getUserId()) == 1200.0 : "FAIL: Charlie balance wrong";
        assert walletService.getBalance(diana.getUserId())   == 800.0  : "FAIL: Diana balance wrong";
        ok("Charlie: ₹1200.0 | Diana: ₹800.0");
    }

    // ── TC4: debit rejected when balance insufficient ────────────────────────
    private static void testTC4_InsufficientBalanceOnDebit() {
        sep("TC4: Debit rejected — insufficient balance");
        User eve = userService.registerUser("Eve", "9000000003");
        walletService.createWallet(eve.getUserId());
        walletService.loadMoney(eve.getUserId(), 300.0, "Top-up");

        try {
            walletService.debitMoney(eve.getUserId(), 1000.0, "Big purchase");
            fail("Expected InsufficientBalanceException");
        } catch (InsufficientBalanceException e) {
            ok("Caught: " + e.getMessage());
        }
        assert walletService.getBalance(eve.getUserId()) == 300.0 : "FAIL: Balance should be unchanged";
    }

    // ── TC5: transfer rejected when sender balance insufficient ──────────────
    private static void testTC5_InsufficientBalanceOnTransfer() {
        sep("TC5: Transfer rejected — insufficient balance");
        User frank = userService.registerUser("Frank", "9000000004");
        User grace = userService.registerUser("Grace", "9000000005");
        walletService.createWallet(frank.getUserId());
        walletService.createWallet(grace.getUserId());
        walletService.loadMoney(frank.getUserId(), 100.0, "Top-up");

        try {
            walletService.sendMoney(frank.getUserId(), grace.getUserId(), 500.0, "Rent");
            fail("Expected InsufficientBalanceException");
        } catch (InsufficientBalanceException e) {
            ok("Caught: " + e.getMessage());
        }
        // Both balances must be unchanged — atomicity check
        assert walletService.getBalance(frank.getUserId()) == 100.0 : "FAIL: Frank balance should be unchanged";
        assert walletService.getBalance(grace.getUserId()) == 0.0   : "FAIL: Grace balance should be unchanged";
    }

    // ── TC6: self-transfer rejected ──────────────────────────────────────────
    private static void testTC6_SelfTransferRejected() {
        sep("TC6: Self-transfer rejected");
        User hank = userService.registerUser("Hank", "9000000006");
        walletService.createWallet(hank.getUserId());
        walletService.loadMoney(hank.getUserId(), 1000.0, "Top-up");

        try {
            walletService.sendMoney(hank.getUserId(), hank.getUserId(), 500.0, "To myself");
            fail("Expected SelfTransferException");
        } catch (SelfTransferException e) {
            ok("Caught: " + e.getMessage());
        }
    }

    // ── TC7: wallet limit exceeded ───────────────────────────────────────────
    private static void testTC7_WalletLimitExceeded() {
        sep("TC7: Wallet RBI limit exceeded");
        User iris = userService.registerUser("Iris", "9000000007");
        walletService.createWallet(iris.getUserId());
        walletService.loadMoney(iris.getUserId(), 90_000.0, "Initial");

        try {
            walletService.loadMoney(iris.getUserId(), 20_000.0, "Overflow load");
            fail("Expected WalletLimitExceededException");
        } catch (WalletLimitExceededException e) {
            ok("Caught: " + e.getMessage());
        }
        assert walletService.getBalance(iris.getUserId()) == 90_000.0 : "FAIL: Balance should stay at 90000";
    }

    // ── TC8: sort by newest first ────────────────────────────────────────────
    private static void testTC8_SortByNewestFirst() {
        sep("TC8: Transaction history sorted newest first");
        User jack = userService.registerUser("Jack", "9000000008");
        walletService.createWallet(jack.getUserId());
        walletService.loadMoney(jack.getUserId(), 1000.0, "Load 1");
        walletService.loadMoney(jack.getUserId(), 500.0, "Load 2");
        walletService.debitMoney(jack.getUserId(), 200.0, "Order A");

        List<Transaction> history = walletService.getTransactionHistory(jack.getUserId(), SortOrder.NEWEST_FIRST);
        assert history.size() == 3 : "FAIL: Expected 3 transactions";
        // Most recent should be first
        assert history.get(0).getDescription().equals("Order A") : "FAIL: Newest should be Order A";
        ok("Newest first order verified. Count: " + history.size());
        history.forEach(t -> System.out.printf("    %s%n", t));
    }

    // ── TC9: sort by amount high to low ─────────────────────────────────────
    private static void testTC9_SortByAmountHighToLow() {
        sep("TC9: Sort by amount high to low");
        User kate = userService.registerUser("Kate", "9000000009");
        walletService.createWallet(kate.getUserId());
        walletService.loadMoney(kate.getUserId(), 5000.0, "Big load");
        walletService.loadMoney(kate.getUserId(), 200.0,  "Small load");
        walletService.debitMoney(kate.getUserId(), 1500.0, "Mid debit");

        List<Transaction> history = walletService.getTransactionHistory(kate.getUserId(), SortOrder.AMOUNT_HIGH_TO_LOW);
        assert history.get(0).getAmount() >= history.get(history.size() - 1).getAmount()
                : "FAIL: Should be high to low";
        ok("High-to-low order verified:");
        history.forEach(t -> System.out.printf("    ₹%.2f — %s%n", t.getAmount(), t.getDescription()));
    }

    // ── TC10: filter by transaction type ────────────────────────────────────
    private static void testTC10_FilterByTransactionType() {
        sep("TC10: Filter history by transaction type LOAD");
        User leo = userService.registerUser("Leo", "9000000010");
        walletService.createWallet(leo.getUserId());
        walletService.loadMoney(leo.getUserId(), 2000.0, "Load A");
        walletService.loadMoney(leo.getUserId(), 1000.0, "Load B");
        walletService.debitMoney(leo.getUserId(), 300.0, "Debit X");

        TransactionFilter loadFilter = new TypeFilter(TransactionType.LOAD);
        List<Transaction> loads = walletService.getTransactionHistory(leo.getUserId(), SortOrder.NEWEST_FIRST, loadFilter);
        assert loads.size() == 2 : "FAIL: Expected 2 LOAD transactions, got " + loads.size();
        assert loads.stream().allMatch(t -> t.getType() == TransactionType.LOAD) : "FAIL: Non-LOAD txn in results";
        ok("Filtered to " + loads.size() + " LOAD transactions");
    }

    // ── TC11: composite filter (type + min amount) ───────────────────────────
    private static void testTC11_CompositeFilterTypeAndMinAmount() {
        sep("TC11: Composite filter — LOAD + amount >= 1500");
        User mia = userService.registerUser("Mia", "9000000011");
        walletService.createWallet(mia.getUserId());
        walletService.loadMoney(mia.getUserId(), 3000.0, "Big load");
        walletService.loadMoney(mia.getUserId(), 500.0,  "Small load");
        walletService.debitMoney(mia.getUserId(), 2000.0, "Big debit");

        TransactionFilter composite = new CompositeTransactionFilter(
                new TypeFilter(TransactionType.LOAD),
                new MinAmountFilter(1500.0)
        );
        List<Transaction> result = walletService.getTransactionHistory(mia.getUserId(), SortOrder.NEWEST_FIRST, composite);
        assert result.size() == 1 : "FAIL: Expected 1 matching transaction, got " + result.size();
        assert result.get(0).getAmount() == 3000.0 : "FAIL: Expected 3000.0 amount";
        ok("Composite filter: 1 LOAD >= ₹1500 found — amount: ₹" + result.get(0).getAmount());
    }

    // ── TC12: full statement print ───────────────────────────────────────────
    private static void testTC12_FullStatementPrint() {
        sep("TC12: Full wallet statement");
        User noah = userService.registerUser("Noah", "9000000012");
        walletService.createWallet(noah.getUserId());
        walletService.loadMoney(noah.getUserId(), 5000.0, "Salary");
        walletService.debitMoney(noah.getUserId(), 1200.0, "Flipkart order");
        walletService.debitMoney(noah.getUserId(), 300.0,  "Recharge");
        walletService.printStatement(noah.getUserId());
        ok("Statement printed above");
    }

    // ── Helpers ──────────────────────────────────────────────────────────────
    private static void sep(String title) {
        System.out.println("\n" + "═".repeat(58));
        System.out.println("  " + title);
        System.out.println("═".repeat(58));
    }

    private static void ok(String msg)   { System.out.println("✔ PASS: " + msg + "\n"); }
    private static void fail(String msg) { System.out.println("✘ FAIL: " + msg); }
}
