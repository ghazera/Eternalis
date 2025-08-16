package com.example.bcrpg.quests.log;

import java.util.HashMap;
import java.util.Map;

/** Données de quêtes d’un joueur (stockées dans le PersistentData). */
public class QuestLogData {

    /** Instance de quête active (clé: instanceId). */
    public static class Instance {
        /** Identifiant unique de l’instance (clé de la map active). */
        public String instanceId;
        /** Identifiant de la quête (définition). */
        public String questId;

        /** Mode d’engagement (solo/coop/race). */
        public String enlist;
        /** Groupe coop courant (si coop). */
        public String partyId;

        /** Progression simple (pour les quêtes “count”). */
        public int progress;
        /** Index de l’étape courante (>=0). */
        public int stepIndex;

        /** Temps de jeu (ticks) au moment d’acceptation. */
        public long acceptedGameTime;
        /** Deadline en ticks de jeu (0 = pas de limite). */
        public long deadlineGameTime;

        /** Etat runtime: ACTIVE/FAILED/EXPIRED/CLAIMED/... */
        public String state = "ACTIVE";

        public Instance() {}
        public Instance(String instanceId, String questId) {
            this.instanceId = instanceId;
            this.questId = questId;
        }
    }

    /** Alias de compatibilité pour l’ancien code. */
    public static class InProgress extends Instance {
        public InProgress() { super(); }
        public InProgress(String instanceId, String questId) { super(instanceId, questId); }
    }

    /** Quêtes actives : instanceId -> Instance */
    public final Map<String, Instance> active = new HashMap<>();

    /** Rotation dans laquelle une quête (par questId) a été complétée : questId -> rotationId */
    public final Map<String, Integer> lastCompletedRotation = new HashMap<>();

    /** Timestamp (ms epoch) de dernière complétion : questId -> timeMs */
    public final Map<String, Long> lastCompletedAtMs = new HashMap<>();
}

