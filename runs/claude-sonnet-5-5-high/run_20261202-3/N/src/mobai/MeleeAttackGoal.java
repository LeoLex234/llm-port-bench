package mobai;

import java.util.EnumSet;

/** Walks to the current target and hits it when adjacent. */
public class MeleeAttackGoal extends Goal {
    private static final int REPATH_INTERVAL = 4;
    private static final double REACH = 1.5;

    private final Mob mob;
    private int repathTimer;

    public MeleeAttackGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        Entity t = mob.getTarget();
        return t != null && t.isAlive();
    }

    @Override
    public void start() {
        repathTimer = 0;
    }

    @Override
    public void tick() {
        Entity t = mob.getTarget();
        if (t == null) {
            return;
        }
        if (mob.distanceTo(t) <= REACH) {
            mob.getNavigation().stop();
            if (mob.tryAttackCooldown()) {
                t.hurt(mob, mob.getAttackDamage());
            }
            return;
        }
        if (--repathTimer <= 0) {
            repathTimer = REPATH_INTERVAL;
            mob.getNavigation().moveTo(t.getCell());
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
