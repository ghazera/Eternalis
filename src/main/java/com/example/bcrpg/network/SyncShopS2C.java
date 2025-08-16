package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** S2C: données du shop côté client. */
public class SyncShopS2C {
    public static class EntryView {
        public String id;
        public String title;
        public String item;
        public int count;
        public long price;
    }

    public final List<EntryView> entries;

    public SyncShopS2C(List<EntryView> entries) {
        this.entries = entries;
    }

    public static void encode(SyncShopS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entries.size());
        for (var e : msg.entries) {
            buf.writeUtf(e.id);
            buf.writeUtf(e.title);
            buf.writeUtf(e.item);
            buf.writeVarInt(e.count);
            buf.writeVarLong(e.price);
        }
    }

    public static SyncShopS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<EntryView> list = new ArrayList<>();
        for (int i=0;i<n;i++){
            EntryView e = new EntryView();
            e.id = buf.readUtf();
            e.title = buf.readUtf();
            e.item = buf.readUtf();
            e.count = buf.readVarInt();
            e.price = buf.readVarLong();
            list.add(e);
        }
        return new SyncShopS2C(list);
    }

    public static void handle(SyncShopS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.example.bcrpg.client.ClientPacketHandlers.onSyncShop(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}

