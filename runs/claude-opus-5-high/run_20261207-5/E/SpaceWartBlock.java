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

    /**
     * BlockSpaceWart.java:8 calls func_149675_a(false) (setTickRandomly(false)), so space wart never grows.
     * NetherWartBlock overrides isRandomlyTicking(BlockState) with AGE < 3 and so ignores the Properties flag;
     * the override has to be undone here (see example/LegacyTorchBlock.java:105).
     */
    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return false;
    }
}
