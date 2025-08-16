package com.example.bcrpg.quests.board;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.util.NbtUtil;
import com.example.bcrpg.quests.io.QuestDefinition; // <— important: la vraie classe
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * SavedData du board des quêtes.
 * Restaure l’API utilisée partout: allQuests (avec QuestDefinition complet),
 * rotationId, expiresGameTime dans Slot, tickRotationIfNeeded/rotateNow/
 * reloadQuests/onRaceExhaustedReplace/recountActiveInstancesFor.
 * Sérialisation NBT protège des String null (évite le crash StringTag).
 */
public class ServerQuestBoard extends SavedData {

    /** Un slot publié sur le board. */
    public static class Slot {
        public String questId = "";
        public long   expiresGameTime = 0L; // ticks
        // compat (certain ancien code lisait "expires")
        public long   expiresTicks     = 0L;

        public boolean raceEnabled = false;
        public int     winnerSlots = 0;
        public int     winnersUsed = 0;
        public int     acceptedCount = 0;

        public void normalize() {
            if (questId == null) questId = "";
            if (expiresGameTime < 0) expiresGameTime = 0;
            if (expiresTicks < 0) expiresTicks = 0;
            if (winnerSlots < 0) winnerSlots = 0;
            if (winnersUsed < 0) winnersUsed = 0;
            if (acceptedCount < 0) acceptedCount = 0;
        }
    }

    private static final String SAVE_NAME = "bc_rpg_quest_board";

    /** Définitions de quêtes chargées (via datapacks). */
    public final Map<String, QuestDefinition> allQuests = new HashMap<>();
    /** Slots visibles. */
    public final List<Slot> slots = new ArrayList<>();
    /** Identifiant logique de rotation (sert à empêcher le spam). */
    public int rotationId = 0;
    /** Prochaine rotation planifiée. */
    public long nextRotationGameTime = 0L;

    public ServerQuestBoard() {}

    /* ========================== Singleton ========================== */

