package com.example.bcrpg.quests.board;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.quests.io.QuestDefinition;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gère la rotation automatique des quêtes:
 * - Toutes les QUEST_ROTATION_INTERVAL_TICKS (par défaut 4h)
 * - Remplace les slots NON-RACE (si option active).
 * - Incrémente rotationId (SavedData + Board)
 */
public class BoardRotationEvents {

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 1200 != 0) return; // check ~toutes les 60s

        if (!CommonConfig.QUEST_ROTATION_ENABLED.get()) return;

        var board = ServerQuestBoard.get(server);
        var state = RotationState.get(server);
        long now = server.overworld().getGameTime();

        if (state.nextRotationGameTime == 0) {
            state.nextRotationGameTime = now + CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
            state.setDirty();
            return;
        }
        if (now < state.nextRotationGameTime) return;

        // Effectue une rotation
        rotateNow(server, board, state);

        // Programme la suivante
        state.nextRotationGameTime = now + CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
        state.setDirty();
    }

    private void rotateNow(MinecraftServer server, ServerQuestBoard board, RotationState state) {
        Random rnd = new Random();
        boolean nonRaceOnly = CommonConfig.QUEST_ROTATION_REFRESH_NON_RACE_ONLY.get();

        // Liste candidates (toutes les quêtes connues)
        List<QuestDefinition> pool = new ArrayList<>(board.allQuests.values());
        if (pool.isEmpty()) return;

        int replaced = 0;
        for (int i = 0; i < board.slots.size(); i++) {
            var s = board.slots.get(i);
            QuestDefinition def = board.allQuests.get(s.questId);
            boolean isRace = def != null && def.race != null && Boolean.TRUE.equals(def.race.enabled);
            if (nonRaceOnly && isRace) continue;

            // remplace par une quête aléatoire différente
            QuestDefinition pick = def;
            int tries = 0;
            while (tries++ < 20 && (pick == null || pick.id.equals(s.questId))) {
                pick = pool.get(rnd.nextInt(pool.size()));
                if (nonRaceOnly && pick.race != null && Boolean.TRUE.equals(pick.race.enabled)) {
                    // Si on ne remplace que les non-race, on peut conserver une non-race ici; si pick est race, on continue à chercher
                    if (def == null || (def.race == null || !Boolean.TRUE.equals(def.race.enabled))) {
                        // on veut une non-race, pick est race : continue
                        pick = null;
                    }
                }
            }
            if (pick == null) continue;

            s.questId = pick.id;
            s.winnersUsed = 0;
            s.expiresGameTime = server.overworld().getGameTime() + CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
            replaced++;
        }

        // Incrémente la rotation
        state.rotationId++;
        board.rotationId = state.rotationId;
        board.setDirty();

        BCRpg.LOG.info("Quest rotation: replaced {} slots, new rotationId={}", replaced, board.rotationId);
    }
}

