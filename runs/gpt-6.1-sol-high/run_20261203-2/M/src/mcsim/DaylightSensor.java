package mcsim;

/** Outputs a 0..15 signal following the amount of sky light at its position. */
public class DaylightSensor {
    private final World world;
    private final BlockPos pos;
    private boolean inverted;

    public DaylightSensor(World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
    }

    public void setInverted(boolean inverted) {
        this.inverted = inverted;
    }

    public int getSignal() {
        int sky = Math.max(0, world.getSkyLight(pos) - world.getSkyDarken());
        return inverted ? 15 - sky : sky;
    }
}
