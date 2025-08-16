package com.example.bcrpg.datareload;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.ranks.LevelsState;
import com.example.bcrpg.ranks.LevelsState.LevelEntry;
import com.example.bcrpg.ranks.RankManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;

/**
 * Charge levels.json et ré-applique les rangs au reload des datapacks.
 * Fichier attendu: data/<modid>/levels.json  (ici data/bcrpg/levels.json)
 */
public class DataReloadEvents {

    private static final Gson GSON = new GsonBuilder().create();

    @SubscribeEvent
    public void onAddReloadListener(AddReloadListenerEvent e) {
        // Rien à enregistrer : on lit lors du datapack sync pour simplicité & robustesse.
    }

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent e) {
        ResourceManager rm = e.getPlayerList().getServer().getResourceManager();
        ResourceLocation loc = new ResourceLocation(BCRpg.MODID, "levels.json");

        LevelsState loaded = new LevelsState();
        try {
            Resource res = rm.getResource(loc).orElse(null);
            if (res != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(res.open(), StandardCharsets.UTF_8))) {
                    LevelsState parsed = GSON.fromJson(reader, LevelsState.class);
                    if (parsed != null && parsed.levels != null && !parsed.levels.isEmpty()) {
                        // Tri par min_xp asc pour garantir l’ordre
                        parsed.levels.sort(Comparator.comparingLong(a -> a.min_xp));
                        loaded = parsed;
                        BCRpg.LOG.info("Chargé {} niveaux depuis {}", parsed.levels.size(), loc);
                    } else {
                        BCRpg.LOG.warn("levels.json vide ou invalide, utilisation des niveaux par défaut.");
                        loaded = defaultLevels();
                    }
                }
            } else {
                BCRpg.LOG.warn("{} absent, utilisation des niveaux par défaut.", loc);
                loaded = defaultLevels();
            }
        } catch (Exception ex) {
            BCRpg.LOG.error("Erreur au chargement de {}: {}", loc, ex.toString());
            loaded = defaultLevels();
        }

        LevelsState.set(loaded);

        // Ré-applique les rangs à tous les joueurs connectés
        MinecraftServer server = e.getPlayerList().getServer();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            sp.getCapability(com.example.bcrpg.xp.RpgXpCapability.RPG_XP_CAP).ifPresent(cap -> {
                RankManager.applyRankPrefix(sp, cap.get());
            });
        }
    }

    private LevelsState defaultLevels() {
        LevelsState s = new LevelsState();

        // Quelques niveaux par défaut (fallback) — tu utilises plutôt le levels.json fourni plus bas.
        s.levels.add(entry(0,     "neophyte",   "NÉOPHYTE",       "#8AA0FF"));
        s.levels.add(entry(1000,  "apprenti",   "APPRENTI",       "#5FD7FF"));
        s.levels.add(entry(5000,  "acolyte",    "ACOLYTE",        "#4FFF88"));
        s.levels.add(entry(15000, "veteran",    "VÉTÉRAN",        "#FFD54F"));
        s.levels.add(entry(30000, "maitre",     "MAÎTRE",         "#FF9E3D"));
        s.levels.add(entry(60000, "archonte",   "ARCHONTE",       "#FF5E57"));
        s.levels.sort(Comparator.comparingLong(a -> a.min_xp));
        return s;
    }

    private static LevelEntry entry(long minXp, String key, String fr, String colorHex) {
        LevelEntry e = new LevelEntry();
        e.min_xp = minXp;
        e.key = key;
        e.label_fr = fr;
        e.label_en = fr;
        e.color_hex = colorHex;
        return e;
    }
}

