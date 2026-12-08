package mcsim;

/** Basic solar panel: a 3x3 array of cells; every cell with open sky above it produces power. */
public class SolarPanel implements PowerGrid.Producer {
    public static final int GEN_PER_CELL = 10;

    private final World world;
    private final BlockPos center;

    public SolarPanel(World world, BlockPos center) {
        this.world = world;
        this.center = center;
    }

    public BlockPos getCenter() {
        return center;
    }

    /** Places the nine solar cell blocks of the array. */
    public void build() {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.setBlock(center.offset(dx, 0, dz), Blocks.SOLAR_CELL);
            }
        }
    }

    /**
     * How many of the nine cells currently see the sky. Uses the heightmap, which is updated
     * synchronously with the block change, rather than the stored sky light, which the light
     * engine only catches up on under its per-tick budget.
     */
    public int countClearCells() {
        int clear = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos above = center.offset(dx, 1, dz);
                if (above.y() >= world.getHeight(above.x(), above.z())) {
                    clear++;
                }
            }
        }
        return clear;
    }

    public int getGeneration() {
        if (!world.getDayNight().isDay()) {
            return 0;
        }
        int gen = countClearCells() * GEN_PER_CELL;
        return world.getWeather().isRaining() ? gen / 2 : gen;
    }

    @Override
    public int produce() {
        return getGeneration();
    }
}
