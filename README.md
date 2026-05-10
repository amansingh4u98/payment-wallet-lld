# Payment Wallet LLD

This project is a low-level design implementation of a simple payment wallet system in Java.
It models users, wallets, transactions, wallet operations, transaction history, filtering,
sorting, and transaction observers.

## What This Code Does

The system supports these wallet operations:

- Register a user
- Create one wallet per user
- Load money into a wallet
- Debit money from a wallet
- Transfer money from one user wallet to another
- View wallet balance
- View transaction history
- Sort transaction history
- Filter transaction history
- Notify observers after successful transactions

At a high level, the flow looks like this:

```text
WalletDriver
    |
    v
UserService / WalletService
    |
    +--> UserRepository
    +--> WalletRepository
    +--> TransactionRepository
    |
    v
Model objects: User, Wallet, Transaction
    |
    v
Observers: NotificationObserver, AuditLogObserver
```

## Main Components

### Driver

`main/java/com/wallet/driver/WalletDriver.java`

This is the entry point of the program. It wires together repositories and services, registers
observers, and runs test cases for wallet operations.

Example:

```java
walletService.registerObserver(new NotificationObserver());
walletService.registerObserver(new AuditLogObserver());
```

After this, every successful transaction triggers both notification and audit log observers.

### Models

The model classes represent the core domain objects.

- `User`: stores user id, name, and phone number.
- `Wallet`: stores wallet id, user id, and current balance.
- `Transaction`: stores transaction id, wallet id, user id, amount, type, status, timestamp,
  description, and optional counterparty user id.

`Transaction` uses the Builder pattern because a transaction has required fields and optional fields.
For example, `counterpartyUserId` is needed for transfers but not for normal wallet loads.

### Repositories

The repository classes act as in-memory data stores.

- `UserRepository`: stores users by user id.
- `WalletRepository`: stores wallets by user id.
- `TransactionRepository`: stores transactions by wallet id.

This is suitable for LLD demonstration, but not production. In production, these would usually be
backed by a SQL database and transactional ledger tables.

### Services

Services contain the business logic.

#### UserService

`UserService` registers users and generates user ids like `USR1`, `USR2`, and so on.

#### WalletService

`WalletService` is the main orchestrator. It handles wallet creation, load money, debit money,
transfer money, balance lookup, transaction history, sorting, filtering, and observer notification.

For example, the load money flow is:

```text
loadMoney(userId, amount, description)
    |
    v
validate amount
    |
    v
find wallet by user id
    |
    v
credit wallet balance
    |
    v
create LOAD transaction
    |
    v
save transaction
    |
    v
notify observers
```

The transfer flow is:

```text
sendMoney(fromUserId, toUserId, amount, description)
    |
    v
reject self-transfer
    |
    v
validate both users
    |
    v
find sender and receiver wallets
    |
    v
debit sender wallet
    |
    v
credit receiver wallet
    |
    v
create TRANSFER_OUT transaction for sender
    |
    v
create TRANSFER_IN transaction for receiver
    |
    v
save both transactions
    |
    v
notify observers for both transactions
```

## Design Patterns Used

### Builder Pattern

Used in `Transaction`.

Why it is used:

- A transaction has many fields.
- Some fields are optional.
- It keeps the `Transaction` object immutable after creation.
- It avoids long constructors with many parameters.

Example:

```java
Transaction txn = new Transaction.Builder(txnId, walletId, userId, amount, TransactionType.LOAD)
        .description("Wallet top-up")
        .build();
```

### Observer Pattern

Used for notification and audit logging.

`WalletService` keeps a list of observers:

```java
private final List<WalletObserver> observers = new ArrayList<>();
```

Observers are registered once:

```java
walletService.registerObserver(new NotificationObserver());
walletService.registerObserver(new AuditLogObserver());
```

After a successful transaction:

```java
notifyObservers(txn);
```

This calls:

```java
observer.onTransactionComplete(txn);
```

on each registered observer.

