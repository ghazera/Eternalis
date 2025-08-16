package com.example.bcrpg.shop;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.network.SyncShopS2C;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Registre des entrées de boutique chargées côté serveur (SavedData).
 * - Chargement JSON: data/bc_rpg/shop/*.json (clé "entries").
 * - Commande /shop reload appelle reload(server) -> remplit 'entries' et setDirty().
 * - Vue client via toPacketEntries() (applique le multiplicateur de prix).
 */
public class ServerShopRegistry extends SavedData {

    /** Définition d'une entrée boutique. */
    public static class EntryDef {
        public String id;
        public String title;
        public String item;
        public int count;
        public long price;
    }

    /** Entrées par id (utilisées par ShopBuyC2S). */
    public final Map<String, EntryDef> entries = new HashMap<>();

    private static final String SAVE_NAME = "bc_rpg_shop_registry";
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public ServerShopRegistry() {}

    /* ----------------- Persistence minimale ----------------- */

    public static ServerShopRegistry load(CompoundTag tag) {
        ServerShopRegistry r = new ServerShopRegistry();
        if (tag.contains("list")) {
            var list = tag.getList("list", 10); // TAG_Compound
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                EntryDef e = new EntryDef();
                e.id = t.getString("id");
                e.title = t.getString("title");
                e.item = t.getString("item");
                e.count = t.getInt("count");
                e.price = t.getLong("price");
                if (e.id != null && !e.id.isEmpty()) {
                    r.entries.put(e.id, e);
                }
            }
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var list = new net.minecraft.nbt.ListTag();
        for (EntryDef e : entries.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("id", e.id == null ? "" : e.id);
            t.putString("title", e.title == null ? "" : e.title);
            t.putString("item", e.item == null ? "" : e.item);
            t.putInt("count", e.count);
            t.putLong("price", e.price);
            list.add(t);
        }
        tag.put("list", list);
        return tag;
    }

    /** Accès singleton. */
    public static ServerShopRegistry get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ServerShopRegistry::load, ServerShopRegistry::new, SAVE_NAME);
    }

    /* ----------------- Chargement datapack ----------------- */

    /**
     * Recharge toutes les shops depuis les datapacks: data/bc_rpg/shop/*.json
     * Schéma attendu:
     * {
     *   "entries":[
     *     {"id":"food.apple","title":"Pomme","item":"minecraft:apple","count":4,"price":20},
     *     {"id":"gear.iron_sword","title":"Épée en fer","item":"minecraft:iron_sword","count":1,"price":350}
     *   ]
     * }
     *
     * - Les erreurs de parsing ne crashent pas le serveur: on log en WARN et on ignore.
     * - Les doublons d'id sont ignorés (premier gardé), log en WARN.
     */
    public int reload(MinecraftServer server) {
        ResourceManager rm = server.getResourceManager();
        Map<ResourceLocation, Resource> resources = rm.listResources("shop",
                (rl) -> rl.getNamespace().equals(BCRpg.MODID) && rl.getPath().endsWith(".json"));

        Map<String, EntryDef> tmp = new HashMap<>();
        int files = 0;
        int entriesLoaded = 0;

        for (var e : resources.entrySet()) {
            ResourceLocation rl = e.getKey();
            Resource res = e.getValue();
            files++;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.open(), StandardCharsets.UTF_8))) {
                JsonElement rootEl = JsonParser.parseReader(br);
                if (!rootEl.isJsonObject()) {
                    BCRpg.LOG.warn("[Shop] Ignored {} (root non-object)", rl);
                    continue;
                }
                JsonObject root = rootEl.getAsJsonObject();
                if (!root.has("entries") || !root.get("entries").isJsonArray()) {
                    BCRpg.LOG.warn("[Shop] {}: clé 'entries' manquante ou non-array, ignoré", rl);
                    continue;
                }
                for (JsonElement el : root.getAsJsonArray("entries")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    EntryDef def = new EntryDef();
                    def.id = getString(obj, "id", "");
                    if (def.id.isEmpty()) {
                        BCRpg.LOG.warn("[Shop] {}: entrée sans 'id' ignorée", rl);
                        continue;
                    }
                    if (tmp.containsKey(def.id)) {
                        BCRpg.LOG.warn("[Shop] {}: id '{}' en doublon, ignoré (premier conservé)", rl, def.id);
                        continue;
                    }
                    def.title = getString(obj, "title", def.id);
                    def.item  = getString(obj, "item", "minecraft:air");
                    def.count = getInt(obj, "count", 1);
                    def.price = getLong(obj, "price", 0L);
                    if (def.count <= 0) def.count = 1;
                    if (def.price < 0) def.price = 0L;

                    tmp.put(def.id, def);
                    entriesLoaded++;
                }
            } catch (Exception ex) {
                BCRpg.LOG.warn("[Shop] Erreur lecture {}: {}", rl, ex.toString());
            }
        }

        this.entries.clear();
        this.entries.putAll(tmp);
        this.setDirty();
        BCRpg.LOG.info("[Shop] Reload: {} fichier(s), {} entrée(s) chargée(s).", files, entriesLoaded);
        return entriesLoaded;
    }

    private static String getString(JsonObject o, String k, String def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : def;
    }
    private static int getInt(JsonObject o, String k, int def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsInt() : def;
    }
    private static long getLong(JsonObject o, String k, long def) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsLong() : def;
    }

    /* ----------------- Vue client ----------------- */

    /** Vue pour envoi au client (UI). Applique le multiplicateur serveur sur le prix. */
    public List<SyncShopS2C.EntryView> toPacketEntries() {
        List<SyncShopS2C.EntryView> out = new ArrayList<>();
        double mul = CommonConfig.SHOP_PRICE_MULTIPLIER.get();
        for (EntryDef e : entries.values()) {
            SyncShopS2C.EntryView v = new SyncShopS2C.EntryView();
            v.id = e.id;
            v.title = (e.title == null || e.title.isEmpty()) ? e.id : e.title;
            v.item = e.item;
            v.count = Math.max(1, e.count);
            long unit = Math.max(0L, e.price);
            v.price = Math.round(unit * mul);
            out.add(v);
        }
        // tri alphabétique par titre pour un affichage stable
        out.sort(Comparator.comparing(a -> a.title.toLowerCase(Locale.ROOT)));
        return out;
    }
}

