package mcsim;

/** Spherical blast: removes everything weaker than stone inside the radius. */
public class ExplosionSystem {
    private final World world;
    private int explosions;
    private int blocksDestroyed;

    public ExplosionSystem(World world) {
        this.world = world;
    }

    public int getExplosions() {
        return explosions;
    }

    public int getBlocksDestroyed() {
        return blocksDestroyed;
    }

    private static boolean resists(BlockState s) {
        return s.is("stone");
    }

    /** Returns how many blocks were destroyed. */
    public int explode(BlockPos centre, int radius) {
        explosions++;
        int destroyed = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) {
                        continue;
                    }
                    BlockPos p = centre.offset(dx, dy, dz);
                    BlockState s = world.getBlockState(p);
                    if (s.isAir() || resists(s)) {
                        continue;
                    }
                    if (world.setBlock(p, Blocks.AIR)) {
                        destroyed++;
                    }
                }
            }
        }
        blocksDestroyed += destroyed;
        return destroyed;
    }
}