This keeps `WalletService` decoupled from notification, audit logging, analytics, or fraud detection.
In production, this idea often becomes event publishing through Kafka.

### Strategy Pattern

Used for transaction sorting.

Different sorting behaviors are implemented as separate strategy classes:

- `NewestFirstSortStrategy`
- `OldestFirstSortStrategy`
- `AmountHighToLowSortStrategy`
- `AmountLowToHighSortStrategy`

`WalletService` does not implement sorting logic directly. It asks the factory for the correct
strategy and then applies it.

### Factory Pattern

Used in `SortStrategyFactory`.

It converts a `SortOrder` enum into the correct sorting strategy.

Example:

```text
SortOrder.NEWEST_FIRST -> NewestFirstSortStrategy
SortOrder.AMOUNT_HIGH_TO_LOW -> AmountHighToLowSortStrategy
```

### Composite Pattern

Used for transaction filters.

`CompositeTransactionFilter` allows multiple filters to be combined. For example:

```java
TransactionFilter composite = new CompositeTransactionFilter(
        new TypeFilter(TransactionType.LOAD),
        new MinAmountFilter(1500.0)
);
```

This means:

```text
Give me transactions where:
    type is LOAD
    and amount is at least 1500
```

## Exceptions Handled

The code defines custom exceptions for common wallet failures:

- `UserNotFoundException`
- `WalletNotFoundException`
- `InsufficientBalanceException`
- `WalletLimitExceededException`
- `SelfTransferException`

These make error cases explicit and easier to explain in interviews.

## How To Run

This project does not use Maven or Gradle. You can compile and run it directly with `javac` and
`java`.

From the project root:

```bash
cd payment-wallet-lld
```

Compile:

```bash
javac -d out $(find main/java -name "*.java")
```

Run:

```bash
java -cp out com.wallet.driver.WalletDriver
```

You should see output for multiple test cases such as:

- Wallet creation
- Money load
- Debit
- Peer-to-peer transfer
- Failed debit due to insufficient balance
- Failed self-transfer
- Wallet limit validation
- Sorted and filtered transaction history
- Full wallet statement

## Interview Flow

When explaining this design in an interview, start from the requirements:

```text
We need a wallet system where users can create wallets, load money, debit money,
transfer money, and view transaction history.
```

Then identify the core entities:

```text
User
Wallet
Transaction
```

Then introduce repositories:

```text
UserRepository
WalletRepository
TransactionRepository
```

Then introduce services:

```text
UserService handles user registration.
WalletService handles wallet business logic.
```

Then discuss important validations:

- Amount must be positive.
- User must exist.
- Wallet must exist.
- User cannot transfer to self.
- Sender must have sufficient balance.
- Wallet balance cannot exceed max wallet limit.

Then discuss extensibility using patterns:

- Builder for creating immutable transactions.
- Observer for post-transaction actions.
- Strategy for sorting transaction history.
- Factory for selecting sort strategy.
- Composite for combining filters.

Finally, discuss production improvements:

- Use `BigDecimal` instead of `double` for money.
- Use UUID, ULID, Snowflake, or database-generated ids instead of in-memory counters.
- Use SQL database transactions for atomic balance and ledger updates.
- Use row-level locking or optimistic locking for concurrency control.
- Store an append-only ledger instead of only mutating wallet balance.
- Publish transaction events through Kafka using the transactional outbox pattern.
- Make notification and audit consumers idempotent.

## Important Production Notes

This is an LLD demo, not production-ready code.

The main production gaps are:

- Data is stored in memory and disappears when the program stops.
- IDs are generated using local counters.
- Balance uses `double`, which is unsafe for real money.
- There is no locking or concurrency control.
- Transfer is not protected by a real database transaction.
- Observer execution is synchronous.
- Notification failure could affect the main wallet flow.

In a real system, the wallet balance and ledger should be updated inside a database transaction.
After commit, transaction events should be published asynchronously to Kafka through an outbox table.
