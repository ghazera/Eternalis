package com.example.bcrpg.quests.cmd;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.network.Net;
import com.example.bcrpg.network.OpenQuestsScreenS2C;
import com.example.bcrpg.network.QuestsRequestC2S;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogCapability;
import com.example.bcrpg.quests.log.QuestLogData;
import com.mojang.brigadier.Command;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;

public class QuestCommandsRegistrar {

    @SubscribeEvent
    public void onRegister(RegisterCommandsEvent e) {
        var d = e.getDispatcher();

        d.register(Commands.literal("quests")
                .executes(ctx -> showQuests(ctx.getSource()))
                .then(Commands.literal("ui")
                        .executes(ctx -> openUi(ctx.getSource())))
        );

        var questRoot = Commands.literal("quest")
            .then(Commands.literal("accept")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                    .executes(ctx -> {
                        String id = ResourceLocationArgument.getId(ctx, "id").toString();
                        return accept(ctx.getSource(), id);
                    })))
            .then(Commands.literal("abandon")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                    .executes(ctx -> {
                        String id = ResourceLocationArgument.getId(ctx, "id").toString();
                        return abandon(ctx.getSource(), id);
                    })))
            .then(Commands.literal("claim")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                    .executes(ctx -> {
                        String id = ResourceLocationArgument.getId(ctx, "id").toString();
                        return claim(ctx.getSource(), id);
                    })))
            .then(Commands.literal("reload")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    var server = ctx.getSource().getServer();
                    server.reloadResources(server.getPackRepository().getSelectedIds());
                    ctx.getSource().sendSuccess(Component.literal("Quêtes rechargées (datapack)."), true);
                    return Command.SINGLE_SUCCESS;
                }));

        d.register(questRoot);
    }

    private int openUi(CommandSourceStack src) {
        if (!(src.getEntity() instanceof ServerPlayer sp)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        Net.CHANNEL.sendTo(new OpenQuestsScreenS2C(), sp.connection.connection, net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT);
        Net.CHANNEL.sendToServer(new QuestsRequestC2S()); // le client redemandera aussi à l'ouverture, redondant mais ok
        return Command.SINGLE_SUCCESS;
    }

    private int showQuests(CommandSourceStack src) {
        var server = src.getServer();
        var board = ServerQuestBoard.get(server);

        src.sendSuccess(Component.literal("§6— Quêtes disponibles (Board) —"), false);
        for (int i = 0; i < board.slots.size(); i++) {
            var s = board.slots.get(i);
            var q = board.allQuests.get(s.questId);
            if (q == null) continue;
            String tags = (q.race != null && Boolean.TRUE.equals(q.race.enabled))
                    ? " [RACE:" + q.race.winner_slots + "]"
                    : (" [ " + (q.enlist == null ? "SOLO" : q.enlist.toUpperCase()) + " ]");
            src.sendSuccess(Component.literal("§e#" + i + "§r " + q.id + " — " + q.title + tags), false);
        }

        if (!(src.getEntity() instanceof ServerPlayer p)) return Command.SINGLE_SUCCESS;

        p.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            src.sendSuccess(Component.literal("§6— Mes quêtes —"), false);
            long now = server.overworld().getGameTime();
            for (QuestLogData.Instance in : log.active.values()) {
                var q = board.allQuests.get(in.questId);
                String title = (q != null ? q.title : in.questId);
                long remaining = Math.max(0, in.deadlineGameTime - now) / 20;
                src.sendSuccess(Component.literal("* " + title + " [" + in.state + "] step=" + in.stepIndex + " prog=" + in.progress + " timer=" + remaining + "s"), false);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private int accept(CommandSourceStack src, String questId) {
        if (!(src.getEntity() instanceof ServerPlayer p)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        var server = p.getServer();
        var board = ServerQuestBoard.get(server);
        var def = board.allQuests.get(questId);
        if (def == null) {
            src.sendFailure(Component.literal("Quête inconnue: " + questId));
            return 0;
        }

        int currentRotation = board.rotationId;
        final boolean[] ok = {true};
        p.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            Integer lastRot = log.lastCompletedRotation.getOrDefault(questId, -1);
            if (!Boolean.TRUE.equals(def.reusable) && lastRot == currentRotation) {
                src.sendFailure(Component.translatable("msg.bc_rpg.quest.already_done_rotation"));
                ok[0] = false;
                return;
            }
            if (log.active.size() >= CommonConfig.MAX_ACTIVE_QUESTS_PER_PLAYER.get()) {
                src.sendFailure(Component.translatable("msg.bc_rpg.quest.too_many_active"));
                ok[0] = false;
                return;
            }
            QuestLogData.Instance in = new QuestLogData.Instance();
            in.instanceId = UUID.randomUUID().toString();
            in.questId = questId;
            in.enlist = def.enlist == null ? "solo" : def.enlist;
            long now = server.overworld().getGameTime();
            in.acceptedGameTime = now;
            long limit = def.time_limit_seconds != null ? def.time_limit_seconds : 0;
            in.deadlineGameTime = limit > 0 ? now + limit * 20L : now + 3600 * 20L;
            log.active.put(in.instanceId, in);
            src.sendSuccess(Component.translatable("msg.bc_rpg.quest.accepted", def.title), false);
        });

        return ok[0] ? Command.SINGLE_SUCCESS : 0;
    }

    private int abandon(CommandSourceStack src, String questId) {
        if (!(src.getEntity() instanceof ServerPlayer p)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        final boolean[] found = {false};
        p.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            String toRemove = null;
            for (var e : log.active.entrySet()) {
                if (questId.equals(e.getValue().questId)) { toRemove = e.getKey(); break; }
            }
            if (toRemove != null) {
                log.active.remove(toRemove);
                found[0] = true;
            }
        });
        if (found[0]) {
            src.sendSuccess(Component.translatable("msg.bc_rpg.quest.abandoned", questId), false);
            return Command.SINGLE_SUCCESS;
        } else {
            src.sendFailure(Component.literal("Quête non trouvée dans vos quêtes actives."));
            return 0;
        }
    }

    private int claim(CommandSourceStack src, String questId) {
        if (!(src.getEntity() instanceof ServerPlayer p)) {
            src.sendFailure(Component.literal("Commande joueur uniquement."));
            return 0;
        }
        var server = p.getServer();
        var board = ServerQuestBoard.get(server);
        var def = board.allQuests.get(questId);
        if (def == null) {
            src.sendFailure(Component.literal("Quête inconnue: " + questId));
            return 0;
        }

        final boolean[] ok = {false};
        p.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            QuestLogData.Instance target = null;
            for (var in : log.active.values()) {
                if (questId.equals(in.questId)) { target = in; break; }
            }
            if (target == null) {
                src.sendFailure(Component.literal("Vous n'avez pas cette quête active."));
                return;
            }
            long now = server.overworld().getGameTime();
            if (target.deadlineGameTime > 0 && now > target.deadlineGameTime) {
                target.state = "FAILED";
                src.sendFailure(Component.literal("Temps écoulé pour cette quête."));
                return;
            }
            int steps = (def.steps == null || def.steps.isEmpty()) ? 1 : def.steps.size();
            boolean isSingle = steps == 1 && (def.steps == null || def.steps.isEmpty());
            if (isSingle) {
                if (def.type != null && def.type.equalsIgnoreCase("gather")) {
                    if (!hasGather(p, def.target, def.count == null ? 1 : def.count)) {
                        src.sendFailure(Component.literal("Il vous manque des items pour valider."));
                        return;
                    }
                } else if (def.count != null && target.progress < def.count) {
                    src.sendFailure(Component.literal("Objectifs incomplets."));
                    return;
                }
            } else {
                if (target.stepIndex < steps) {
                    QuestDefinition.Step last = def.steps.get(steps - 1);
                    if (target.stepIndex == steps - 1 && "gather".equalsIgnoreCase(last.type)) {
                        int need = last.count == null ? 1 : last.count;
                        String id = last.target;
                        if (!hasGather(p, id, need)) {
                            src.sendFailure(Component.literal("Il vous manque des items pour valider."));
                            return;
                        }
                    } else {
                        src.sendFailure(Component.literal("Étapes incomplètes."));
                        return;
                    }
                }
            }

            boolean race = def.race != null && Boolean.TRUE.equals(def.race.enabled);
            if (race && !"event".equalsIgnoreCase(def.race.grant_on)) {
                int slotIdx = -1;
                for (int i = 0; i < board.slots.size(); i++) {
                    if (questId.equals(board.slots.get(i).questId)) { slotIdx = i; break; }
                }
                if (slotIdx >= 0) {
                    var s = board.slots.get(slotIdx);
                    if (s.winnersUsed >= def.race.winner_slots) {
                        target.state = "EXPIRED";
                        src.sendFailure(Component.literal("Récompenses épuisées."));
                        ok[0] = false;
                        return;
                    } else {
                        s.winnersUsed++;
                        board.setDirty();
                        if (s.winnersUsed >= def.race.winner_slots) {
                            board.onRaceExhaustedReplace(server, questId);
                        }
                    }
                }
            }

            long money = Math.round((def.reward.money) * CommonConfig.MONEY_REWARD_MULTIPLIER.get());
            long xp = Math.round((def.reward.xp) * CommonConfig.XP_REWARD_MULTIPLIER.get());
            if (money > 0) com.example.bcrpg.wallet.WalletCommandsHelper.deposit(p, money);
            if (xp > 0) com.example.bcrpg.xp.RpgXpCommandsHelper.add(p, xp);
            if (def.reward.items != null) {
                for (var it : def.reward.items) {
                    try {
                        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new net.minecraft.resources.ResourceLocation(it.id));
                        if (item != net.minecraft.world.item.Items.AIR) {
                            var stack = new net.minecraft.world.item.ItemStack(item, Math.max(1, it.count));
                            if (!p.getInventory().add(stack)) p.drop(stack, false);
                        }
                    } catch (Exception ignored) {}
                }
            }

            target.state = "CLAIMED";
            log.lastCompletedRotation.put(questId, board.rotationId);
            log.lastCompletedAtMs.put(questId, System.currentTimeMillis());
            String removeId = null;
            for (var e2 : log.active.entrySet()) if (e2.getValue() == target) { removeId = e2.getKey(); break; }
            if (removeId != null) log.active.remove(removeId);

            ok[0] = true;
        });

        if (ok[0]) {
            src.sendSuccess(Component.translatable("msg.bc_rpg.quest.claimed", def.title), false);
            return Command.SINGLE_SUCCESS;
        } else {
            return 0;
        }
    }

    private boolean hasGather(ServerPlayer p, String itemId, int need) {
        if (itemId == null || itemId.isEmpty()) return false;
        var reg = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var item = reg.get(new net.minecraft.resources.ResourceLocation(itemId));
        if (item == net.minecraft.world.item.Items.AIR) return false;
        int count = 0;
        for (var stack : p.getInventory().items) {
            if (!stack.isEmpty() && stack.getItem() == item) count += stack.getCount();
            if (count >= need) return true;
        }
        return false;
    }
}

