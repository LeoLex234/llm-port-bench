package mobai;

import java.util.EnumSet;

/** Keeps its distance and shoots the target when it has a clear line. */
public class RangedAttackGoal extends Goal {
    private final Mob mob;
    private final int minDistance;
    private final int maxDistance;
    private int cooldown;
    private int shots;

    public RangedAttackGoal(Mob mob, int minDistance, int maxDistance) {
        this.mob = mob;
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public int getShots() {
        return shots;
    }

    @Override
    public boolean canUse() {
        Entity t = mob.getTarget();
        return t != null && t.isAlive();
    }

    @Override
    public void tick() {
        Entity t = mob.getTarget();
        if (t == null) {
            return;
        }
        double d = mob.distanceTo(t);
        if (cooldown > 0) {
            cooldown--;
        }
        if (d > maxDistance || !mob.canSee(t)) {
            if (mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(t.getCell());
            }
            return;
        }
        mob.getNavigation().stop();
        if (d >= minDistance && cooldown == 0) {
            new Projectile(mob.getWorld(), mob, mob.getAttackDamage()).fire(mob.getCell(), t.getCell(), maxDistance + 2);
            shots++;
            cooldown = 30;
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }
}
