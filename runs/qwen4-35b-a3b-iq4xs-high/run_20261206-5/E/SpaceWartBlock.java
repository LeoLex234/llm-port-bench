package dev.galacticraftlegacy.galacticraft.common.block;

import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of planets/asteroids/blocks/BlockSpaceWart.java: behaves like nether wart (planted on soul sand, harvested like
 * nether wart). It has no item. BlockSpaceWart.java:8 calls func_149675_a(false) (setTickRandomly(false)), so the
 * space wart never grows; the 1.20.1 equivalent of that flag is an isRandomlyTicking override.
 */
public final class SpaceWartBlock extends NetherWartBlock {
    public SpaceWartBlock(Properties properties) {
        super(properties);
    }

    /** BlockSpaceWart.java:8 - setTickRandomly(false): the space wart is never randomly ticked, so it never ages. */
    @Override public boolean isRandomlyTicking(BlockState state) { return false; }
}
