package com.example.bcrpg.command;

import com.example.bcrpg.ranks.LevelsState;
import com.example.bcrpg.ranks.RankManager;
import com.example.bcrpg.xp.RpgXpCapability;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Commandes de gestion Etheriumy/Rank:
 * /rank setxp <joueur> <xp>
 * /rank addxp <joueur> <xp>
 * /rank reload   (recharge levels.json depuis le datapack actif)
 */
public class RankCommands {

    @SubscribeEvent
    public void onRegister(RegisterCommandsEvent event) {
        var d = event.getDispatcher();

        d.register(Commands.literal("rank")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("setxp")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("xp", LongArgumentType.longArg(0))
                                        .executes(ctx -> {
                                            ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                            long xp = LongArgumentType.getLong(ctx, "xp");
                                            return setXp(ctx.getSource(), p, xp);
                                        }))))
                .then(Commands.literal("addxp")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("xp", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                            long xp = LongArgumentType.getLong(ctx, "xp");
                                            return addXp(ctx.getSource(), p, xp);
                                        }))))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            // On simule un OnDatapackSync pour recharger côté serveur courant
                            var server = ctx.getSource().getServer();
                            server.reloadResources(server.getPackRepository().getSelectedIds());
                            ctx.getSource().sendSuccess(Component.literal("Rangs rechargés (levels.json)."), true);
                            return Command.SINGLE_SUCCESS;
                        }))
        );
    }

    private int setXp(CommandSourceStack src, ServerPlayer p, long xp) {
        p.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(cap -> cap.set(xp));
        src.sendSuccess(Component.translatable("msg.bc_rpg.rank.setxp", p.getName(), xp), true);
        return Command.SINGLE_SUCCESS;
    }

    private int addXp(CommandSourceStack src, ServerPlayer p, long xp) {
        p.getCapability(RpgXpCapability.RPG_XP_CAP).ifPresent(cap -> cap.add(xp));
        src.sendSuccess(Component.translatable("msg.bc_rpg.rank.addxp", xp, p.getName()), true);
        return Command.SINGLE_SUCCESS;
    }
}

