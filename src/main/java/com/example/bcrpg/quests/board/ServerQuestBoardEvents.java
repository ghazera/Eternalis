package com.example.bcrpg.quests.board;

import com.example.bcrpg.config.CommonConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Ticking + reload JSON -> board.
 */
public class ServerQuestBoardEvents {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (server == null) return;
        ServerQuestBoard board = ServerQuestBoard.get(server);
        board.tickRotationIfNeeded(server);
    }

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent e) {
        var server = e.getPlayerList().getServer();
        var board = ServerQuestBoard.get(server);
        board.reloadQuests(server);

        // Si jamais aucun slot initial, effectue une rotation initiale
        if (board.slots.isEmpty()) {
            long now = server.overworld().getGameTime();
            long periodTicks = CommonConfig.ROTATION_PERIOD_MINUTES.get() * 60L * 20L;
            board.nextRotationGameTime = now + periodTicks;
            board.rotateNow(server);
        }
    }
}

