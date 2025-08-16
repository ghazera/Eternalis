package com.example.bcrpg.network;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.shop.ServerShopRegistry;
import com.example.bcrpg.wallet.WalletCapability;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** C2S: achat depuis l'UI. */
public class ShopBuyC2S {
    public final String entryId;
    public final int quantity;

    public ShopBuyC2S(String entryId, int quantity) { this.entryId = entryId; this.quantity = quantity; }

    public static void encode(ShopBuyC2S m, FriendlyByteBuf b) {
        b.writeUtf(m.entryId);
        b.writeVarInt(m.quantity);
    }
    public static ShopBuyC2S decode(FriendlyByteBuf b) {
        return new ShopBuyC2S(b.readUtf(), b.readVarInt());
    }
    public static void handle(ShopBuyC2S m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) { ctx.get().setPacketHandled(true); return; }
        var reg = ServerShopRegistry.get(sp.server);
        var e = reg.entries.get(m.entryId);
        if (e == null) { ctx.get().setPacketHandled(true); return; }

        long unitPrice = Math.round(e.price * CommonConfig.SHOP_PRICE_MULTIPLIER.get());
        long total = unitPrice * Math.max(1, m.quantity);
        sp.getCapability(WalletCapability.WALLET_CAP).ifPresent(w -> {
            long bal = w.get(); // méthode de solde (compat de notre impl)
            if (bal < total) {
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Fonds insuffisants."), false);
                return;
            }
            // Débite et donne les items
            w.withdraw(total);
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation(e.item));
            if (item != net.minecraft.world.item.Items.AIR) {
                for (int i=0;i<m.quantity;i++){
                    ItemStack stack = new ItemStack(item, Math.max(1, e.count));
                    if (!sp.getInventory().add(stack)) sp.drop(stack, false);
                }
            }
            sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Achat réussi: "+e.title+" x"+m.quantity), false);
        });

        ctx.get().setPacketHandled(true);
    }
}

