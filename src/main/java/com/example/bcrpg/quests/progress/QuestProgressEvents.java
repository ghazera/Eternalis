package com.example.bcrpg.quests.progress;

import com.example.bcrpg.config.CommonConfig;
import com.example.bcrpg.quests.board.ServerQuestBoard;
import com.example.bcrpg.quests.io.QuestDefinition;
import com.example.bcrpg.quests.log.QuestLogCapability;
import com.example.bcrpg.quests.log.QuestLogData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.Objects;

/**
 * Progression de quêtes via événements (kill, mine) + tick (travel/biome/structure).
 */
public class QuestProgressEvents {

    /* -------------------- KILL -------------------- */

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer sp)) return;
        var victim = e.getEntity();
        ResourceLocation victimId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());

        processForPlayer(sp, (player, level, board, log, def, in) -> {
            QuestDefinition.Step step = currentStep(def, in);
            if (step == null || !"kill".equalsIgnoreCase(step.type)) return;
            if (!contextOk(step, player, victim.blockPosition())) return;

            if (!matchesAnyEntity(step, victimId)) return;
            incrementProgressAndMaybeFinish(player, level, board, log, def, in, 1);
        });
    }

    private boolean matchesAnyEntity(QuestDefinition.Step step, ResourceLocation entityId) {
        if (step.targets != null && !step.targets.isEmpty()) {
            for (String t : step.targets) if (Objects.equals(t, entityId.toString())) return true;
            return false;
        }
        if (step.target != null && !step.target.isEmpty()) return step.target.equals(entityId.toString());
        return false;
    }

    /* -------------------- MINE -------------------- */

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer sp)) return;
        ServerLevel level = (ServerLevel) e.getPlayer().level; // 1.19.4: level est un champ
        ResourceLocation blockId = level.registryAccess().registryOrThrow(Registries.BLOCK).getKey(e.getState().getBlock());

        processForPlayer(sp, (player, lvl, board, log, def, in) -> {
            QuestDefinition.Step step = currentStep(def, in);
            if (step == null || !"mine".equalsIgnoreCase(step.type)) return;
            if (!contextOk(step, player, e.getPos())) return;

            if (!matchesAnyBlock(step, blockId)) return;
            incrementProgressAndMaybeFinish(player, lvl, board, log, def, in, 1);
        });
    }

    private boolean matchesAnyBlock(QuestDefinition.Step step, ResourceLocation blockId) {
        if (step.targets != null && !step.targets.isEmpty()) {
            for (String t : step.targets) if (Objects.equals(t, blockId.toString())) return true;
            return false;
        }
        if (step.target != null && !step.target.isEmpty()) return step.target.equals(blockId.toString());
        return false;
    }

    /* -------------------- TICK: biome/travel/structure + timers -------------------- */

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (!(e.player instanceof ServerPlayer sp)) return;

        ServerLevel level = (ServerLevel) sp.level; // 1.19.4
        var board = ServerQuestBoard.get(level.getServer());

        sp.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            long now = level.getGameTime();

            for (QuestLogData.Instance in : List.copyOf(log.active.values())) {
                // Timeout d'instance
                if (in.deadlineGameTime > 0 && now > in.deadlineGameTime) {
                    in.state = "FAILED";
                    continue;
                }

                var def = board.allQuests.get(in.questId);
                if (def == null) continue;

                QuestDefinition.Step step = currentStep(def, in);
                if (step == null) continue;

                // TRAVEL
                if ("travel".equalsIgnoreCase(step.type)) {
                    if (!dimensionOk(step, level)) continue;
                    int radius = (step.radius != null && step.radius > 0) ? step.radius : CommonConfig.TRAVEL_DEFAULT_RADIUS.get();
                    BlockPos target = step.pos != null ? new BlockPos(step.pos.x, step.pos.y, step.pos.z) : sp.blockPosition();
                    if (sp.blockPosition().distManhattan(target) <= radius) {
                        finishCurrentStep(sp, level, board, log, def, in);
                    }
                }

                // BIOME
                if ("biome".equalsIgnoreCase(step.type) && step.biome != null && !step.biome.isEmpty()) {
                    ResourceLocation biomeId = getBiomeId(level, sp.blockPosition());
                    if (biomeId != null && biomeId.toString().equals(step.biome)) {
                        finishCurrentStep(sp, level, board, log, def, in);
                    }
                }

                // STRUCTURE
                if ("structure".equalsIgnoreCase(step.type) && step.structure != null && !step.structure.isEmpty()) {
                    if (!dimensionOk(step, level)) continue;
                    if (StructureHelper.isInStructure(level, sp.blockPosition(), new ResourceLocation(step.structure))) {
                        finishCurrentStep(sp, level, board, log, def, in);
                    }
                }
            }
        });
    }

    /* -------------------- Utils progression -------------------- */

    @FunctionalInterface
    private interface InstanceVisitor {
        void apply(ServerPlayer player, ServerLevel level, ServerQuestBoard board, QuestLogData log, QuestDefinition def, QuestLogData.Instance in);
    }

    private void processForPlayer(ServerPlayer sp, InstanceVisitor visitor) {
        ServerLevel level = (ServerLevel) sp.level;
        var board = ServerQuestBoard.get(level.getServer());
        sp.getCapability(QuestLogCapability.QUEST_LOG_CAP).ifPresent(log -> {
            for (QuestLogData.Instance in : List.copyOf(log.active.values())) {
                var def = board.allQuests.get(in.questId);
                if (def == null) continue;
                visitor.apply(sp, level, board, log, def, in);
            }
        });
    }

    private QuestDefinition.Step currentStep(QuestDefinition def, QuestLogData.Instance in) {
        int steps = (def.steps == null || def.steps.isEmpty()) ? 1 : def.steps.size();
        if (in.stepIndex >= steps) return null;
        if (steps == 1 && (def.steps == null || def.steps.isEmpty())) {
            QuestDefinition.Step s = new QuestDefinition.Step();
            s.type = def.type;
            s.target = def.target;
            s.targets = def.targets;
            s.count = def.count;
            s.biome = def.biome;
            s.structure = def.structure;
            s.pos = def.pos;
            s.radius = def.radius;
            s.dimension = def.dimension;
            return s;
        } else {
            return def.steps.get(in.stepIndex);
        }
    }

    private boolean contextOk(QuestDefinition.Step step, ServerPlayer sp, BlockPos eventPos) {
        ServerLevel level = (ServerLevel) sp.level;
        if (!dimensionOk(step, level)) return false;
        if (step.context != null && step.context.structure != null && !step.context.structure.isEmpty()) {
            if (!StructureHelper.isInStructure(level, eventPos, new ResourceLocation(step.context.structure))) return false;
        }
        if (step.context != null && step.context.biome != null && !step.context.biome.isEmpty()) {
            ResourceLocation biomeId = getBiomeId(level, eventPos);
            if (biomeId == null || !biomeId.toString().equals(step.context.biome)) return false;
        }
        return true;
    }

    private boolean dimensionOk(QuestDefinition.Step step, ServerLevel level) {
        if (step.dimension == null || step.dimension.isEmpty()) return true;
        return level.dimension().location().toString().equals(step.dimension);
    }

    private ResourceLocation getBiomeId(ServerLevel level, BlockPos pos) {
        Holder<net.minecraft.world.level.biome.Biome> h = level.getBiome(pos);
        return h.unwrapKey().map(ResourceKey::location).orElse(null);
    }

