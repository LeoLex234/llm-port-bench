package mcsim;

import java.util.List;

/** Integer block coordinate. */
public record BlockPos(int x, int y, int z) {
    public BlockPos offset(int dx, int dy, int dz) {
        return new BlockPos(x + dx, y + dy, z + dz);
    }

    public BlockPos above() {
        return offset(0, 1, 0);
    }

    public BlockPos below() {
        return offset(0, -1, 0);
    }

    public BlockPos above(int n) {
        return offset(0, n, 0);
    }

    public BlockPos below(int n) {
        return offset(0, -n, 0);
    }

    public int chunkX() {
        return x >> 4;
    }

    public int chunkZ() {
        return z >> 4;
    }

    /** The six face neighbours: down, up, north, south, west, east. */
    public List<BlockPos> neighbors() {
        return List.of(below(), above(), offset(0, 0, -1), offset(0, 0, 1), offset(-1, 0, 0), offset(1, 0, 0));
    }

    public int distManhattan(BlockPos o) {
        return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
