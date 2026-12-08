package mobai;

import java.util.ArrayList;
import java.util.List;

/**
 * Tile map plus the entities standing on it. Tile legend: '#' wall (blocks movement and sight),
 * 'G' glass (blocks movement only), anything else is open floor.
 */
public class GridWorld {
    private final char[][] tiles;
    private final int width;
    private final int depth;
    private final List<Entity> entities = new ArrayList<>();
    private final DoorManager doors = new DoorManager(this);
    private long time;

    public GridWorld(String... rows) {
        this.depth = rows.length;
        this.width = rows[0].length();
        this.tiles = new char[depth][width];
        for (int z = 0; z < depth; z++) {
            if (rows[z].length() != width) {
                throw new IllegalArgumentException("ragged map row " + z);
            }
            tiles[z] = rows[z].toCharArray();
        }
    }

    public int getWidth() {
        return width;
    }

    public int getDepth() {
        return depth;
    }

    public long getTime() {
        return time;
    }

    public boolean inBounds(int x, int z) {
        return x >= 0 && z >= 0 && x < width && z < depth;
    }

    public char tileAt(int x, int z) {
        return inBounds(x, z) ? tiles[z][x] : '#';
    }

    public boolean isWalkable(int x, int z) {
        char c = tileAt(x, z);
        return c != '#' && c != 'G' && c != 'X';
    }

    /** Flying mobs are only stopped by solid walls and the edge of the map. */
    public boolean blocksMovementForFlyers(int x, int z) {
        return tileAt(x, z) == '#';
    }

    public boolean isDoor(int x, int z) {
        return tileAt(x, z) == 'D';
    }

    public DoorManager getDoors() {
        return doors;
    }

    public boolean isWalkable(Cell c) {
        return isWalkable(c.x(), c.z());
    }

    public boolean blocksSight(int x, int z) {
        char c = tileAt(x, z);
        return c == '#' || (c == 'D' && !doors.isOpen(x, z));
    }

    /** Finds the first cell marked with the given character in the map rows. */
    public Cell find(char marker) {
        for (int z = 0; z < depth; z++) {
            for (int x = 0; x < width; x++) {
                if (tiles[z][x] == marker) {
                    return new Cell(x, z);
                }
            }
        }
        throw new IllegalArgumentException("no marker " + marker);
    }

    public void add(Entity e) {
        entities.add(e);
    }

    public void remove(Entity e) {
        entities.remove(e);
    }

    public List<Entity> getEntities() {
        return entities;
    }

    public <T extends Entity> List<T> getEntitiesOfType(Class<T> type) {
        List<T> out = new ArrayList<>();
        for (Entity e : entities) {
            if (type.isInstance(e)) {
                out.add(type.cast(e));
            }
        }
        return out;
    }

    public void tick() {
        time++;
        doors.tick();
        for (Entity e : new ArrayList<>(entities)) {
            if (e.isAlive()) {
                e.tick();
            }
        }
        entities.removeIf(e -> !e.isAlive() && !(e instanceof Player));
    }

    public void tick(int n) {
        for (int i = 0; i < n; i++) {
            tick();
        }
    }
}
