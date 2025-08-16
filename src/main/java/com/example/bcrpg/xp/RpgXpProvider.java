package com.example.bcrpg.xp;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.example.bcrpg.BCRpg;

public class RpgXpProvider implements ICapabilitySerializable<CompoundTag>, ICapabilityProvider {
    public static final ResourceLocation ID = new ResourceLocation(BCRpg.MODID, "rpg_xp");

    private final RpgXp xp = new RpgXp();
    private final LazyOptional<IRpgXp> optional = LazyOptional.of(() -> xp);

    public RpgXp getImpl() { return xp; }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == RpgXpCapability.RPG_XP_CAP ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return xp.saveNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        xp.loadNBT(nbt);
    }
}

