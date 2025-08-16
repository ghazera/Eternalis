package com.example.bcrpg.wallet;

import net.minecraft.server.level.ServerPlayer;

/** Utilitaires simples utilisés par d'autres systèmes (quêtes). */
public class WalletCommandsHelper {
    public static void deposit(ServerPlayer p, long amount) {
        p.getCapability(WalletCapability.WALLET_CAP).ifPresent(w -> w.deposit(amount));
    }
}

