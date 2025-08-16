package com.example.bcrpg.quests.log;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

public class QuestLogCapability {
    public static final Capability<QuestLogData> QUEST_LOG_CAP = CapabilityManager.get(new CapabilityToken<>() {});
    public static void onRegisterCaps(RegisterCapabilitiesEvent e) { e.register(QuestLogData.class); }
}

