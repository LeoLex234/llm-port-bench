package mobai;

/** Ray test between two cells: opaque tiles in between block the view. */
public final class LineOfSight {
    private LineOfSight() {
    }

    public static boolean canSee(GridWorld world, Cell from, Cell to) {
        int x = from.x();
        int z = from.z();
        int dx = Math.abs(to.x() - x);
        int dz = Math.abs(to.z() - z);
        int sx = Integer.compare(to.x(), x);
        int sz = Integer.compare(to.z(), z);
        int err = dx - dz;
        while (x != to.x() || z != to.z()) {
            int e2 = 2 * err;
            if (e2 > -dz) {
                err -= dz;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                z += sz;
            }
            if ((x != to.x() || z != to.z()) && world.blocksSight(x, z)) {
                return false;
            }
        }
        return true;
    }
}
