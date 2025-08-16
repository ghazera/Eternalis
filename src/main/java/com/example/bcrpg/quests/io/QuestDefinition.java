package com.example.bcrpg.quests.io;

import java.util.ArrayList;
import java.util.List;

/**
 * Définition JSON d'une quête (data/bc_rpg/quests/*.json)
 * Champs "souples": si absents, valeurs par défaut sûres.
 */
public class QuestDefinition {
    public String id;
    public String title;
    public String desc;

    // Mode d'inscription: "solo" ou "coop"
    public String enlist = "solo";
    public Integer coop_max; // défaut via config

    // Course (race)
    public Race race;

    // Timer global (s)
    public Integer time_limit_seconds;

    // Réutilisable
    public Boolean reusable = false;
    public Integer reusable_cooldown_seconds = 0;

    // Steps (si vide: peut utiliser (type,target,count) à plat)
    public List<Step> steps = new ArrayList<>();

    // Raccourcis (simple quête 1 étape)
    public String type;
    public String target;
    public List<String> targets;
    public Integer count;
    public String biome;
    public String structure;
    public Pos pos;
    public Integer radius;
    public String dimension;

    // Récompense
    public Reward reward = new Reward();

    // Tirage/rotation
    public Double weight = 1.0;
    public List<String> tags = new ArrayList<>();

    // Aides internes
    public static class Race {
        public Boolean enabled = false;
        public Integer winner_slots = 1;
        public String grant_on = "claim"; // "event" ou "claim"
    }
    public static class Pos { public int x; public int y; public int z; }
    public static class Reward {
        public long money = 0;
        public long xp = 0; // Etheriumy
        public List<ItemStackSpec> items = new ArrayList<>();
    }
    public static class ItemStackSpec {
        public String id;
        public int count = 1;
    }

    public static class Step {
        public String type; // kill/mine/gather/travel/biome/structure
        public String title;
        public List<String> targets; // kill/mine
        public String target;        // kill/mine (1 cible)
        public Integer count;        // kill/mine
        public String biome;         // biome
        public String structure;     // structure
        public Pos pos;              // travel
        public Integer radius;       // travel
        public String dimension;     // for travel/structure
        public Integer step_time_limit_seconds; // override

        // Contexte
        public Context context;
    }
    public static class Context {
        public String biome;
        public String structure;
        public String dimension;
        public Integer radiusArea;
    }
}

