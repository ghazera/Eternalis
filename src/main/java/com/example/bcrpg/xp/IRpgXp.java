package com.example.bcrpg.xp;

/**
 * XP RPG "Etheriumy" (distinct de l'XP vanilla).
 */
public interface IRpgXp {
    long get();

    void set(long value);

    default void add(long amount) {
        if (amount <= 0) return;
        long nx = Math.addExact(get(), amount);
        set(nx);
    }
}

