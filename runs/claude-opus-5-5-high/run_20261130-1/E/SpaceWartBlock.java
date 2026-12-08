package dev.galacticraftlegacy.galacticraft.common.block;

import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of planets/asteroids/blocks/BlockSpaceWart.java: behaves like nether wart (planted on soul sand, harvested like
 * nether wart). It has no item.
 */
public final class SpaceWartBlock extends NetherWartBlock {
    public SpaceWartBlock(Properties properties) {
        super(properties);
    }

    /** BlockSpaceWart.java:8 setTickRandomly(false): never random-ticks, so it never grows (NetherWartBlock ticks while AGE < 3). */
    @Override public boolean isRandomlyTicking(BlockState state) { return false; }
}
