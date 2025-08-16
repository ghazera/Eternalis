package com.example.bcrpg.quests.io;

import com.example.bcrpg.BCRpg;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Charge toutes les quêtes depuis data/bc_rpg/quests/*.json
 */
public class QuestJsonLoader {
    private static final Gson GSON = new GsonBuilder().create();

    public static Map<String, QuestDefinition> loadAll(ResourceManager rm) {
        Map<String, QuestDefinition> out = new HashMap<>();
        try {
            Map<ResourceLocation, Resource> candidates = new HashMap<>();
            rm.listResources("quests", path -> path.getPath().endsWith(".json"))
              .forEach((loc, res) -> candidates.put(loc, res));

            for (var entry : candidates.entrySet()) {
                ResourceLocation loc = entry.getKey();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8))) {
                    QuestDefinition q = GSON.fromJson(r, QuestDefinition.class);
                    if (q == null || (q.id == null || q.id.isEmpty())) {
                        BCRpg.LOG.warn("Quête invalide {} (id manquant), ignorée.", loc);
                        continue;
                    }
                    normalize(q);
                    out.put(q.id, q);
                } catch (Exception ex) {
                    BCRpg.LOG.warn("Erreur lecture {}: {}", loc, ex.toString());
                }
            }
            BCRpg.LOG.info("Quêtes chargées: {}", out.size());
        } catch (Exception e) {
            BCRpg.LOG.error("Erreur chargement des quêtes: {}", e.toString());
        }
        return out;
    }

    private static void normalize(QuestDefinition q) {
        if (q.enlist == null) q.enlist = "solo";
        if (q.race == null) q.race = new QuestDefinition.Race();
        if (q.reusable == null) q.reusable = false;
        if (q.weight == null) q.weight = 1.0;

        // Si pas de steps mais champs à plat -> crée une step unique
        if (q.steps == null) q.steps = new ArrayList<>();
        if (q.steps.isEmpty() && q.type != null) {
            QuestDefinition.Step s = new QuestDefinition.Step();
            s.type = q.type;
            s.target = q.target;
            s.targets = q.targets;
            s.count = q.count;
            s.biome = q.biome;
            s.structure = q.structure;
            s.pos = q.pos;
            s.radius = q.radius;
            s.dimension = q.dimension;
            q.steps.add(s);
        }

        if (q.reward == null) q.reward = new QuestDefinition.Reward();
        if (q.reward.items == null) q.reward.items = new ArrayList<>();
        if (q.tags == null) q.tags = new ArrayList<>();
    }
}

