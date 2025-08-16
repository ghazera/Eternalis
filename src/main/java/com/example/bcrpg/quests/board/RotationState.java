package com.example.bcrpg.quests.board;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public class RotationState extends SavedData {
    public long nextRotationGameTime = 0L;
    public int rotationId = 0;

    private static final String KEY_NEXT = "next";
    private static final String KEY_ROT  = "rot";

    public static RotationState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                RotationState::load, RotationState::new, "bc_rpg_rotation_state"
        );
    }

    public static RotationState load(CompoundTag tag) {
        RotationState s = new RotationState();
        s.nextRotationGameTime = tag.getLong(KEY_NEXT);
        s.rotationId = tag.getInt(KEY_ROT);
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong(KEY_NEXT, nextRotationGameTime);
        tag.putInt(KEY_ROT, rotationId);
        return tag;
    }
}

