package com.example.bcrpg.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class ClientConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue SHOW_QUEST_OVERLAY;
    public static final ForgeConfigSpec.DoubleValue OVERLAY_OPACITY;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("overlay");
        SHOW_QUEST_OVERLAY = b.define("showQuestOverlay", true);
        OVERLAY_OPACITY = b.defineInRange("overlayOpacity", 0.95, 0.1, 1.0);
        b.pop();

        SPEC = b.build();
    }
}

