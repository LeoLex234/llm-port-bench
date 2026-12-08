package mobai;

/**
 * Skeleton boss. Original rule: picks a player within 20 tiles without needing to see them,
 * as long as the player can be walked to.
 */
public class SkeletonBoss extends Mob {
    public SkeletonBoss(GridWorld world, Cell cell, long seed) {
        super(world, "SkeletonBoss", cell, 100, seed, 20, 4);
        goalSelector.add(1, new MeleeAttackGoal(this));
        goalSelector.add(5, new RandomStrollGoal(this, 6));
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Player.class, false, true));
    }
}
