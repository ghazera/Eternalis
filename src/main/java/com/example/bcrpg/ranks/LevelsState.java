package com.example.bcrpg.ranks;

import java.util.ArrayList;
import java.util.List;

/**
 * État des niveaux chargé depuis levels.json.
 * - color_hex: couleur unique "#RRGGBB"
 * - gradient : liste de couleurs (>=2) pour un dégradé
 *
 * NOTE: Tous les champs sont publics pour la (dé)sérialisation GSON.
 */
public class LevelsState {

    private static LevelsState INSTANCE = new LevelsState();

    public static void set(LevelsState state) {
        INSTANCE = (state != null) ? state : new LevelsState();
    }

    public static LevelsState get() {
        return (INSTANCE != null) ? INSTANCE : new LevelsState();
    }

    /** Liste triée par min_xp croissant (assurée côté chargement). */
    public List<LevelEntry> levels = new ArrayList<>();

    public static class LevelEntry {
        /** XP minimum requis pour atteindre ce palier. */
        public long min_xp = 0L;

        /** Identifiant technique court (ex: "neophyte"). */
        public String key;

        /** Libellé FR (ex: "[NÉOPHYTE]") – les crochets/espaces sont nettoyés côté affichage. */
        public String label_fr;

        /** Libellé EN (fallback si FR absent). */
        public String label_en;

        /** Couleur unique en hex (ex: "#FFD700"). */
        public String color_hex;

        /** Dégradé (liste d’hex) – si présent (>=2), il a priorité sur color_hex. */
        public List<String> gradient;
    }
}

