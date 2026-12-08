package mobai;

/** Skeleton archer: needs to see the player to notice them, then shoots from range. */
public class Archer extends Mob {
    private final RangedAttackGoal ranged;

    public Archer(GridWorld world, Cell cell, long seed) {
        super(world, "Archer", cell, 20, seed, 12, 2);
        ranged = new RangedAttackGoal(this, 3, 8);
        goalSelector.add(2, ranged);
        goalSelector.add(6, new RandomStrollGoal(this, 4));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, true, false));
    }

    public RangedAttackGoal getRanged() {
        return ranged;
    }
}
