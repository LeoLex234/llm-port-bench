package mcsim;

import java.util.ArrayList;
import java.util.List;

/** While it rains in a cold biome, the top of every exposed column collects a snow layer count. */
public class SnowSystem {
    public static final int MAX_LAYERS = 8;

    private final World world;
    private final List<int[]> columns = new ArrayList<>();
    private final int[] layers;

    public SnowSystem(World world, int minX, int maxX, int minZ, int maxZ) {
        this.world = world;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                columns.add(new int[]{x, z});
            }
        }
        this.layers = new int[columns.size()];
    }

    public int getLayers(int x, int z) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i)[0] == x && columns.get(i)[1] == z) {
                return layers[i];
            }
        }
        return 0;
    }

    /** One snowfall step; returns the number of columns that gained a layer. */
    public int tick() {
        int gained = 0;
        for (int i = 0; i < columns.size(); i++) {
            int x = columns.get(i)[0];
            int z = columns.get(i)[1];
            BlockPos surface = new BlockPos(x, world.getHeight(x, z), z);
            if (layers[i] < MAX_LAYERS && world.isRainingAt(surface)) {
                layers[i]++;
                gained++;
            }
        }
        return gained;
    }
}
