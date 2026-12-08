package mobai;

import java.util.ArrayList;
import java.util.List;

/** Collects "who hit whom" lines while a test scene runs. */
public class CombatLog {
    private final List<String> lines = new ArrayList<>();
    private final Faction factions;

    public CombatLog(Faction factions) {
        this.factions = factions;
    }

    public void record(long tick, Entity attacker, Entity victim, float amount) {
        lines.add(tick + ": " + attacker.getName() + " -> " + victim.getName() + " " + amount
                + (factions.isFriendly(attacker, victim) ? " (friendly fire)" : ""));
    }

    public List<String> getLines() {
        return lines;
    }

    public int count() {
        return lines.size();
    }

    public int friendlyFireCount() {
        int n = 0;
        for (String l : lines) {
            if (l.endsWith("(friendly fire)")) {
                n++;
            }
        }
        return n;
    }
}
