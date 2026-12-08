package mobai;

import java.util.EnumSet;

/**
 * Base class of the goals that choose a target.
 *
 * mustSee: the mob has to keep seeing the target to hold on to it (it gives up after 60 ticks
 * without sight). mustReach: the target has to be reachable on foot.
 */
public abstract class TargetGoal extends Goal {
    private static final int UNSEEN_LIMIT = 60;
    private static final int REACH_CHECK_INTERVAL = 10;

    protected final Mob mob;
    protected final boolean mustSee;
    protected final boolean mustReach;
    protected Entity targetMob;
    private int unseenTicks;
    private int reachTimer;

    protected TargetGoal(Mob mob, boolean mustSee, boolean mustReach) {
        this.mob = mob;
        this.mustSee = mustSee;
        this.mustReach = mustReach;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    /** Whether the candidate may be attacked under the given conditions, including reachability. */
    protected boolean canAttack(Entity candidate, TargetingConditions conditions) {
        if (candidate == null || !conditions.test(mob, candidate)) {
            return false;
        }
        return !mustReach || mob.getNavigation().canReach(candidate);
    }

    @Override
    public boolean canContinueToUse() {
        Entity current = mob.getTarget();
        if (current == null || !current.isAlive()) {
            return false;
        }
        if (current instanceof Player && !((Player) current).getMode().isTargetable()) {
            return false;
        }
        double range = mob.getFollowRange();
        if (range > 0 && mob.distanceTo(current) > range) {
            return false;
        }
        if (mustSee) {
            if (mob.canSee(current)) {
                unseenTicks = 0;
            } else if (++unseenTicks > UNSEEN_LIMIT) {
                return false;
            }
        }
        if (mustReach && ++reachTimer >= REACH_CHECK_INTERVAL) {
            reachTimer = 0;
            if (!mob.getNavigation().canReach(current)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void start() {
        mob.setTarget(targetMob);
        unseenTicks = 0;
        reachTimer = 0;
    }

    @Override
    public void stop() {
        mob.setTarget(null);
        targetMob = null;
    }
}
