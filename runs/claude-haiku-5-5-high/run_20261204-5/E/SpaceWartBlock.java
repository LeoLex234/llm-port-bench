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

    // original_BlockSpaceWart.java:8 this.func_149675_a(false) (setTickRandomly(false)): space wart never grows.
    // NetherWartBlock.isRandomlyTicking would return age < 3, so override it to stay off at every age.
    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return false;
    }
}
