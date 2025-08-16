package com.example.bcrpg.command;

import com.example.bcrpg.wallet.WalletCapability;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Commandes liées à la monnaie:
 * /money
 * /pay <joueur> <montant>
 * /money set|add|take <joueur> <montant> (op)
 *
 * Remarque: showBalance() attrape CommandSyntaxException car la source peut ne pas être un joueur.
 */
public class MoneyCommands {

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();

        // /money (affiche le solde)
        dispatcher.register(Commands.literal("money")
                .executes(ctx -> showBalance(ctx.getSource())));

        // /pay <player> <amount>
        dispatcher.register(Commands.literal("pay")
                .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                .executes(ctx -> {
                                    ServerPlayer sender = ctx.getSource().getPlayerOrException(); // autorisé à propager l'exception dans le lambda
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    long amount = LongArgumentType.getLong(ctx, "amount");
                                    return handlePay(ctx.getSource(), sender, target, amount);
                                }))));

        // /money set|add|take <player> <amount> (op only)
        dispatcher.register(Commands.literal("money")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", LongArgumentType.longArg(0))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            long amount = LongArgumentType.getLong(ctx, "amount");
                                            return adminSet(ctx.getSource(), target, amount);
                                        }))))
                .then(Commands.literal("add")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            long amount = LongArgumentType.getLong(ctx, "amount");
                                            return adminAdd(ctx.getSource(), target, amount);
                                        }))))
                .then(Commands.literal("take")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            long amount = LongArgumentType.getLong(ctx, "amount");
                                            return adminTake(ctx.getSource(), target, amount);
                                        }))))
        );
    }

    /** /money : affiche le solde du joueur appelant (si pas joueur -> message d'erreur propre) */
    private int showBalance(CommandSourceStack source) {
        final ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (CommandSyntaxException e) {
            source.sendFailure(Component.literal("Cette commande doit être exécutée par un joueur."));
            return 0;
        }

        player.getCapability(WalletCapability.WALLET_CAP).ifPresent(wallet -> {
            source.sendSuccess(
                    Component.translatable("msg.bc_rpg.money.balance", wallet.get()),
                    false
            );
        });
        return Command.SINGLE_SUCCESS;
    }

    private int handlePay(CommandSourceStack source, ServerPlayer sender, ServerPlayer target, long amount) {
        if (sender.getUUID().equals(target.getUUID())) {
            source.sendFailure(Component.translatable("msg.bc_rpg.money.pay.self"));
            return 0;
        }
        final boolean[] ok = {false};
        sender.getCapability(WalletCapability.WALLET_CAP).ifPresent(sWal -> {
            if (sWal.withdraw(amount)) {
                target.getCapability(WalletCapability.WALLET_CAP).ifPresent(tWal -> {
                    tWal.deposit(amount);
                });
                ok[0] = true;
            }
        });
        if (ok[0]) {
            source.sendSuccess(
                    Component.translatable("msg.bc_rpg.money.pay.sent", amount, target.getName()),
                    false
            );
            target.sendSystemMessage(Component.translatable("msg.bc_rpg.money.pay.received", amount, sender.getName()));
            return Command.SINGLE_SUCCESS;
        } else {
            source.sendFailure(Component.translatable("msg.bc_rpg.money.error.nofunds", amount));
            return 0;
        }
    }

    private int adminSet(CommandSourceStack source, ServerPlayer target, long amount) {
        target.getCapability(WalletCapability.WALLET_CAP).ifPresent(w -> w.set(amount));
        source.sendSuccess(
                Component.translatable("msg.bc_rpg.money.admin.set", target.getName(), amount),
                true
        );
        target.sendSystemMessage(Component.translatable("msg.bc_rpg.money.admin.set.notify", amount));
        return Command.SINGLE_SUCCESS;
    }

    private int adminAdd(CommandSourceStack source, ServerPlayer target, long amount) {
        target.getCapability(WalletCapability.WALLET_CAP).ifPresent(w -> w.deposit(amount));
        source.sendSuccess(
                Component.translatable("msg.bc_rpg.money.admin.add", amount, target.getName()),
                true
        );
        target.sendSystemMessage(Component.translatable("msg.bc_rpg.money.admin.add.notify", amount));
        return Command.SINGLE_SUCCESS;
    }

    private int adminTake(CommandSourceStack source, ServerPlayer target, long amount) {
        target.getCapability(WalletCapability.WALLET_CAP).ifPresent(w -> w.withdraw(amount));
        source.sendSuccess(
                Component.translatable("msg.bc_rpg.money.admin.take", amount, target.getName()),
                true
        );
        target.sendSystemMessage(Component.translatable("msg.bc_rpg.money.admin.take.notify", amount));
        return Command.SINGLE_SUCCESS;
    }
}

