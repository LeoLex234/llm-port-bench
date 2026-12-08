package mcsim;

/** Dirt turns into grass when it is bright, grass turns back into dirt when it is buried in darkness. */
public class GrassSystem {
    public static final int SPREAD_BRIGHTNESS = 9;
    public static final int DIE_BRIGHTNESS = 4;

    private final World world;
    private int converted;

    public GrassSystem(World world) {
        this.world = world;
    }

    public int getConverted() {
        return converted;
    }

    /** One random tick of the block at pos. Returns true if the block changed. */
    public boolean tick(BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        BlockPos above = pos.above();
        if (state.is("dirt")) {
            if (world.isAir(above) && world.getBrightness(above) >= SPREAD_BRIGHTNESS && hasGrassNeighbour(pos)) {
                world.setBlock(pos, Blocks.GRASS);
                converted++;
                return true;
            }
            return false;
        }
        if (state.is("grass")) {
            boolean covered = world.getBlockState(above).blocksLight();
            if (covered && !world.canSeeSky(above) && world.getBrightness(above) < DIE_BRIGHTNESS) {
                world.setBlock(pos, Blocks.DIRT);
                converted++;
                return true;
            }
        }
        return false;
    }

    private boolean hasGrassNeighbour(BlockPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && world.getBlockState(pos.offset(dx, 0, dz)).is("grass")) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Ticks every column of the box once at its surface. Returns the number of changed blocks. */
    public int tickArea(int minX, int maxX, int minZ, int maxZ) {
        int changed = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos surface = new BlockPos(x, Math.max(0, world.getHeight(x, z) - 1), z);
                if (tick(surface)) {
                    changed++;
                }
            }
        }
        return changed;
    }
}
