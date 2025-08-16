package com.example.bcrpg.xp;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

/**
 * Enregistrement de la capability Etheriumy.
 */
public class RpgXpCapability {
    public static final Capability<IRpgXp> RPG_XP_CAP = CapabilityManager.get(new CapabilityToken<>() {});

    public static void onRegisterCaps(RegisterCapabilitiesEvent event) {
        event.register(IRpgXp.class);
    }
}

