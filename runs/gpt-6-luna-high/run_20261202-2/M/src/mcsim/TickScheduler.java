package mcsim;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Delayed block ticks, keyed by handler name. */
public class TickScheduler {
    public interface Handler {
        void onScheduledTick(World world, BlockPos pos);
    }

    private record Entry(long dueTime, long seq, BlockPos pos, String type) {
    }

    private final PriorityQueue<Entry> queue = new PriorityQueue<>(
            (a, b) -> a.dueTime() != b.dueTime() ? Long.compare(a.dueTime(), b.dueTime()) : Long.compare(a.seq(), b.seq()));
    private final Set<String> scheduled = new HashSet<>();
    private final Map<String, Handler> handlers = new HashMap<>();
    private long seq;

    public void register(String type, Handler handler) {
        handlers.put(type, handler);
    }

    private static String key(BlockPos pos, String type) {
        return type + "@" + pos;
    }

    public boolean isScheduled(BlockPos pos, String type) {
        return scheduled.contains(key(pos, type));
    }

    public int size() {
        return queue.size();
    }

    /** Schedules a tick; ignored if the same (pos, type) is already waiting. */
    public boolean schedule(World world, BlockPos pos, String type, int delay) {
        if (!scheduled.add(key(pos, type))) {
            return false;
        }
        queue.add(new Entry(world.getGameTime() + Math.max(1, delay), seq++, pos, type));
        return true;
    }

    /** Runs everything that is due at the world's current time. Returns the number run. */
    public int runDue(World world) {
        int run = 0;
        while (!queue.isEmpty() && queue.peek().dueTime() <= world.getGameTime()) {
            Entry e = queue.poll();
            scheduled.remove(key(e.pos(), e.type()));
            Handler h = handlers.get(e.type());
            if (h != null) {
                h.onScheduledTick(world, e.pos());
                run++;
            }
        }
        return run;
    }
}
