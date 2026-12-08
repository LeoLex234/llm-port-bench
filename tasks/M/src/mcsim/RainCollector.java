package mcsim;

/** An open barrel that fills with water while it rains on it. */
public class RainCollector {
    public static final int CAPACITY = 1000;
    public static final int PER_TICK = 5;

    private final World world;
    private final BlockPos pos;
    private int water;

    public RainCollector(World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
    }

    public int getWater() {
        return water;
    }

    public void tick() {
        if (water < CAPACITY && world.isRainingAt(pos.above())) {
            water = Math.min(CAPACITY, water + PER_TICK);
        }
    }

    /** Removes up to amount mB and returns what was taken. */
    public int drain(int amount) {
        int taken = Math.max(0, Math.min(amount, water));
        water -= taken;
        return taken;
    }
}
