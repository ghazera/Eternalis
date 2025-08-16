package com.example.bcrpg.wallet;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.SyncWalletS2C;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Implémentation du Wallet.
 */
public class Wallet implements IWallet {
    private long balance = 0;
    private ServerPlayer ownerServer; // null côté client

    public Wallet() {}

    public void attachOwner(ServerPlayer player) {
        this.ownerServer = player;
    }

    @Override
    public long get() {
        return balance;
    }

    @Override
    public void set(long value) {
        this.balance = Math.max(0, value);
        // Sync côté serveur -> client
        if (ownerServer != null) {
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> ownerServer), new SyncWalletS2C(balance));
        }
    }

    /** Utilisé côté client par le paquet S2C (pas de renvoi réseau) */
    public void setSilently(long value) {
        this.balance = Math.max(0, value);
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("balance", balance);
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        this.balance = tag.getLong("balance");
    }
}

