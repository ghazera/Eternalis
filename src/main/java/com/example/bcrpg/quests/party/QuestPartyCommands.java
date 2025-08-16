package com.example.bcrpg.quests.party;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogCapability;
import com.example.bcrpg.quests.log.QuestLogData;
import com.mojang.brigadier.Command;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Invitations coop minimalistes:
 * /quest invite <player> <questId>
 */
public class QuestPartyCommands {

    @SubscribeEvent
    public void onRegister(RegisterCommandsEvent e) {
        var d = e.getDispatcher();
        d.register(Commands.literal("quest")
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(net.minecraft.commands.Commands.argument("id", net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                        .executes(ctx -> {
                                            ServerPlayer inviter = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            String qid = net.minecraft.commands.arguments.ResourceLocationArgument.getId(ctx, "id").toString();
                                            return invite(ctx.getSource(), inviter, target, qid);
                                        })))));
    }

    private int invite(CommandSourceStack src, ServerPlayer inviter, ServerPlayer target, String questId) {
        var server = src.getServer();
        var board = ServerQuestBoard.get(server);
        QuestDefinition def = board.allQuests.get(questId);
        if (def == null) {
            src.sendFailure(Component.literal("Quête inconnue: " + questId));
            return 0;
        }
        if (!"coop".equalsIgnoreCase(def.enlist)) {
            src.sendFailure(Component.literal("Cette quête n'est pas en coop."));
            return 0;
        }

        final QuestLogData.Instance[] inviterInst = {null};
        inviter.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            for (var in : log.active.values()) {
                if (questId.equals(in.questId)) { inviterInst[0] = in; break; }
            }
        });
        if (inviterInst[0] == null) {
            src.sendFailure(Component.literal("Vous n'avez pas cette quête active."));
            return 0;
        }
        // Crée un partyId si absent
        if (inviterInst[0].partyId == null || inviterInst[0].partyId.isEmpty()) {
            inviterInst[0].partyId = UUID.randomUUID().toString();
        }

        final boolean[] ok = {false};
        target.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(tlog -> {
            for (var in : tlog.active.values()) if (questId.equals(in.questId)) {
                src.sendFailure(Component.literal("Le joueur a déjà cette quête."));
                return;
            }
            int coopMax = def.coop_max != null ? def.coop_max : CommonConfig.DEFAULT_COOP_MAX.get();
            AtomicInteger countParty = new AtomicInteger(1); // inviter
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(plog -> {
                    for (var in : plog.active.values()) {
                        if (questId.equals(in.questId) && inviterInst[0].partyId.equals(in.partyId)) {
                            countParty.incrementAndGet();
                        }
                    }
                });
            }
            if (countParty.get() >= coopMax) {
                src.sendFailure(Component.literal("Équipe pleine ("+coopMax+")."));
                return;
            }
            QuestLogData.Instance newIn = new QuestLogData.Instance();
            newIn.instanceId = UUID.randomUUID().toString();
            newIn.questId = questId;
            newIn.enlist = "coop";
            newIn.partyId = inviterInst[0].partyId;
            long now = server.overworld().getGameTime();
            long limit = def.time_limit_seconds != null ? def.time_limit_seconds : 0;
            newIn.acceptedGameTime = now;
            newIn.deadlineGameTime = limit > 0 ? now + limit*20L : now + 3600*20L;
            tlog.active.put(newIn.instanceId, newIn);
            ok[0] = true;
        });

        if (ok[0]) {
            src.sendSuccess(Component.literal("Invitation réussie. "+target.getName().getString()+" rejoint votre quête."), false);
            target.sendSystemMessage(Component.literal("Vous avez rejoint la quête: "+questId+" (coop)."));
            return Command.SINGLE_SUCCESS;
        } else {
            return 0;
        }
    }
}

