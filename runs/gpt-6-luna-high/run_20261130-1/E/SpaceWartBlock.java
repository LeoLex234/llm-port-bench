package dev.galacticraftlegacy.galacticraft.common.block;

import net.minecraft.world.level.block.NetherWartBlock;

/**
 * Port of planets/asteroids/blocks/BlockSpaceWart.java: behaves like nether wart (planted on soul sand, harvested like
 * nether wart). It has no item.
 */
public final class SpaceWartBlock extends NetherWartBlock {
    public SpaceWartBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isRandomlyTicking(net.minecraft.world.level.block.state.BlockState state) {
        return false;
    }
}
