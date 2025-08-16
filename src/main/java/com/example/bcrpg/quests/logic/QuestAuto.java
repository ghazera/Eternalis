package com.example.bcrpg.quests.logic;

import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogData;
import com.example.bcrpg.quests.log.QuestLogProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Auto-validation serveur d’une quête quand ses objectifs sont atteints.
 * NB: On accepte à la fois Instance et (ancien alias) InProgress pour éviter toute
 *     casse résiduelle pendant le refactor.
 */
public final class QuestAuto {
    private QuestAuto() {}

    /**
     * Version moderne (Instance).
     */
    public static void tryComplete(ServerPlayer sp,
                                   ServerLevel level,
                                   ServerQuestBoard board,
                                   QuestLogData log,
                                   QuestDefinition def,
                                   QuestLogData.Instance in) {
        if (sp == null || level == null || board == null || log == null || def == null || in == null) return;

        // Déjà réclamée ?
        if ("CLAIMED".equalsIgnoreCase(String.valueOf(in.state))) return;

        boolean done = false;

        // Heuristique simple :
        // - s'il y a des steps: terminé si stepIndex >= nombre d'étapes
        // - sinon, sur les quêtes "count/gather", on laisse QuestProgressEvents pousser stepIndex au-delà
        if (def.steps == null || def.steps.isEmpty()) {
            // Pas d'étapes: on n’auto-termine pas ici sans signal explicite des events
            // (la logique de progression met généralement stepIndex à la fin).
            done = in.stepIndex > 0; // tolérant: si la progression a validé au moins 1 étape logique
        } else {
            done = in.stepIndex >= def.steps.size();
        }

        if (!done) return;

        // Marquer comme "CLAIMED" + historiser
        in.state = "CLAIMED";
        try { log.lastCompletedAtMs.put(def.id, System.currentTimeMillis()); } catch (Throwable ignored) {}
        try { log.lastCompletedRotation.put(def.id, board.rotationId); } catch (Throwable ignored) {}

        // Sortir cette instance des actives
        if (in.instanceId != null && !in.instanceId.isEmpty()) {
            log.active.remove(in.instanceId);
        } else {
            // Sécurité si la clé n’était pas renseignée
            log.active.values().removeIf(v -> v == in);
        }

        // Persister
        QuestLogProvider.set(sp, log);

        // Ici tu peux (plus tard) envoyer le toast/son côté client via ton paquet S2C,
        // ex: Net.CHANNEL.sendTo(new ShowQuestToastS2C(Type.COMPLETED, def.title), sp.connection.connection, ...);
    }

    /**
     * Surcharge de compat pour l’ancien alias InProgress (hérite de Instance).
     */
    public static void tryComplete(ServerPlayer sp,
                                   ServerLevel level,
                                   ServerQuestBoard board,
                                   QuestLogData log,
                                   QuestDefinition def,
                                   QuestLogData.InProgress in) {
        tryComplete(sp, level, board, log, def, (QuestLogData.Instance) in);
    }
}

