package com.example.bcrpg.client;

import com.example.bcrpg.client.quests.QuestsClientData;
import com.example.bcrpg.client.quests.QuestsScreen;
import com.example.bcrpg.client.shop.ShopClientData;
import com.example.bcrpg.client.shop.ShopScreen;
import com.example.bcrpg.network.*;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {}

    // ---- BOARD ----
    public static void onSyncBoard(SyncBoardS2C msg) {
        QuestsClientData.BOARD_ROTATION_ID = msg.rotationId;
        QuestsClientData.BOARD.clear();
        QuestsClientData.BOARD.addAll(msg.slots);
    }

    public static void onSyncQuestLog(SyncQuestLogS2C msg) {
        QuestsClientData.MY.clear();
        QuestsClientData.MY.addAll(msg.instances);
    }

    public static void onOpenQuestsScreen() {
        Minecraft.getInstance().setScreen(new QuestsScreen());
    }

    // ---- SHOP ----
    public static void onSyncShop(SyncShopS2C msg) {
        ShopClientData.ENTRIES.clear();
        ShopClientData.ENTRIES.addAll(msg.entries);
    }

    public static void onOpenShopScreen() {
        Minecraft.getInstance().setScreen(new ShopScreen());
    }

    // ---- WALLET / XP ----
    public static void onSyncWallet(SyncWalletS2C msg) {
        // Si tu affiches le solde côté overlay plus tard, mets à jour ici.
        // Pour l’instant rien d’autre à faire: on peut stocker localement si besoin.
    }

    public static void onSyncRpgXp(SyncRpgXpS2C msg) {
        // Idem: si tu veux un affichage client, c’est ici.
    }
}

