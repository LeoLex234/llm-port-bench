package mobai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Entity lookups used by the target goals. */
public final class TargetingQuery {
    private TargetingQuery() {
    }

    /**
     * The nearest entity of the given type that satisfies the conditions (scoped to the mob's own
     * follow range) and the extra acceptance check, or null.
     */
    public static <T extends Entity> T nearest(Mob mob, Class<T> type, TargetingConditions conditions,
                                               Predicate<? super T> accept) {
        TargetingConditions scoped = conditions.withRange(mob.getFollowRange());
        List<T> candidates = new ArrayList<>(mob.getWorld().getEntitiesOfType(type));
        candidates.sort(Comparator.comparingDouble(mob::distanceTo));
        for (T candidate : candidates) {
            if (!scoped.test(mob, candidate)) {
                continue;
            }
            if (accept != null && !accept.test(candidate)) {
                continue;
            }
            return candidate;
        }
        return null;
    }

    /** All entities of the type within the radius, nearest first. */
    public static <T extends Entity> List<T> within(Mob mob, Class<T> type, double radius) {
        List<T> out = new ArrayList<>();
        for (T e : mob.getWorld().getEntitiesOfType(type)) {
            if (e != mob && e.isAlive() && mob.distanceTo(e) <= radius) {
                out.add(e);
            }
        }
        out.sort(Comparator.comparingDouble(mob::distanceTo));
        return out;
    }
}
