package com.example.bcrpg.quests.log;

import com.example.bcrpg.BCRpg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/** Sauvegarde/chargement dans le PersistentData du joueur (sans capability). */
public final class QuestLogProvider {
    public static final ResourceLocation ID = new ResourceLocation(BCRpg.MODID, "quest_log");

    private static String KEY() { return ID.toString(); }

    private QuestLogProvider() {}

    public static QuestLogData get(ServerPlayer p) {
        QuestLogData data = new QuestLogData();
        CompoundTag root = p.getPersistentData().getCompound(KEY());

        // Active (instanceId -> tag)
        CompoundTag act = root.getCompound("active");
        for (String instId : act.getAllKeys()) {
            CompoundTag t = act.getCompound(instId);
            QuestLogData.Instance in = new QuestLogData.Instance();
            in.instanceId = instId;
            // champs optionnels (compat rétro)
            in.questId = t.contains("questId") ? t.getString("questId") : "";
            in.enlist = t.contains("enlist") ? t.getString("enlist") : "solo";
            in.partyId = t.contains("partyId") ? t.getString("partyId") : null;

            in.progress = t.getInt("progress");
            in.stepIndex = t.getInt("step");
            in.acceptedGameTime = t.getLong("accepted");
            in.deadlineGameTime = t.contains("deadline") ? t.getLong("deadline") : 0L;
            in.state = t.contains("state") ? t.getString("state") : "ACTIVE";

            data.active.put(instId, in);
        }

        // Completed rotation (questId -> rotationId)
        CompoundTag compRot = root.getCompound("completed_rotation");
        for (String k : compRot.getAllKeys()) {
            data.lastCompletedRotation.put(k, compRot.getInt(k));
        }

        // Completed times (questId -> timeMs)
        CompoundTag compTime = root.getCompound("completed_time");
        for (String k : compTime.getAllKeys()) {
            data.lastCompletedAtMs.put(k, compTime.getLong(k));
        }

        return data;
    }

    public static void set(ServerPlayer p, QuestLogData d) {
        CompoundTag root = new CompoundTag();

        // Active
        CompoundTag act = new CompoundTag();
        for (Map.Entry<String, QuestLogData.Instance> e : d.active.entrySet()) {
            QuestLogData.Instance in = e.getValue();
            CompoundTag t = new CompoundTag();
            if (in.questId != null) t.putString("questId", in.questId);
            if (in.enlist != null)  t.putString("enlist", in.enlist);
            if (in.partyId != null) t.putString("partyId", in.partyId);

            t.putInt("progress", in.progress);
            t.putInt("step", in.stepIndex);
            t.putLong("accepted", in.acceptedGameTime);
            t.putLong("deadline", in.deadlineGameTime);
            if (in.state != null)  t.putString("state", in.state);

            // clé = instanceId; si absent on retombe sur la clé fournie par la map
            String key = (in.instanceId == null || in.instanceId.isEmpty()) ? e.getKey() : in.instanceId;
            act.put(key, t);
        }
        root.put("active", act);

        // Completed rotation
        CompoundTag compRot = new CompoundTag();
        for (Map.Entry<String, Integer> e : d.lastCompletedRotation.entrySet()) {
            compRot.putInt(e.getKey(), e.getValue());
        }
        root.put("completed_rotation", compRot);

        // Completed times
        CompoundTag compTime = new CompoundTag();
        for (Map.Entry<String, Long> e : d.lastCompletedAtMs.entrySet()) {
            compTime.putLong(e.getKey(), e.getValue());
        }
        root.put("completed_time", compTime);

        p.getPersistentData().put(KEY(), root);
    }
}

