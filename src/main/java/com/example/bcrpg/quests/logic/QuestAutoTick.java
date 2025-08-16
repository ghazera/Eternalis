package com.example.bcrpg.quests.logic;

import com.example.bcrpg.BCRpg;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogData;
import com.example.bcrpg.quests.log.QuestLogProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = BCRpg.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class QuestAutoTick {
    private QuestAutoTick(){}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer sp)) return;
        if (sp.tickCount % 20 != 0) return; // 1/s

        var server = sp.getServer();
        var board = ServerQuestBoard.get(server);
        QuestLogData log = QuestLogProvider.get(sp);
        if (log == null || log.active.isEmpty()) return;

        for (int i = 0; i < log.active.size(); i++) {
            var in = log.active.get(i);
            QuestDefinition def = board.allQuests.get(in.questId);
            if (def == null) continue;

            boolean done = false;
            if (def.steps != null && !def.steps.isEmpty()) {
                done = in.stepIndex >= def.steps.size();
            } else if ("gather".equalsIgnoreCase(def.type)) {
                done = hasGather(sp, def.target, def.count == null ? 1 : def.count);
            } else if (def.count != null) {
                done = in.progress >= def.count;
            }

            if (!done) continue;

            RewardHelper.grantAndMarkComplete(sp, board, log, def, def.id);
            log.active.remove(i);
            QuestLogProvider.set(sp, log);

            boolean isRace = def.race != null && Boolean.TRUE.equals(def.race.enabled);
            if (isRace && (def.race.grant_on == null || !"event".equalsIgnoreCase(def.race.grant_on))) {
                board.onRaceExhaustedReplace(server, def.id);
            }

            String title = (def.title != null && !def.title.isEmpty()) ? def.title : prettyId(def.id);
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 10));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Quête réussie !")));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(title)));
            sp.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.0f);
            break;
        }
    }

    private static boolean hasGather(ServerPlayer p, String itemId, int count) {
        if (itemId == null || itemId.isEmpty()) return true;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation(itemId));
        int have = 0;
        for (ItemStack st : p.getInventory().items) {
            if (!st.isEmpty() && st.getItem() == item) have += st.getCount();
            if (have >= count) return true;
        }
        return have >= count;
    }

    private static String prettyId(String id) {
        if (id == null || id.isEmpty()) return "Quête";
        int idx = id.indexOf(':');
        String base = idx >= 0 ? id.substring(idx + 1) : id;
        base = base.replace('_', ' ').trim();
        if (base.isEmpty()) return "Quête";
        String[] parts = base.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(p.substring(0, 1).toUpperCase(Locale.ROOT))
              .append(p.substring(1).toLowerCase(Locale.ROOT))
              .append(' ');
        }
        return sb.toString().trim();
    }
}

