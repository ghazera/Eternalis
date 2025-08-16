package com.example.bcrpg.wallet;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent; // ✅ bon import

/**
 * Enregistrement de la capability Wallet.
 */
public class WalletCapability {
    public static final Capability<IWallet> WALLET_CAP = CapabilityManager.get(new CapabilityToken<>() {});

    public static void onRegisterCaps(RegisterCapabilitiesEvent event) {
        event.register(IWallet.class);
    }
}

