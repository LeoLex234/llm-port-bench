package mcsim;

import java.util.Random;

/** Fire burns for a while, spreads to neighbouring planks and is put out by rain. */
public class FireSystem implements TickScheduler.Handler {
    public static final String TYPE = "fire";
    public static final int INTERVAL = 10;
    public static final int MAX_AGE_TICKS = 100;

    private final World world;
    private final Random random;
    private int burnedOut;
    private int extinguishedByRain;

    public FireSystem(World world, long seed) {
        this.world = world;
        this.random = new Random(seed);
        world.getScheduler().register(TYPE, this);
    }

    public int getBurnedOut() {
        return burnedOut;
    }

    public int getExtinguishedByRain() {
        return extinguishedByRain;
    }

    /** Lights a fire in an air block that touches something flammable or solid ground. */
    public boolean ignite(BlockPos pos) {
        if (!world.isAir(pos)) {
            return false;
        }
        boolean ground = world.getBlockState(pos.below()).solid();
        boolean fuel = false;
        for (BlockPos n : pos.neighbors()) {
            if (world.getBlockState(n).is("planks")) {
                fuel = true;
            }
        }
        if (!ground && !fuel) {
            return false;
        }
        world.setBlock(pos, Blocks.FIRE);
        world.getScheduler().schedule(world, pos, TYPE, INTERVAL);
        return true;
    }

    @Override
    public void onScheduledTick(World w, BlockPos pos) {
        if (!w.getBlockState(pos).is("fire")) {
            return;
        }
        if (w.isRainingAt(pos)) {
            w.setBlock(pos, Blocks.AIR);
            extinguishedByRain++;
            return;
        }
        for (BlockPos n : pos.neighbors()) {
            if (w.getBlockState(n).is("planks") && random.nextInt(3) == 0) {
                w.setBlock(n, Blocks.FIRE);
                w.getScheduler().schedule(w, n, TYPE, INTERVAL);
            }
        }
        long age = w.getGameTime() % MAX_AGE_TICKS;
        if (age >= MAX_AGE_TICKS - INTERVAL) {
            w.setBlock(pos, Blocks.AIR);
            burnedOut++;
            return;
        }
        w.getScheduler().schedule(w, pos, TYPE, INTERVAL);
    }
}
