package com.example.bcrpg.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Config commune Eternalis.
 * On conserve les anciennes clés utilisées par ServerQuestBoard/Events (compat),
 * et on ajoute les nouvelles clés de la rotation v2.
 */
public class CommonConfig {
    public static final ForgeConfigSpec SPEC;

    /* ---------- Récompenses / économie ---------- */
    public static final ForgeConfigSpec.DoubleValue MONEY_REWARD_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue XP_REWARD_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue SHOP_PRICE_MULTIPLIER;

    /* ---------- Quêtes (général) ---------- */
    public static final ForgeConfigSpec.IntValue MAX_ACTIVE_QUESTS_PER_PLAYER;
    public static final ForgeConfigSpec.IntValue DEFAULT_COOP_MAX;
    public static final ForgeConfigSpec.IntValue TRAVEL_DEFAULT_RADIUS;

    /* ---------- Rotation (v2, nouvel event BoardRotationEvents) ---------- */
    public static final ForgeConfigSpec.BooleanValue QUEST_ROTATION_ENABLED;
    public static final ForgeConfigSpec.LongValue QUEST_ROTATION_INTERVAL_TICKS; // 4h par défaut
    public static final ForgeConfigSpec.BooleanValue QUEST_ROTATION_REFRESH_NON_RACE_ONLY;

    /* ---------- Compat anciennes clés attendues par ServerQuestBoard ---------- */
    // Taille du board (pour l’initialisation et certains affichages)
    public static final ForgeConfigSpec.IntValue BOARD_SIZE;                 // défaut 15
    // Pour une rotation "batch" partielle (si utilisée dans ton implémentation legacy)
    public static final ForgeConfigSpec.IntValue ROTATION_BATCH_PERCENT;     // défaut 33 (% des quêtes remplacées)
    // Période de rotation en minutes (legacy) — garde cohérent avec 4h
    public static final ForgeConfigSpec.IntValue ROTATION_PERIOD_MINUTES;    // défaut 240
    // Cooldown pour refaire la même quête (legacy) — distinct de "rotationId"
    public static final ForgeConfigSpec.IntValue QUEST_COOLDOWN_HOURS;       // défaut 24
    // Refill immédiat des courses (RACE) lorsqu’un slot est épuisé (legacy)
    public static final ForgeConfigSpec.BooleanValue RACE_IMMEDIATE_REFILL;  // défaut true

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        /* --- Rewards --- */
        b.push("rewards");
        MONEY_REWARD_MULTIPLIER = b.defineInRange("moneyRewardMultiplier", 1.0, 0.0, 100.0);
        XP_REWARD_MULTIPLIER    = b.defineInRange("xpRewardMultiplier",    1.0, 0.0, 100.0);
        SHOP_PRICE_MULTIPLIER   = b.defineInRange("shopPriceMultiplier",   1.0, 0.0, 100.0);
        b.pop();

        /* --- Quests general --- */
        b.push("quests");
        MAX_ACTIVE_QUESTS_PER_PLAYER = b.defineInRange("maxActivePerPlayer", 5, 1, 100);
        DEFAULT_COOP_MAX             = b.defineInRange("defaultCoopMax", 4, 1, 20);
        TRAVEL_DEFAULT_RADIUS        = b.defineInRange("travelDefaultRadius", 12, 1, 128);
        b.pop();

        /* --- Rotation v2 --- */
        b.push("rotation");
        QUEST_ROTATION_ENABLED               = b.define("enabled", true);
        // 4h = 4 * 60 * 60 * 20 = 288000 ticks
        QUEST_ROTATION_INTERVAL_TICKS        = b.defineInRange("intervalTicks", 288000L, 1200L, 10_000_000L);
        // true: ne remplace pas les RACE durant les rotations périodiques
        QUEST_ROTATION_REFRESH_NON_RACE_ONLY = b.define("refreshNonRaceOnly", true);
        b.pop();

        /* --- Compat legacy (utilisée par ServerQuestBoard / Events) --- */
        b.push("legacyBoard");
        BOARD_SIZE               = b.defineInRange("boardSize", 15, 1, 100);
        ROTATION_BATCH_PERCENT   = b.defineInRange("rotationBatchPercent", 33, 1, 100);
        ROTATION_PERIOD_MINUTES  = b.defineInRange("rotationPeriodMinutes", 240, 1, 10080); // 1 minute à 7 jours
        QUEST_COOLDOWN_HOURS     = b.defineInRange("questCooldownHours", 24, 0, 168);       // 0 à 7 jours
        RACE_IMMEDIATE_REFILL    = b.define("raceImmediateRefill", true);
        b.pop();

        SPEC = b.build();
    }
}

