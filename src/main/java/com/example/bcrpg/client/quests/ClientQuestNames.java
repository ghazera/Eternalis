package com.example.bcrpg.client.quests;

import com.example.bcrpg.network.SyncBoardS2C;

import java.util.HashMap;
import java.util.Map;

/** Petit cache client: id -> joli titre (servi par le serveur). */
public final class ClientQuestNames {
    private ClientQuestNames() {}
    private static final Map<String, String> TITLES = new HashMap<>();
    private static int lastRotationId = -1;

    public static void acceptBoard(SyncBoardS2C pkt) {
        if (lastRotationId != pkt.rotationId) {
            TITLES.clear();
            lastRotationId = pkt.rotationId;
        }
        for (var s : pkt.slots) {
            if (s.questId != null && !s.questId.isEmpty() && s.title != null && !s.title.isEmpty()) {
                TITLES.put(s.questId, s.title);
            }
        }
        // si l’écran est ouvert, libre à lui de relire ce cache (pas de hard dep ici)
    }

    public static String title(String questId) {
        return TITLES.getOrDefault(questId, questId);
    }
}