    public static ServerQuestBoard get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(ServerQuestBoard::load, ServerQuestBoard::new, SAVE_NAME);
    }

    /* ============================ Load ============================= */

    public static ServerQuestBoard load(CompoundTag tag) {
        ServerQuestBoard data = new ServerQuestBoard();
        try {
            data.rotationId = tag.getInt("rotationId");
            data.nextRotationGameTime = tag.getLong("nextRotationGameTime");

            // allQuests minimal (id+title) si présent — facultatif
            data.allQuests.clear();
            if (tag.contains("allQuests")) {
                ListTag ql = tag.getList("allQuests", 10);
                for (int i = 0; i < ql.size(); i++) {
                    CompoundTag t = ql.getCompound(i);
                    QuestDefinition def = new QuestDefinition();
                    def.id    = NbtUtil.getStringSafe(t, "id");
                    def.title = NbtUtil.getStringSafe(t, "title");
                    if (!def.id.isEmpty()) data.allQuests.putIfAbsent(def.id, def);
                }
            }

            data.slots.clear();
            ListTag list = tag.getList("board", 10);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                Slot s = new Slot();
                s.questId = NbtUtil.getStringSafe(t, "id");
                s.expiresGameTime = t.getLong("expiresGameTime");
                if (s.expiresGameTime == 0L && t.contains("expires")) {
                    s.expiresGameTime = t.getLong("expires"); // compat
                }
                s.expiresTicks = s.expiresGameTime;
                s.raceEnabled  = t.getBoolean("race");
                s.winnerSlots  = t.getInt("winnerSlots");
                s.winnersUsed  = t.getInt("winnersUsed");
                s.acceptedCount= t.getInt("accepted");
                s.normalize();
                data.slots.add(s);
            }
        } catch (Exception ex) {
            BCRpg.LOG.warn("[Board] Erreur lecture NBT: {}", ex.toString());
            data.slots.clear();
        }
        return data;
    }

    /* ============================ Save ============================= */

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("rotationId", rotationId);
        tag.putLong("nextRotationGameTime", nextRotationGameTime);

        // On persiste un snapshot minimal des defs (id+title) — purement décoratif.
        ListTag ql = new ListTag();
        for (QuestDefinition q : allQuests.values()) {
            if (q == null) continue;
            CompoundTag t = new CompoundTag();
            NbtUtil.putStringSafe(t, "id", q.id);
            NbtUtil.putStringSafe(t, "title", q.title);
            ql.add(t);
        }
        tag.put("allQuests", ql);

        ListTag list = new ListTag();
        for (Slot s : slots) {
            if (s == null) continue;
            s.normalize();
            CompoundTag t = new CompoundTag();
            NbtUtil.putStringSafe(t, "id", s.questId);
            t.putLong("expiresGameTime", s.expiresGameTime);
            t.putLong("expires", s.expiresGameTime); // compat
            t.putBoolean("race", s.raceEnabled);
            t.putInt("winnerSlots", s.winnerSlots);
            t.putInt("winnersUsed", s.winnersUsed);
            t.putInt("accepted", s.acceptedCount);
            list.add(t);
        }
        tag.put("board", list);
        return tag;
    }

    /* ========================= Public API ========================== */

    /** Recharge toutes les définitions à partir de data/bc_rpg/quests/*.json. */
    public int reloadQuests(MinecraftServer server) {
        ResourceManager rm = server.getResourceManager();
        Map<ResourceLocation, Resource> files = rm.listResources(
                "quests", rl -> rl.getNamespace().equals(BCRpg.MODID) && rl.getPath().endsWith(".json")
        );

        Gson gson = new GsonBuilder().create();
        Map<String, QuestDefinition> tmp = new HashMap<>();
        int loaded = 0;

        for (var e : files.entrySet()) {
            ResourceLocation rl = e.getKey();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(e.getValue().open(), StandardCharsets.UTF_8))) {
                // GSON direct vers la classe existante
                QuestDefinition def = gson.fromJson(br, QuestDefinition.class);
                if (def == null) def = new QuestDefinition();

                if (def.id == null || def.id.isEmpty()) def.id = inferIdFromPath(rl);
                if (def.title == null || def.title.isEmpty()) def.title = prettyId(def.id);

                tmp.put(def.id, def);
                loaded++;
            } catch (Exception ex) {
                // Essai de fallback "title" via json parse léger
                try (BufferedReader br2 = new BufferedReader(
                        new InputStreamReader(e.getValue().open(), StandardCharsets.UTF_8))) {
                    JsonObject o = JsonParser.parseReader(br2).getAsJsonObject();
                    String id = o.has("id") ? o.get("id").getAsString() : inferIdFromPath(rl);
                    String title = o.has("title") ? o.get("title").getAsString() : prettyId(id);
                    QuestDefinition def = new QuestDefinition();
                    def.id = id;
                    def.title = title;
                    tmp.put(id, def);
                    loaded++;
                } catch (Exception ex2) {
                    BCRpg.LOG.warn("[Quests] Echec lecture {}: {}", rl, ex.toString());
                }
            }
        }

        this.allQuests.clear();
        this.allQuests.putAll(tmp);
        setDirty();

        BCRpg.LOG.info("[Quests] {} définition(s) chargée(s).", loaded);
        return loaded;
    }

    /** Déclenche la rotation si l’heure est atteinte. */
    public void tickRotationIfNeeded(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        if (nextRotationGameTime > 0 && now >= nextRotationGameTime) {
            rotateNow(server);
        }
    }

    /** Force une rotation simple du board. */
    public void rotateNow(MinecraftServer server) {
        if (allQuests.isEmpty()) return;

        int boardSize = Math.max(1, CommonConfig.BOARD_SIZE.get());
        // retired of  getRandom() (absent en 1.19) → shuffle par défaut OK
        List<String> pool = new ArrayList<>(allQuests.keySet());
        Collections.shuffle(pool);

        List<Slot> newSlots = new ArrayList<>();
        for (int i = 0; i < boardSize; i++) {
            String id = (i < pool.size()) ? pool.get(i) : pickAnyRandom(allQuests.keySet());
            Slot s = new Slot();
            s.questId = id;
            long dt = CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
            s.expiresGameTime = server.overworld().getGameTime() + (dt <= 0 ? 24000L : dt);
            s.expiresTicks = s.expiresGameTime;
            newSlots.add(s);
        }

        this.slots.clear();
        this.slots.addAll(newSlots);

        // planifie la suivante & incrémente l’ID de rotation
        long dt = CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
        this.nextRotationGameTime = server.overworld().getGameTime() + (dt <= 0 ? 24000L : dt);
        this.rotationId++;
        setDirty();

        BCRpg.LOG.info("[Quests] Rotation appliquée (rotationId={})", this.rotationId);
    }

    /** Remplace un slot de course épuisé par une nouvelle quête. */
    public void onRaceExhaustedReplace(MinecraftServer server, String questId) {
        if (questId == null || questId.isEmpty()) return;
        int idx = -1;
        for (int i = 0; i < slots.size(); i++) {
            if (questId.equals(slots.get(i).questId)) { idx = i; break; }
        }
        if (idx < 0) return;
        String replacement = pickAnyRandom(allQuests.keySet());
        if (replacement == null) return;

        Slot s = new Slot();
        s.questId = replacement;
        long dt = CommonConfig.QUEST_ROTATION_INTERVAL_TICKS.get();
        s.expiresGameTime = server.overworld().getGameTime() + (dt <= 0 ? 24000L : dt);
        s.expiresTicks = s.expiresGameTime;
        slots.set(idx, s);
        setDirty();
        BCRpg.LOG.info("[Quests] Remplacement course: {} -> {}", questId, replacement);
    }

    /** Hook “visuel” pour recompter des stats si tu veux plus tard. */
    public void recountActiveInstancesFor(MinecraftServer server) {
        // volontairement vide (pas de dépendance lourde).
    }

    /* =========================== Helpers =========================== */

    private static String pickAnyRandom(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) return null;
        int n = ids.size();
        int idx = ThreadLocalRandom.current().nextInt(n);
        int i = 0;
        for (String s : ids) { if (i++ == idx) return s; }
        return ids.iterator().next();
    }

    private static String inferIdFromPath(ResourceLocation rl) {
        String path = rl.getPath();
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        String file = (slash >= 0 ? path.substring(slash + 1) : path);
        if (dot > 0) file = file.substring(0, dot);
        return rl.getNamespace() + ":" + file;
    }

    /** Fallback pour afficher joliment un id (“find_dark_forest_timed” -> “Find Dark Forest Timed”). */
    public static String prettyId(String id) {
        if (id == null || id.isEmpty()) return "";
        int colon = id.indexOf(':');
        String base = colon >= 0 ? id.substring(colon + 1) : id;
        base = base.replace('_', ' ').replace('.', ' ').trim();
        if (base.isEmpty()) return id;
        StringBuilder sb = new StringBuilder(base.length());
        boolean up = true;
        for (char c : base.toCharArray()) {
            sb.append(up ? Character.toUpperCase(c) : c);
            up = (c == ' ');
        }
        return sb.toString();
    }

    /** Donne un nom d’affichage : `def.title` si dispo, sinon joli fallback. */
    public String displayNameFor(String questId) {
        QuestDefinition def = allQuests.get(questId);
        if (def != null && def.title != null && !def.title.isEmpty()) return def.title;
        return prettyId(questId);
    }
}

