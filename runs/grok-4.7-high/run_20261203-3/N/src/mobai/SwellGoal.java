package mobai;

import java.util.EnumSet;

/** Creeper behaviour: stop and swell when the target is close, then explode. */
public class SwellGoal extends Goal {
    public static final int FUSE_TICKS = 30;
    public static final double TRIGGER_DISTANCE = 2.5;
    public static final double BLAST_RADIUS = 3.5;
    public static final float BLAST_DAMAGE = 8;

    private final Mob mob;
    private int fuse;
    private boolean exploded;

    public SwellGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public int getFuse() {
        return fuse;
    }

    public boolean hasExploded() {
        return exploded;
    }

    @Override
    public boolean canUse() {
        Entity t = mob.getTarget();
        return t != null && t.isAlive() && mob.distanceTo(t) <= TRIGGER_DISTANCE;
    }

    @Override
    public void start() {
        mob.getNavigation().stop();
        fuse = 0;
    }

    @Override
    public void tick() {
        Entity t = mob.getTarget();
        if (t == null || mob.distanceTo(t) > TRIGGER_DISTANCE + 1) {
            fuse = Math.max(0, fuse - 1);
            return;
        }
        if (++fuse >= FUSE_TICKS) {
            for (Player p : mob.getWorld().getEntitiesOfType(Player.class)) {
                if (mob.distanceTo(p) <= BLAST_RADIUS) {
                    p.hurt(mob, BLAST_DAMAGE);
                }
            }
            exploded = true;
            mob.setHealth(0);
        }
    }

    @Override
    public void stop() {
        fuse = 0;
    }
}
