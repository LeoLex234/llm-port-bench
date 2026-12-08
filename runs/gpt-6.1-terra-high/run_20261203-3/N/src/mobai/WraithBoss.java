package mobai;

/** Flying boss: needs to see the player, and flies over pits and glass. */
public class WraithBoss extends Mob {
    public WraithBoss(GridWorld world, Cell cell, long seed) {
        super(world, "WraithBoss", cell, 60, seed, 18, 5);
        goalSelector.add(1, new MeleeAttackGoal(this));
        goalSelector.add(5, new RandomStrollGoal(this, 7));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, true, true));
    }

    @Override
    protected Navigation createNavigation() {
        return new FlyingNavigation(this, world);
    }

    @Override
    public boolean canStandOn(Cell c) {
        return !world.blocksMovementForFlyers(c.x(), c.z());
    }

    @Override
    public boolean canOpenDoors() {
        return false;
    }
}
