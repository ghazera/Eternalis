package com.example.bcrpg.quests.logic;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogData;
import com.example.bcrpg.quests.log.QuestLogProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Crédite argent, XP et items, puis marque la complétion dans le log. */
public final class RewardHelper {
    private RewardHelper() {}

    @SuppressWarnings({"rawtypes","unchecked"})
    private static void creditMoney(ServerPlayer p, long money) {
        try {
            Class<?> walletProvider = Class.forName("com.example.bcrpg.wallet.WalletProvider");
            Field capField = walletProvider.getDeclaredField("CAP");
            Object cap = capField.get(null); // Capability<?>
            Method getCap = p.getClass().getMethod("getCapability", Class.forName("net.minecraftforge.common.capabilities.Capability"));
            Object lazy = getCap.invoke(p, cap); // LazyOptional
            Method ifPresent = lazy.getClass().getMethod("ifPresent", java.util.function.Consumer.class);
            ifPresent.invoke(lazy, (java.util.function.Consumer)(obj -> {
                try {
                    for (String m : new String[]{"deposit","add","credit","give"}) {
                        try {
                            Method mm = obj.getClass().getMethod(m, long.class);
                            mm.invoke(obj, money);
                            return;
                        } catch (Throwable ignore) {}
                    }
                } catch (Throwable ignored) {}
            }));
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings({"rawtypes","unchecked"})
    private static void creditRpgXp(ServerPlayer p, long xp) {
        try {
            Class<?> xpProvider = Class.forName("com.example.bcrpg.xp.RpgXpProvider");
            Field capField = xpProvider.getDeclaredField("CAP");
            Object cap = capField.get(null);
            Method getCap = p.getClass().getMethod("getCapability", Class.forName("net.minecraftforge.common.capabilities.Capability"));
            Object lazy = getCap.invoke(p, cap);
            Method ifPresent = lazy.getClass().getMethod("ifPresent", java.util.function.Consumer.class);
            ifPresent.invoke(lazy, (java.util.function.Consumer)(obj -> {
                try {
                    for (String m : new String[]{"add","grant","give"}) {
                        try {
                            Method mm = obj.getClass().getMethod(m, long.class);
                            mm.invoke(obj, xp);
                            return;
                        } catch (Throwable ignore) {}
                    }
                } catch (Throwable ignored) {}
            }));
        } catch (Throwable ignored) {}
    }

    public static void grantAndMarkComplete(ServerPlayer p, ServerQuestBoard board, QuestLogData log,
                                            QuestDefinition def, String questId) {

        double moneyBase = (def != null && def.reward != null) ? def.reward.money : 0.0;
        double xpBase    = (def != null && def.reward != null) ? def.reward.xp    : 0.0;

        long money = Math.round(moneyBase * CommonConfig.MONEY_REWARD_MULTIPLIER.get());
        long rpgXp = Math.round(xpBase    * CommonConfig.XP_REWARD_MULTIPLIER.get());

        if (money > 0) creditMoney(p, money);
        if (rpgXp > 0) creditRpgXp(p, rpgXp);

        if (def != null && def.reward != null && def.reward.items != null) {
            for (var it : def.reward.items) {
                if (it == null || it.id == null) continue;
                var item = BuiltInRegistries.ITEM.get(new ResourceLocation(it.id));
                int count = it.count <= 0 ? 1 : it.count;
                p.addItem(new ItemStack(item, count));
            }
        }

        if (questId != null) {
            log.lastCompletedRotation.put(questId, board.rotationId);
        }
        QuestLogProvider.set(p, log);

        p.sendSystemMessage(Component.literal("Récompenses reçues. Bien joué !"));
    }
}

