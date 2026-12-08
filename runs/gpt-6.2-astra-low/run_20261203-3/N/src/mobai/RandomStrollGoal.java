package mobai;

import java.util.EnumSet;

/** Idle wandering: now and then walks to a random reachable cell nearby. */
public class RandomStrollGoal extends Goal {
    private final Mob mob;
    private final int radius;
    private Cell wanted;

    public RandomStrollGoal(Mob mob, int radius) {
        this.mob = mob;
        this.radius = radius;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (mob.isStationary() || mob.getTarget() != null || mob.nextInt(10) != 0) {
            return false;
        }
        int dx = mob.nextInt(2 * radius + 1) - radius;
        int dz = mob.nextInt(2 * radius + 1) - radius;
        Cell c = mob.getCell().offset(dx, dz);
        if (c.equals(mob.getCell()) || !mob.canStandOn(c) || !mob.getNavigation().canReach(c)) {
            return false;
        }
        wanted = c;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.isStationary() && mob.getTarget() == null && !mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(wanted);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
