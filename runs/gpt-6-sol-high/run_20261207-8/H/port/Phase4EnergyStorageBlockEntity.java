package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.api.energy.EnergyConnection;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergySideConfig;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConstants;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public final class Phase4EnergyStorageBlockEntity extends GCEnergyBlockEntity {
    public Phase4EnergyStorageBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntities.PHASE4_ENERGY_STORAGE.get(), pos, state,
            GCEnergyConstants.DEFAULT_MACHINE_CAPACITY,
            GCEnergyConstants.DEFAULT_MACHINE_TRANSFER,
            GCEnergyConstants.DEFAULT_MACHINE_TRANSFER,
            testSides());
    }

    private static EnergySideConfig testSides() {
        return new EnergySideConfig(EnergyConnection.NONE)
            .set(Direction.NORTH, EnergyConnection.INPUT)
            .set(Direction.SOUTH, EnergyConnection.OUTPUT);
    }
}
