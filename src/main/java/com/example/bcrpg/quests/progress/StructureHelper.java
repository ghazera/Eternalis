package com.example.bcrpg.quests.progress;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Détection "dans une structure" via StructureManager#getStructureWithPieceAt.
 */
public class StructureHelper {

    public static boolean isInStructure(ServerLevel level, BlockPos pos, ResourceLocation structureId) {
        try {
            Object sm = level.getStructureManager(); // net.minecraft.world.level.levelgen.structure.StructureManager
            Method m = null;
            for (Method cand : sm.getClass().getMethods()) {
                if (cand.getName().equals("getStructureWithPieceAt") && cand.getParameterCount() == 1 && cand.getParameterTypes()[0] == BlockPos.class) {
                    m = cand; break;
                }
            }
            if (m == null) return false;

            Object opt = m.invoke(sm, pos);
            if (opt == null) return false;

            Object startObj;
            if (opt instanceof Optional) {
                Optional<?> o = (Optional<?>) opt;
                if (o.isEmpty()) return false;
                startObj = o.get();
            } else {
                startObj = opt;
            }

            Method getStructure = null;
            for (Method cand : startObj.getClass().getMethods()) {
                if (cand.getName().equals("getStructure") && cand.getParameterCount() == 0) {
                    getStructure = cand; break;
                }
            }
            if (getStructure == null) return false;

            Object structureObj = getStructure.invoke(startObj);
            if (!(structureObj instanceof Structure structure)) return false;

            var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
            ResourceLocation key = reg.getKey(structure);
            return key != null && key.equals(structureId);
        } catch (Throwable t) {
            return false;
        }
    }
}

