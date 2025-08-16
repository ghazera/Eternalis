package com.example.bcrpg;

import com.example.bcrpg.client.ClientInit;
import com.example.bcrpg.config.ClientConfig;
import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.datareload.DataReloadEvents;
import com.example.bcrpg.network.Net;
import com.example.bcrpg.quests.board.BoardRotationEvents;
import com.example.bcrpg.quests.board.ServerQuestBoardEvents;
import com.example.bcrpg.quests.cmd.QuestCommandsRegistrar;
import com.example.bcrpg.quests.log.QuestLogEvents;
import com.example.bcrpg.quests.party.QuestPartyCommands;
import com.example.bcrpg.quests.progress.QuestProgressEvents;
import com.example.bcrpg.shop.ShopCommandsRegistrar;
import com.example.bcrpg.wallet.WalletCapability;
import com.example.bcrpg.wallet.WalletEvents;
import com.example.bcrpg.xp.RpgXpCapability;
import com.example.bcrpg.xp.RpgXpEvents;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

@Mod(BCRpg.MODID)
public class BCRpg {
    public static final String MODID = "bc_rpg";
    public static final Logger LOG = LogUtils.getLogger();

    public BCRpg() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC, "eternalis-common.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "eternalis-client.toml");

        modBus.addListener(WalletCapability::onRegisterCaps);
        modBus.addListener(com.example.bcrpg.quests.log.QuestLogCapability::onRegisterCaps);
        modBus.addListener(RpgXpCapability::onRegisterCaps);

        Net.init();

        MinecraftForge.EVENT_BUS.register(new WalletEvents());
        MinecraftForge.EVENT_BUS.register(new RpgXpEvents());
        MinecraftForge.EVENT_BUS.register(new DataReloadEvents());
        MinecraftForge.EVENT_BUS.register(new QuestLogEvents());
        MinecraftForge.EVENT_BUS.register(new ServerQuestBoardEvents());
        MinecraftForge.EVENT_BUS.register(new BoardRotationEvents()); // <— rotation 4h
        MinecraftForge.EVENT_BUS.register(new QuestCommandsRegistrar());
        MinecraftForge.EVENT_BUS.register(new QuestPartyCommands());
        MinecraftForge.EVENT_BUS.register(new QuestProgressEvents());
        MinecraftForge.EVENT_BUS.register(new ShopCommandsRegistrar());
        MinecraftForge.EVENT_BUS.register(new com.example.bcrpg.command.CommandEvents()); // argent + rank

        DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> ClientInit::init);

        LOG.info("[Eternalis] Initialisé (Rotation + UI count).");
    }
}

