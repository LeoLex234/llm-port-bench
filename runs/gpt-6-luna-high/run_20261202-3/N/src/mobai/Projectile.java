package mobai;

/** An arrow: flies in a straight line over the grid and hits the first living entity or wall. */
public class Projectile {
    public enum Result { HIT_ENTITY, HIT_WALL, MISSED }

    private final GridWorld world;
    private final Entity shooter;
    private final float damage;
    private Entity victim;
    private Cell landed;

    public Projectile(GridWorld world, Entity shooter, float damage) {
        this.world = world;
        this.shooter = shooter;
        this.damage = damage;
    }

    public Entity getVictim() {
        return victim;
    }

    public Cell getLanded() {
        return landed;
    }

    /** Fires towards the target cell; the arrow travels at most maxRange tiles. */
    public Result fire(Cell from, Cell to, int maxRange) {
        int x = from.x();
        int z = from.z();
        int dx = Math.abs(to.x() - x);
        int dz = Math.abs(to.z() - z);
        int sx = Integer.compare(to.x(), x);
        int sz = Integer.compare(to.z(), z);
        int err = dx - dz;
        for (int step = 0; step < maxRange; step++) {
            if (x == to.x() && z == to.z()) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dz) {
                err -= dz;
                x += sx;
            }
            if (e2 < dx) {
                err += dx;
                z += sz;
            }
            if (world.blocksSight(x, z)) {
                landed = new Cell(x, z);
                return Result.HIT_WALL;
            }
            for (Entity e : world.getEntities()) {
                if (e != shooter && e.isAlive() && e.getCell().x() == x && e.getCell().z() == z) {
                    e.hurt(shooter, damage);
                    victim = e;
                    landed = e.getCell();
                    return Result.HIT_ENTITY;
                }
            }
        }
        landed = new Cell(x, z);
        return Result.MISSED;
    }
}
