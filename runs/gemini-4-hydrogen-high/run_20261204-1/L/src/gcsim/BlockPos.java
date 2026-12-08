package gcsim;

public record BlockPos(int x, int y, int z) {
    public BlockPos relative(Direction dir) {
        return relative(dir, 1);
    }

    public BlockPos relative(Direction dir, int n) {
        return new BlockPos(x + dir.getStepX() * n, y + dir.getStepY() * n, z + dir.getStepZ() * n);
    }

    public BlockPos above() {
        return relative(Direction.UP);
    }

    public BlockPos below() {
        return relative(Direction.DOWN);
    }

    public int distManhattan(BlockPos other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y) + Math.abs(z - other.z);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
