package com.example.bcrpg.shop;

import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.OpenShopScreenS2C;
import com.example.bcrpg.network.SyncShopS2C;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ShopCommandsRegistrar {

    @SubscribeEvent
    public void onRegister(RegisterCommandsEvent e) {
        var d = e.getDispatcher();

        // /shop -> ouvre l'UI et push data
        d.register(Commands.literal("shop")
                .executes(ctx -> openShop(ctx.getSource()))
                .then(Commands.literal("reload")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            var server = ctx.getSource().getServer();
                            ServerShopRegistry.get(server).reload(server);
                            ctx.getSource().sendSuccess(Component.literal("Shop rechargé."), true);
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("list")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            var reg = ServerShopRegistry.get(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(Component.literal("Entrées shop: "+reg.entries.size()), false);
                            reg.entries.values().forEach(e2 -> ctx.getSource().sendSuccess(Component.literal("- "+e2.id+" : "+e2.title+" ("+e2.item+" x"+e2.count+") "+e2.price), false));
                            return Command.SINGLE_SUCCESS;
                        }))
                .then(Commands.literal("buy")
                        .then(Commands.argument("entryId", ResourceLocationArgument.id())
                                .executes(ctx -> buy(ctx.getSource(), ResourceLocationArgument.getId(ctx, "entryId").toString(), 1))
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 64))
                                        .executes(ctx -> {
                                            String id = ResourceLocationArgument.getId(ctx, "entryId").toString();
                                            int q = IntegerArgumentType.getInteger(ctx, "qty");
                                            return buy(ctx.getSource(), id, q);
                                        }))))
        );
    }

    private int openShop(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        var reg = ServerShopRegistry.get(src.getServer());
        if (reg.entries.isEmpty()) reg.reload(src.getServer());
        Net.CHANNEL.sendTo(new OpenShopScreenS2C(), sp.connection.connection, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
        Net.CHANNEL.sendTo(new SyncShopS2C(reg.toPacketEntries()), sp.connection.connection, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
        return Command.SINGLE_SUCCESS;
    }

    private int buy(CommandSourceStack src, String entryId, int qty) {
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        // On réutilise le packet d'achat pour mutualiser (mêmes vérifs/transactions)
        Net.CHANNEL.sendToServer(new com.example.bcrpg.network.ShopBuyC2S(entryId, qty));
        src.sendSuccess(Component.literal("Achat demandé: "+entryId+" x"+qty), false);
        return Command.SINGLE_SUCCESS;
    }
}

