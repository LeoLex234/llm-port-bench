package mobai;

import java.util.HashMap;
import java.util.Map;

/** Damage dealt to a boss per attacker; the top threat is the preferred target. */
public class ThreatTable {
    private final Map<Entity, Float> threat = new HashMap<>();

    public void add(Entity attacker, float amount) {
        if (attacker == null || amount <= 0) {
            return;
        }
        threat.merge(attacker, amount, Float::sum);
    }

    public float get(Entity attacker) {
        return threat.getOrDefault(attacker, 0f);
    }

    public int size() {
        return threat.size();
    }

    /** The living attacker with the most threat; ties go to the lower entity id. */
    public Entity top() {
        Entity best = null;
        float bestValue = 0;
        for (Map.Entry<Entity, Float> e : threat.entrySet()) {
            if (!e.getKey().isAlive()) {
                continue;
            }
            float v = e.getValue();
            if (best == null || v > bestValue || (v == bestValue && e.getKey().getId() < best.getId())) {
                best = e.getKey();
                bestValue = v;
            }
        }
        return best;
    }

    /** Everybody loses a fraction of their threat (called once per second). */
    public void decay(float factor) {
        threat.replaceAll((k, v) -> v * factor);
        threat.values().removeIf(v -> v < 0.01f);
    }

    public void forget(Entity e) {
        threat.remove(e);
    }
}
