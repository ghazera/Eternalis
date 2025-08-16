package com.example.bcrpg.wallet;

/**
 * Interface du portefeuille de monnaie.
 */
public interface IWallet {
    long get();

    void set(long value);

    default void deposit(long amount) {
        if (amount <= 0) return;
        set(Math.addExact(get(), amount));
    }

    default boolean withdraw(long amount) {
        if (amount <= 0) return false;
        long bal = get();
        if (bal < amount) return false;
        set(bal - amount);
        return true;
    }
}

