package com.example.bcrpg.xp;

import net.minecraft.server.level.ServerPlayer;

public class RpgXpCommandsHelper {
    public static void add(ServerPlayer p, long xp) {
        p.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(c -> c.add(xp));
    }
}

