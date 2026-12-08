package mcsim;

/** Cheap read-only summaries of the world, used by debug overlays. */
public final class WorldStats {
    private WorldStats() {
    }

    /** Number of light-absorbing blocks in a column. */
    public static int absorbingBlocks(World world, int x, int z) {
        int n = 0;
        for (int y = 0; y < Chunk.HEIGHT; y++) {
            if (world.getBlockState(new BlockPos(x, y, z)).absorbsLight()) {
                n++;
            }
        }
        return n;
    }

    /** Average surface height of the box. */
    public static double averageHeight(World world, int minX, int maxX, int minZ, int maxZ) {
        long sum = 0;
        int count = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                sum += world.getHeight(x, z);
                count++;
            }
        }
        return count == 0 ? 0 : (double) sum / count;
    }

    /** Fraction of the box's columns that are open to the sky at the given height. */
    public static double skyExposure(World world, int minX, int maxX, int minZ, int maxZ, int y) {
        int open = 0;
        int count = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                count++;
                if (world.canSeeSky(new BlockPos(x, y, z))) {
                    open++;
                }
            }
        }
        return count == 0 ? 0 : (double) open / count;
    }

    public static String describe(World world) {
        return "t=" + world.getGameTime() + " lightQueue=" + world.getLightEngine().pending()
                + " emitters=" + world.getLightEngine().emitterCount();
    }
}
