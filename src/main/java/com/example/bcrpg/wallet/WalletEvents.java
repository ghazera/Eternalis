package com.example.bcrpg.wallet;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.SyncWalletS2C;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Gestion des événements pour attacher/sauvegarder/synchroniser la capability Wallet.
 */
public class WalletEvents {

    @SubscribeEvent
    public void onAttachCapsEntity(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(WalletProvider.ID, new WalletProvider());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        // Copie la capability au respawn/changement de dimension
        Player original = event.getOriginal();
        Player clone = event.getEntity();
        original.getCapability(WalletCapability.WALLET_CAP).ifPresent(oldCap -> {
            clone.getCapability(WalletCapability.WALLET_CAP).ifPresent(newCap -> {
                newCap.set(oldCap.get());
            });
        });
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(WalletCapability.WALLET_CAP).ifPresent(cap -> {
            // Attache owner pour sync automatique lors des modifications
            if (cap instanceof Wallet w) w.attachOwner(sp);
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncWalletS2C(cap.get()));
            BCRpg.LOG.info("[Eternalis] Sync Wallet à la connexion pour {}", sp.getGameProfile().getName());
        });
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(WalletCapability.WALLET_CAP).ifPresent(cap -> {
            if (cap instanceof Wallet w) w.attachOwner(sp);
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncWalletS2C(cap.get()));
        });
    }
}

