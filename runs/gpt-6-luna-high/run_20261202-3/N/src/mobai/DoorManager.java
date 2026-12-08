package mobai;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Doors are tiles marked 'D'. A door stays open for a while after a mob walked up to it. */
public class DoorManager {
    public static final int OPEN_TICKS = 20;

    private final GridWorld world;
    private final Map<Cell, Long> openUntil = new HashMap<>();
    private int opened;

    public DoorManager(GridWorld world) {
        this.world = world;
    }

    public int getOpenedTotal() {
        return opened;
    }

    public boolean isOpen(int x, int z) {
        Long until = openUntil.get(new Cell(x, z));
        return until != null && world.getTime() < until;
    }

    public void open(Cell door) {
        if (!world.isDoor(door.x(), door.z())) {
            return;
        }
        if (!isOpen(door.x(), door.z())) {
            opened++;
        }
        openUntil.put(door, world.getTime() + OPEN_TICKS);
    }

    /** Opens every door at or next to the cell (called for mobs that can open doors). */
    public void openAround(Cell c) {
        open(c);
        open(c.offset(1, 0));
        open(c.offset(-1, 0));
        open(c.offset(0, 1));
        open(c.offset(0, -1));
    }

    public void tick() {
        Iterator<Map.Entry<Cell, Long>> it = openUntil.entrySet().iterator();
        while (it.hasNext()) {
            if (world.getTime() >= it.next().getValue()) {
                it.remove();
            }
        }
    }

    public int openCount() {
        return openUntil.size();
    }
}
