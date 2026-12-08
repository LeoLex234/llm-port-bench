package mobai;

/** Periodically looks for the nearest entity of a type that may be attacked and locks onto it. */
public class NearestAttackableTargetGoal<T extends Entity> extends TargetGoal {
    private final Class<T> targetType;
    private final int randomInterval;
    private final TargetingConditions targetConditions;

    public NearestAttackableTargetGoal(Mob mob, Class<T> targetType, boolean mustSee, boolean mustReach) {
        this(mob, targetType, 10, mustSee, mustReach);
    }

    public NearestAttackableTargetGoal(Mob mob, Class<T> targetType, int randomInterval, boolean mustSee,
                                       boolean mustReach) {
        super(mob, mustSee, mustReach);
        this.targetType = targetType;
        this.randomInterval = randomInterval;
        TargetingConditions conditions = TargetingConditions.forCombat().range(mob.getFollowRange());
        if (!mustSee) {
            conditions.ignoreLineOfSight();
        }
        this.targetConditions = conditions;
    }

    @Override
    public boolean canUse() {
        if (randomInterval > 0 && mob.nextInt(randomInterval) != 0) {
            return false;
        }
        findTarget();
        return targetMob != null;
    }

    protected void findTarget() {
        targetMob = TargetingQuery.nearest(mob, targetType, targetConditions, c -> canAttack(c, targetConditions));
    }
}
