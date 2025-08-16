package com.example.bcrpg.shop.io;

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

public class ShopJsonLoader {
    private static final Gson GSON = new GsonBuilder().create();

    public static Map<String, ShopJson.Entry> loadAll(ResourceManager rm) {
        Map<String, ShopJson.Entry> out = new HashMap<>();
        try {
            Map<ResourceLocation, Resource> candidates = new HashMap<>();
            rm.listResources("shop", p -> p.getPath().endsWith(".json")).forEach(candidates::put);

            for (var entry : candidates.entrySet()) {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8))) {
                    ShopJson json = GSON.fromJson(r, ShopJson.class);
                    if (json == null || json.entries == null) continue;
                    for (ShopJson.Entry e : json.entries) {
                        if (e.id == null || e.id.isEmpty()) continue;
                        out.put(e.id, e);
                    }
                } catch (Exception ex) {
                    BCRpg.LOG.warn("Shop JSON error {}: {}", entry.getKey(), ex.toString());
                }
            }
            BCRpg.LOG.info("Shop entries: {}", out.size());
        } catch (Exception e) {
            BCRpg.LOG.error("Shop load error: {}", e.toString());
        }
        return out;
    }
}

