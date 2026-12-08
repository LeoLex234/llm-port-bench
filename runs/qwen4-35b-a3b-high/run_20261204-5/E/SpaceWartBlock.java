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

    /** BlockSpaceWart.java:8: func_149675_a(false) (setTickRandomly(false)) turns off the random ticking
     *  that BlockNetherWart enables, so space wart never grows. */
    @Override public boolean isRandomlyTicking(BlockState state) { return false; }
}
