package mobai;

/** A tile coordinate on the grid map. */
public record Cell(int x, int z) {
    public int distSqr(Cell o) {
        int dx = x - o.x;
        int dz = z - o.z;
        return dx * dx + dz * dz;
    }

    public double dist(Cell o) {
        return Math.sqrt(distSqr(o));
    }

    public Cell offset(int dx, int dz) {
        return new Cell(x + dx, z + dz);
    }

    @Override
    public String toString() {
        return "(" + x + "," + z + ")";
    }
}
