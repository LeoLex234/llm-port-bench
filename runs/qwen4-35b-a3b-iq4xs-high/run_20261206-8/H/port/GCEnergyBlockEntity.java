package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.api.energy.EnergyCapabilityHelper;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergyConnection;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergySideConfig;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public abstract class GCEnergyBlockEntity extends GCBaseBlockEntity {
    private final GCEnergyStorage energy;
    private final EnergySideConfig sideConfig;
    private LazyOptional<IEnergyStorage> unsided = LazyOptional.empty();
    private final Map<Direction, LazyOptional<IEnergyStorage>> sided = new EnumMap<>(Direction.class);

    protected GCEnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                  int capacity, int maxReceive, int maxExtract,
                                  EnergySideConfig sideConfig) {
        super(type, pos, state);
        this.sideConfig = sideConfig;
        this.energy = new GCEnergyStorage(capacity, maxReceive, maxExtract, 0) {
            @Override
            protected void onEnergyChanged() {
                contentsChanged();
            }
        };
        rebuildCapabilities();
    }

    public final GCEnergyStorage energyStorage() {
        return energy;
    }

    public final EnergySideConfig energySides() {
        return sideConfig;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energy.saveToTag(tag);
        sideConfig.save(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.loadFromTag(tag);
        sideConfig.load(tag);
        rebuildCapabilities();
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) {
            return (side == null ? unsided : sided.get(side)).cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        unsided.invalidate();
        sided.values().forEach(LazyOptional::invalidate);
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        rebuildCapabilities();
    }

    private void rebuildCapabilities() {
        unsided.invalidate();
        sided.values().forEach(LazyOptional::invalidate);
        sided.clear();
        unsided = LazyOptional.of(() -> energy);
        for (Direction direction : Direction.values()) {
            EnergyConnection connection = sideConfig.get(direction);
            sided.put(direction, LazyOptional.of(() -> EnergyCapabilityHelper.forConnection(energy, connection)));
        }
    }
}
