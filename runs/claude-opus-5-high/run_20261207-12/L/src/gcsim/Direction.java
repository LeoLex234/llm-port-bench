package gcsim;

/** Block face / facing direction, mirrors the subset of net.minecraft.core.Direction used by machines. */
public enum Direction {
    DOWN(0, -1, 0),
    UP(0, 1, 0),
    NORTH(0, 0, -1),
    SOUTH(0, 0, 1),
    WEST(-1, 0, 0),
    EAST(1, 0, 0);

    public static final Direction[] HORIZONTALS = {NORTH, EAST, SOUTH, WEST};

    private final int stepX;
    private final int stepY;
    private final int stepZ;

    Direction(int x, int y, int z) {
        this.stepX = x;
        this.stepY = y;
        this.stepZ = z;
    }

    public int getStepX() {
        return stepX;
    }

    public int getStepY() {
        return stepY;
    }

    public int getStepZ() {
        return stepZ;
    }

    public boolean isHorizontal() {
        return this != UP && this != DOWN;
    }

    public Direction getOpposite() {
        switch (this) {
            case DOWN: return UP;
            case UP: return DOWN;
            case NORTH: return SOUTH;
            case SOUTH: return NORTH;
            case WEST: return EAST;
            case EAST: return WEST;
            default: throw new IllegalStateException();
        }
    }

    /** Rotates around the Y axis, viewed from above (north -> east -> south -> west). */
    public Direction getClockWise() {
        switch (this) {
            case NORTH: return EAST;
            case EAST: return SOUTH;
            case SOUTH: return WEST;
            case WEST: return NORTH;
            default: throw new IllegalStateException("Unable to get Y-rotated facing of " + this);
        }
    }

    public Direction getCounterClockWise() {
        switch (this) {
            case NORTH: return WEST;
            case WEST: return SOUTH;
            case SOUTH: return EAST;
            case EAST: return NORTH;
            default: throw new IllegalStateException("Unable to get CCW facing of " + this);
        }
    }

    public static Direction byName(String name) {
        if (name == null) {
            return null;
        }
        for (Direction d : values()) {
            if (d.name().equalsIgnoreCase(name)) {
                return d;
            }
        }
        return null;
    }
}
