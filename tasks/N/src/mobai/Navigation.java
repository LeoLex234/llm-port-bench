package mobai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Breadth-first path finding on the grid, and a walker that follows the path one step at a time. */
public class Navigation {
    public static final int MAX_PATH_LENGTH = 80;
    public static final int TICKS_PER_STEP = 2;

    private final Mob mob;
    private final GridWorld world;
    private List<Cell> path = new ArrayList<>();
    private int index;
    private int stepTimer;

    public Navigation(Mob mob, GridWorld world) {
        this.mob = mob;
        this.world = world;
    }

    /** Shortest 4-connected walkable path including both ends, or null if there is none in range. */
    /** Whether this walker may stand on the cell. Flying walkers override this. */
    protected boolean walkable(Cell c) {
        return mob.canStandOn(c);
    }

    public List<Cell> findPath(Cell from, Cell to) {
        if (!walkable(to) || !walkable(from)) {
            return null;
        }
        Map<Cell, Cell> parent = new HashMap<>();
        ArrayDeque<Cell> open = new ArrayDeque<>();
        parent.put(from, from);
        open.add(from);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            Cell c = open.poll();
            if (c.equals(to)) {
                List<Cell> out = new ArrayList<>();
                for (Cell p = to; !p.equals(from); p = parent.get(p)) {
                    out.add(p);
                }
                out.add(from);
                Collections.reverse(out);
                return out.size() - 1 > MAX_PATH_LENGTH ? null : out;
            }
            for (int[] d : dirs) {
                Cell n = c.offset(d[0], d[1]);
                if (!parent.containsKey(n) && walkable(n)) {
                    parent.put(n, c);
                    open.add(n);
                }
            }
        }
        return null;
    }

    protected GridWorld getWorld() {
        return world;
    }

    public boolean canReach(Entity target) {
        return findPath(mob.getCell(), target.getCell()) != null;
    }

    public boolean canReach(Cell cell) {
        return findPath(mob.getCell(), cell) != null;
    }

    public boolean moveTo(Cell dest) {
        List<Cell> p = findPath(mob.getCell(), dest);
        if (p == null) {
            stop();
            return false;
        }
        path = p;
        index = 1;
        stepTimer = 0;
        return true;
    }

    public boolean isDone() {
        return index >= path.size();
    }

    public void stop() {
        path = new ArrayList<>();
        index = 0;
    }

    public void tick() {
        if (isDone()) {
            return;
        }
        if (++stepTimer < TICKS_PER_STEP) {
            return;
        }
        stepTimer = 0;
        Cell next = path.get(index);
        if (!walkable(next)) {
            stop();
            return;
        }
        mob.setCell(next);
        index++;
    }
}
