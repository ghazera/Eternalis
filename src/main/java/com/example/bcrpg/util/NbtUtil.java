package com.example.bcrpg.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

public final class NbtUtil {
    private NbtUtil() {}
    public static void putStringSafe(CompoundTag tag, String key, String value) {
        tag.putString(key, value == null ? "" : value);
    }
    public static String getStringSafe(CompoundTag tag, String key) {
        return tag.contains(key) ? tag.getString(key) : "";
    }
    public static void addStringSafe(ListTag list, String value) {
        list.add(StringTag.valueOf(value == null ? "" : value));
    }
}

