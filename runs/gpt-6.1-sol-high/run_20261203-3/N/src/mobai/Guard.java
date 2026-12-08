package mobai;

import java.util.List;

/** Town guard: patrols and attacks zombies it can see and walk to. */
public class Guard extends Mob {
    private final PatrolGoal patrol;

    public Guard(GridWorld world, Cell cell, long seed, List<Cell> route) {
        super(world, "Guard", cell, 40, seed, 14, 6);
        patrol = new PatrolGoal(this, route);
        goalSelector.add(1, new MeleeAttackGoal(this));
        goalSelector.add(4, patrol);
        targetSelector.add(1, new HurtByTargetGoal(this));
        targetSelector.add(2, new NearestAttackableTargetGoal<>(this, Zombie.class, 5, true, true));
    }

    public PatrolGoal getPatrol() {
        return patrol;
    }
}
