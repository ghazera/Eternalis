package com.example.bcrpg.wallet;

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

/**
 * Provider/NBT pour la capability Wallet sur un joueur.
 */
public class WalletProvider implements ICapabilitySerializable<CompoundTag>, ICapabilityProvider {
    public static final ResourceLocation ID = new ResourceLocation(BCRpg.MODID, "wallet");

    private final Wallet wallet = new Wallet();
    private final LazyOptional<IWallet> optional = LazyOptional.of(() -> wallet);

    public Wallet getWallet() {
        return wallet;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == WalletCapability.WALLET_CAP ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return wallet.saveNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        wallet.loadNBT(nbt);
    }
}

