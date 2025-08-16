package com.example.bcrpg.xp;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.SyncRpgXpS2C;
import com.example.bcrpg.ranks.RankManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * Attache et synchronise la capability Etheriumy + met le préfixe de rang.
 */
public class RpgXpEvents {

    @SubscribeEvent
    public void onAttachCaps(AttachCapabilitiesEvent<Entity> e) {
        if (e.getObject() instanceof Player) {
            e.addCapability(RpgXpProvider.ID, new RpgXpProvider());
        }
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        Player oldP = e.getOriginal();
        Player newP = e.getEntity();
        oldP.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(oldC -> {
            newP.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(newC -> {
                newC.set(oldC.get());
            });
        });
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(cap -> {
            if (cap instanceof RpgXp impl) impl.attachOwner(sp);
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncRpgXpS2C(cap.get()));
            // Assure le bon préfixe de rang à la connexion
            RankManager.applyRankPrefix(sp, cap.get());
        });
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        sp.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(cap -> {
            if (cap instanceof RpgXp impl) impl.attachOwner(sp);
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new SyncRpgXpS2C(cap.get()));
            RankManager.applyRankPrefix(sp, cap.get());
        });
    }
}

