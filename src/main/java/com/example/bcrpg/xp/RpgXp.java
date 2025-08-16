package com.example.bcrpg.xp;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.SyncRpgXpS2C;
import com.example.bcrpg.ranks.RankManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

/**
 * Implémentation Etheriumy.
 * Met à jour le scoreboard (préfixe) quand la valeur change côté serveur.
 */
public class RpgXp implements IRpgXp {
    private long xp = 0;
    private ServerPlayer ownerServer; // null côté client

    public void attachOwner(ServerPlayer sp) {
        this.ownerServer = sp;
    }

    @Override
    public long get() {
        return xp;
    }

    @Override
    public void set(long value) {
        this.xp = Math.max(0, value);
        if (ownerServer != null) {
            // Sync client
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> ownerServer), new SyncRpgXpS2C(xp));
            // Met à jour le rang (scoreboard)
            RankManager.applyRankPrefix(ownerServer, xp);
        }
    }

    /** Côté client uniquement (pas de renvoi réseau) */
    public void setSilently(long value) {
        this.xp = Math.max(0, value);
    }

    public CompoundTag saveNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("xp", xp);
        return tag;
    }

    public void loadNBT(CompoundTag tag) {
        this.xp = tag.getLong("xp");
    }
}

