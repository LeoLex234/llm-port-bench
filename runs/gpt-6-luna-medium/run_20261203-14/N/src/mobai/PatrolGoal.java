package mobai;

import java.util.EnumSet;
import java.util.List;

/** Walks the waypoints in order, forever. */
public class PatrolGoal extends Goal {
    private final Mob mob;
    private final List<Cell> waypoints;
    private int next;
    private int visited;

    public PatrolGoal(Mob mob, List<Cell> waypoints) {
        this.mob = mob;
        this.waypoints = waypoints;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public int getVisited() {
        return visited;
    }

    public int getNextIndex() {
        return next;
    }

    @Override
    public boolean canUse() {
        return !waypoints.isEmpty() && mob.getTarget() == null && !mob.isStationary();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        Cell goal = waypoints.get(next);
        if (mob.getCell().equals(goal)) {
            visited++;
            next = (next + 1) % waypoints.size();
            goal = waypoints.get(next);
            mob.getNavigation().moveTo(goal);
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(goal);
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
