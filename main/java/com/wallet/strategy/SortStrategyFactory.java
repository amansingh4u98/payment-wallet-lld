package com.wallet.strategy;

import com.wallet.enums.SortOrder;

/**
 * Factory pattern: decouples strategy resolution from the caller.
 *
 * Interviewer question: "How does WalletService know which sort strategy to use?"
 * Answer: It doesn't — SortStrategyFactory does. WalletService depends only on
 * the TransactionSortStrategy interface, not on any concrete class.
 * Adding a new SortOrder requires: (1) new enum constant, (2) new strategy class,
 * (3) one line in this factory — zero changes in WalletService.
 */
public class SortStrategyFactory {

    private SortStrategyFactory() {}

    public static TransactionSortStrategy resolve(SortOrder order) {
        switch (order) {
            case NEWEST_FIRST:       return new NewestFirstSortStrategy();
            case OLDEST_FIRST:       return new OldestFirstSortStrategy();
            case AMOUNT_HIGH_TO_LOW: return new AmountHighToLowSortStrategy();
            case AMOUNT_LOW_TO_HIGH: return new AmountLowToHighSortStrategy();
            default: throw new IllegalArgumentException("Unknown sort order: " + order);
        }
    }
}
