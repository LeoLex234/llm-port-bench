package mcsim;

/** Plants a small tree: planks trunk with a leaf canopy on top. */
public final class TreeGenerator {
    private TreeGenerator() {
    }

    /**
     * Grows a tree whose trunk starts at base (the block above the ground).
     * Returns the position of the highest leaf block.
     */
    public static BlockPos grow(World world, BlockPos base, int trunkHeight) {
        for (int i = 0; i < trunkHeight; i++) {
            world.setBlock(base.above(i), Blocks.PLANKS);
        }
        BlockPos top = base.above(trunkHeight);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    if (corner || (dy == 1 && (Math.abs(dx) > 1 || Math.abs(dz) > 1))) {
                        continue;
                    }
                    BlockPos p = top.offset(dx, dy, dz);
                    if (world.isAir(p)) {
                        world.setBlock(p, Blocks.LEAVES);
                    }
                }
            }
        }
        return top.above();
    }
}
