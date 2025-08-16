package com.example.bcrpg.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** S2C: synchro du journal de quêtes du joueur. */
public class SyncQuestLogS2C {
    public static class InstanceView {
        public String instanceId;
        public String questId;
        public int stepIndex;
        public int progress;
        public String state;
        public long deadline;
    }

    public final List<InstanceView> instances;

    public SyncQuestLogS2C(List<InstanceView> instances) {
        this.instances = instances;
    }

    public static void encode(SyncQuestLogS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.instances.size());
        for (var iv : msg.instances) {
            buf.writeUtf(iv.instanceId);
            buf.writeUtf(iv.questId);
            buf.writeVarInt(iv.stepIndex);
            buf.writeVarInt(iv.progress);
            buf.writeUtf(iv.state);
            buf.writeLong(iv.deadline);
        }
    }

    public static SyncQuestLogS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<InstanceView> list = new ArrayList<>();
        for (int i=0;i<n;i++){
            InstanceView iv = new InstanceView();
            iv.instanceId = buf.readUtf();
            iv.questId = buf.readUtf();
            iv.stepIndex = buf.readVarInt();
            iv.progress = buf.readVarInt();
            iv.state = buf.readUtf();
            iv.deadline = buf.readLong();
            list.add(iv);
        }
        return new SyncQuestLogS2C(list);
    }

    public static void handle(SyncQuestLogS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.example.bcrpg.client.ClientPacketHandlers.onSyncQuestLog(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}

