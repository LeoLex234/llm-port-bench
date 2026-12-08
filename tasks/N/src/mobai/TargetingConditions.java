package mobai;

/**
 * Decides whether an entity is a valid target for a mob. By default a target must be alive,
 * must be a survival-mode player if it is a player, and must be in line of sight.
 */
public final class TargetingConditions {
    private double range;
    private boolean mustSee = true;
    private boolean allowNonSurvival;

    private TargetingConditions() {
    }

    public static TargetingConditions forCombat() {
        return new TargetingConditions();
    }

    /** Maximum distance; 0 or less means unlimited. */
    public TargetingConditions range(double range) {
        this.range = range;
        return this;
    }

    public TargetingConditions ignoreLineOfSight() {
        this.mustSee = false;
        return this;
    }

    public TargetingConditions allowNonSurvival() {
        this.allowNonSurvival = true;
        return this;
    }

    public TargetingConditions copy() {
        TargetingConditions c = new TargetingConditions();
        c.range = range;
        c.mustSee = mustSee;
        c.allowNonSurvival = allowNonSurvival;
        return c;
    }

    /** The same conditions with a different maximum distance. */
    public TargetingConditions withRange(double newRange) {
        TargetingConditions c = forCombat();
        c.range = newRange;
        return c;
    }

    public boolean isMustSee() {
        return mustSee;
    }

    public double getRange() {
        return range;
    }

    public boolean test(Mob attacker, Entity target) {
        if (target == null || target == attacker || !target.isAlive()) {
            return false;
        }
        if (target instanceof Player && !allowNonSurvival && !((Player) target).getMode().isTargetable()) {
            return false;
        }
        if (range > 0 && attacker.distanceTo(target) > range) {
            return false;
        }
        return !mustSee || attacker.canSee(target);
    }
}
