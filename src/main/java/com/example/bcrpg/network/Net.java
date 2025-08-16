package com.example.bcrpg.network;

import com.example.bcrpg.BCRpg;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.SimpleChannel;

public class Net {
    public static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BCRpg.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private static int id = 0;

    public static void init() {
        // C2S
        CHANNEL.registerMessage(id++, QuestsRequestC2S.class, QuestsRequestC2S::encode, QuestsRequestC2S::decode, QuestsRequestC2S::handle);
        CHANNEL.registerMessage(id++, ShopBuyC2S.class, ShopBuyC2S::encode, ShopBuyC2S::decode, ShopBuyC2S::handle);

        // S2C
        CHANNEL.registerMessage(id++, SyncBoardS2C.class, SyncBoardS2C::encode, SyncBoardS2C::decode, SyncBoardS2C::handle);
        CHANNEL.registerMessage(id++, ShowQuestToastS2C.class, ShowQuestToastS2C::encode, ShowQuestToastS2C::decode, ShowQuestToastS2C::handle);

        // nouveau : ouvrir l'écran quêtes côté client
        CHANNEL.registerMessage(id++, OpenQuestsScreenS2C.class, OpenQuestsScreenS2C::encode, OpenQuestsScreenS2C::decode, OpenQuestsScreenS2C::handle);
    }
}

