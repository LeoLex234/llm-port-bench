package mobai;

import java.util.EnumSet;

/** Pack behaviour: if a nearby ally of the same kind was hurt, go after whoever hurt it. */
public class HelpAlliesGoal extends Goal {
    public static final double CALL_RADIUS = 8;

    private final Mob mob;
    private Entity culprit;

    public HelpAlliesGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (mob.getTarget() != null) {
            return false;
        }
        for (Mob ally : TargetingQuery.within(mob, mob.getClass(), CALL_RADIUS)) {
            Entity attacker = ally.getLastHurtBy();
            if (attacker != null && attacker.isAlive() && attacker != mob && targetable(attacker)) {
                culprit = attacker;
                return true;
            }
        }
        return false;
    }

    private static boolean targetable(Entity e) {
        return !(e instanceof Player) || ((Player) e).getMode().isTargetable();
    }

    @Override
    public boolean canContinueToUse() {
        Entity t = mob.getTarget();
        return t != null && t.isAlive() && targetable(t) && mob.distanceTo(t) <= mob.getFollowRange() * 2;
    }

    @Override
    public void start() {
        mob.setTarget(culprit);
    }

    @Override
    public void stop() {
        mob.setTarget(null);
        culprit = null;
    }
}