// 1) Remplacer votre méthode finishCurrentStep(...) par :
private static void finishCurrentStep(ServerPlayer sp, ServerLevel level, ServerQuestBoard board,
                                      com.example.bcrpg.quests.log.QuestLogData log,
                                      com.example.bcrpg.quests.io.QuestDefinition def,
                                      com.example.bcrpg.quests.log.QuestLogData.Instance in) {
    in.stepIndex += 1;
    com.example.bcrpg.quests.log.QuestLogProvider.set(sp, log);

    // Auto-complete si dernière étape franchie
    com.example.bcrpg.quests.logic.QuestAuto.tryComplete(sp, level, board, log, def, in);
}

// 2) Remplacer votre méthode incrementProgressAndMaybeFinish(...) par :
private static void incrementProgressAndMaybeFinish(ServerPlayer sp, ServerLevel level, ServerQuestBoard board,
                                                   com.example.bcrpg.quests.log.QuestLogData log,
                                                   com.example.bcrpg.quests.io.QuestDefinition def,
                                                   com.example.bcrpg.quests.log.QuestLogData.Instance in,
                                                   int delta) {
    if (def.count == null) return;
    in.progress = Math.min(Integer.MAX_VALUE, in.progress + delta);
    com.example.bcrpg.quests.log.QuestLogProvider.set(sp, log);

    // Auto-complete si seuil atteint
    com.example.bcrpg.quests.logic.QuestAuto.tryComplete(sp, level, board, log, def, in);
}

    private void giveRewards(ServerPlayer p, QuestDefinition def) {
        long money = Math.round(def.reward.money * CommonConfig.MONEY_REWARD_MULTIPLIER.get());
        long xp    = Math.round(def.reward.xp    * CommonConfig.XP_REWARD_MULTIPLIER.get());

        if (money > 0) com.example.bcrpg.wallet.WalletCommandsHelper.deposit(p, money);
        if (xp > 0) com.example.bcrpg.xp.RpgXpCommandsHelper.add(p, xp);

        if (def.reward.items != null) {
            for (var it : def.reward.items) {
                try {
                    var item = BuiltInRegistries.ITEM.get(new ResourceLocation(it.id));
                    if (item != net.minecraft.world.item.Items.AIR) {
                        var stack = new net.minecraft.world.item.ItemStack(item, Math.max(1, it.count));
                        if (!p.getInventory().add(stack)) p.drop(stack, false);
                    }
                } catch (Exception ignored) {}
            }
        }
    }
}

