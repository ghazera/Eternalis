package com.example.bcrpg.network;

import com.example.bcrpg.client.quests.ClientBoardData;
import com.example.bcrpg.client.quests.ClientQuestNames;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Synchronise le board de quêtes (slots, rotation, titres et récompenses) côté client. */
public class SyncBoardS2C {

    /** Un item de récompense (id/count) envoyé au client pour l’aperçu. */
    public static class RewardItem {
        public String id;
        public int count;

        public RewardItem() {}
        public RewardItem(String id, int count) { this.id = id; this.count = count; }

        public static void write(RewardItem it, FriendlyByteBuf buf) {
            buf.writeUtf(it.id == null ? "" : it.id);
            buf.writeVarInt(it.count);
        }
        public static RewardItem read(FriendlyByteBuf buf) {
            return new RewardItem(buf.readUtf(), buf.readVarInt());
        }
    }

    /** Un slot du board transmis au client. */
    public static class BoardSlot {
        public String questId;
        public String title;          // joli titre final (voir serveur)
        public String enlist;         // "solo" / "coop"
        public boolean raceEnabled;
        public int winnerSlots;
        public int winnersUsed;       // NB: utilisé par l’UI
        public long expiresTicks;
        public int acceptedCount;

        // APERÇU RÉCOMPENSES
        public long rewardMoney;
        public long rewardXp;
        public List<RewardItem> rewardItems = new ArrayList<>();

        public static void write(BoardSlot s, FriendlyByteBuf buf) {
            buf.writeUtf(s.questId == null ? "" : s.questId);
            buf.writeUtf(s.title == null ? "" : s.title);
            buf.writeUtf(s.enlist == null ? "solo" : s.enlist);
            buf.writeBoolean(s.raceEnabled);
            buf.writeVarInt(s.winnerSlots);
            buf.writeVarInt(s.winnersUsed);
            buf.writeVarLong(s.expiresTicks);
            buf.writeVarInt(s.acceptedCount);

            buf.writeVarLong(s.rewardMoney);
            buf.writeVarLong(s.rewardXp);
            buf.writeVarInt(s.rewardItems.size());
            for (var it : s.rewardItems) RewardItem.write(it, buf);
        }

        public static BoardSlot read(FriendlyByteBuf buf) {
            BoardSlot s = new BoardSlot();
            s.questId = buf.readUtf();
            s.title = buf.readUtf();
            s.enlist = buf.readUtf();
            s.raceEnabled = buf.readBoolean();
            s.winnerSlots = buf.readVarInt();
            s.winnersUsed = buf.readVarInt();
            s.expiresTicks = buf.readVarLong();
            s.acceptedCount = buf.readVarInt();

            s.rewardMoney = buf.readVarLong();
            s.rewardXp = buf.readVarLong();
            int n = buf.readVarInt();
            for (int i = 0; i < n; i++) s.rewardItems.add(RewardItem.read(buf));
            return s;
        }
    }

    public final List<BoardSlot> slots;
    public final int rotationId;

    public SyncBoardS2C(List<BoardSlot> slots, int rotationId) {
        this.slots = slots;
        this.rotationId = rotationId;
    }

    public static void encode(SyncBoardS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.slots.size());
        for (var s : msg.slots) BoardSlot.write(s, buf);
        buf.writeVarInt(msg.rotationId);
    }

    public static SyncBoardS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<BoardSlot> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(BoardSlot.read(buf));
        int rot = buf.readVarInt();
        return new SyncBoardS2C(list, rot);
    }

    public static void handle(SyncBoardS2C msg, Supplier<NetworkEvent.Context> ctx) {
        var c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            // stocke les titres + l’intégralité du board côté client
            ClientQuestNames.acceptBoard(msg);
            ClientBoardData.accept(msg);
        }));
        c.setPacketHandled(true);
    }
}

