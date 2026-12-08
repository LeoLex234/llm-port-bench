package mobai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Runs the goals of one mob. A lower priority number is more important. */
public class GoalSelector {
    private static final class Entry {
        final int priority;
        final Goal goal;
        boolean running;

        Entry(int priority, Goal goal) {
            this.priority = priority;
            this.goal = goal;
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    public void add(int priority, Goal goal) {
        entries.add(new Entry(priority, goal));
        entries.sort(Comparator.comparingInt(e -> e.priority));
    }

    public void clear() {
        for (Entry e : entries) {
            if (e.running) {
                e.goal.stop();
            }
        }
        entries.clear();
    }

    public int size() {
        return entries.size();
    }

    public boolean isRunning(Class<? extends Goal> type) {
        for (Entry e : entries) {
            if (e.running && type.isInstance(e.goal)) {
                return true;
            }
        }
        return false;
    }

    private Entry holderOf(Goal.Flag flag) {
        for (Entry e : entries) {
            if (e.running && e.goal.getFlags().contains(flag)) {
                return e;
            }
        }
        return null;
    }

    public void tick() {
        for (Entry e : entries) {
            if (e.running && !e.goal.canContinueToUse()) {
                e.running = false;
                e.goal.stop();
            }
        }
        for (Entry e : entries) {
            if (e.running || !e.goal.canUse() || !canTakeOver(e)) {
                continue;
            }
            for (Goal.Flag flag : e.goal.getFlags()) {
                Entry holder = holderOf(flag);
                if (holder != null && holder != e) {
                    holder.running = false;
                    holder.goal.stop();
                }
            }
            e.running = true;
            e.goal.start();
        }
        for (Entry e : entries) {
            if (e.running) {
                e.goal.tick();
            }
        }
    }

    private boolean canTakeOver(Entry candidate) {
        for (Goal.Flag flag : candidate.goal.getFlags()) {
            Entry holder = holderOf(flag);
            if (holder == null || holder == candidate) {
                continue;
            }
            if (holder.priority <= candidate.priority || !holder.goal.isInterruptable()) {
                return false;
            }
        }
        return true;
    }
}
