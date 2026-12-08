package mobai;

/** Retaliates against whoever last hurt the mob, regardless of sight or distance. */
public class HurtByTargetGoal extends TargetGoal {
    public HurtByTargetGoal(Mob mob) {
        super(mob, false, false);
    }

    @Override
    public boolean canUse() {
        Entity attacker = mob.getLastHurtBy();
        if (attacker == null || !attacker.isAlive()) {
            return false;
        }
        if (attacker instanceof Player && !((Player) attacker).getMode().isTargetable()) {
            return false;
        }
        targetMob = attacker;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        Entity current = mob.getTarget();
        return current != null && current.isAlive() && super.canContinueToUse();
    }
}
