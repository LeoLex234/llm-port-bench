package mcsim;

import java.util.Random;

/** Fills a rectangle of columns with simple hills: stone, dirt and a grass top. */
public class TerrainGenerator {
    private final long seed;
    private final int baseHeight;
    private final int amplitude;

    public TerrainGenerator(long seed, int baseHeight, int amplitude) {
        this.seed = seed;
        this.baseHeight = baseHeight;
        this.amplitude = amplitude;
    }

    /** Deterministic height for a column. */
    public int heightAt(int x, int z) {
        if (amplitude == 0) {
            return baseHeight;
        }
        Random r = new Random(seed ^ ((long) x * 341873128712L) ^ ((long) z * 132897987541L));
        int coarse = new Random(seed + (x >> 2) * 31L + (z >> 2) * 17L).nextInt(amplitude + 1);
        return baseHeight + (coarse + r.nextInt(2)) / 2;
    }

    /**
     * Generates the box (inclusive) and lights it completely. Returns the number of blocks placed.
     */
    public int generate(World world, int minX, int maxX, int minZ, int maxZ) {
        int placed = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int h = heightAt(x, z);
                for (int y = 0; y <= h; y++) {
                    BlockState s = y == h ? Blocks.GRASS : (y >= h - 3 ? Blocks.DIRT : Blocks.STONE);
                    if (world.setBlock(new BlockPos(x, y, z), s)) {
                        placed++;
                    }
                }
            }
        }
        world.settleLighting();
        return placed;
    }

    public int getBaseHeight() {
        return baseHeight;
    }
}
