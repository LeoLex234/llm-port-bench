package mobai;

import java.util.EnumSet;

/** Runs away from whoever hurt the mob, to the reachable cell (within 8 tiles) farthest from them. */
public class PanicGoal extends Goal {
    public static final int RADIUS = 8;
    public static final int PANIC_TICKS = 100;

    private final Mob mob;
    private int ticks;

    public PanicGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Entity attacker = mob.getLastHurtBy();
        return attacker != null && attacker.isAlive() && mob.getHealth() < mob.getMaxHealth();
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < PANIC_TICKS && canUse();
    }

    @Override
    public void start() {
        ticks = 0;
        flee();
    }

    private void flee() {
        Entity attacker = mob.getLastHurtBy();
        if (attacker == null) {
            return;
        }
        Cell best = null;
        double bestDist = mob.getCell().dist(attacker.getCell());
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                Cell c = mob.getCell().offset(dx, dz);
                if (!mob.canStandOn(c) || !mob.getNavigation().canReach(c)) {
                    continue;
                }
                double d = c.dist(attacker.getCell());
                if (d > bestDist) {
                    bestDist = d;
                    best = c;
                }
            }
        }
        if (best != null) {
            mob.getNavigation().moveTo(best);
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (mob.getNavigation().isDone()) {
            flee();
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
