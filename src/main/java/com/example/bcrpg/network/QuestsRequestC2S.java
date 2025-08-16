package com.example.bcrpg.network;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class QuestsRequestC2S {

    public QuestsRequestC2S() {}

    public static void encode(QuestsRequestC2S msg, FriendlyByteBuf buf) {}
    public static QuestsRequestC2S decode(FriendlyByteBuf buf) { return new QuestsRequestC2S(); }

    public static void handle(QuestsRequestC2S msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp == null) return;
            sendBoardTo(sp);
        });
        c.setPacketHandled(true);
    }

    private static void sendBoardTo(ServerPlayer sp) {
        var server = sp.getServer();
        var board = ServerQuestBoard.get(server);

        List<SyncBoardS2C.BoardSlot> out = new ArrayList<>();
        for (var s : board.slots) {
            QuestDefinition def = board.allQuests.get(s.questId);
            SyncBoardS2C.BoardSlot bs = new SyncBoardS2C.BoardSlot();
            bs.questId = s.questId;
            String nice = (def != null && def.title != null && !def.title.isEmpty())
                    ? def.title : prettyId(s.questId);

            // Aperçu récompenses (calculé serveur pour être anti-triche)
            long money = 0;
            long xp = 0;
            if (def != null && def.reward != null) {
                money = Math.round(def.reward.money * CommonConfig.MONEY_REWARD_MULTIPLIER.get());
                xp    = Math.round(def.reward.xp    * CommonConfig.XP_REWARD_MULTIPLIER.get());
                if (def.reward.items != null) {
                    for (var it : def.reward.items) {
                        if (it == null || it.id == null) continue;
                        bs.rewardItems.add(new SyncBoardS2C.RewardItem(it.id, it.count <= 0 ? 1 : it.count));
                    }
                }
            }
            bs.rewardMoney = money;
            bs.rewardXp = xp;

            // Ajoute une mini-suffixe lisible pour l’écran si celui-ci n’affiche que le “title”
            StringBuilder suffix = new StringBuilder();
            if (money > 0) suffix.append(money).append(" \uD83D\uDCB0"); // 💰
            if (xp > 0) { if (suffix.length() > 0) suffix.append(" · "); suffix.append(xp).append(" XP"); }
            if (!bs.rewardItems.isEmpty()) {
                if (suffix.length() > 0) suffix.append(" · ");
                int show = Math.min(2, bs.rewardItems.size());
                for (int i = 0; i < show; i++) {
                    var it = bs.rewardItems.get(i);
                    if (i > 0) suffix.append(", ");
                    suffix.append(it.count).append("x ").append(it.id);
                }
                if (bs.rewardItems.size() > show) suffix.append(", …");
            }
            bs.title = suffix.length() == 0 ? nice : nice + " — " + suffix;

            bs.enlist = (def != null && def.enlist != null) ? def.enlist : "solo";
            bs.raceEnabled = def != null && def.race != null && Boolean.TRUE.equals(def.race.enabled);
            bs.winnerSlots = (def != null && def.race != null && def.race.winner_slots != null) ? def.race.winner_slots : 0;
            bs.winnersUsed = s.winnersUsed;
            bs.expiresTicks = s.expiresGameTime;
            bs.acceptedCount = s.acceptedCount;
            out.add(bs);
        }

        Net.CHANNEL.sendTo(new SyncBoardS2C(out, board.rotationId),
                sp.connection.connection, NetworkDirection.PLAY_TO_CLIENT);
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

