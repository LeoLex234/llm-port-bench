package mobai;

/** Flying walkers cross pits, glass and doors; only solid walls stop them. */
public class FlyingNavigation extends Navigation {
    public FlyingNavigation(Mob mob, GridWorld world) {
        super(mob, world);
    }

    @Override
    protected boolean walkable(Cell c) {
        return !getWorld().blocksMovementForFlyers(c.x(), c.z());
    }
}
