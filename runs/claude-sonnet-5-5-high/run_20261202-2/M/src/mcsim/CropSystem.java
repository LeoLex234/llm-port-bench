package mcsim;

/** Wheat: grows one stage per 20 ticks while the plant is bright enough. */
public class CropSystem implements TickScheduler.Handler {
    public static final String TYPE = "crop";
    public static final int GROW_INTERVAL = 20;
    public static final int MIN_BRIGHTNESS = 9;
    public static final int YIELD = 3;

    private int grown;

    public CropSystem(World world) {
        world.getScheduler().register(TYPE, this);
    }

    public int getGrownTotal() {
        return grown;
    }

    /** Plants wheat on farmland. Returns false if the spot is not suitable. */
    public boolean plant(World world, BlockPos pos) {
        if (!world.isAir(pos) || !world.getBlockState(pos.below()).is("farmland")) {
            return false;
        }
        world.setBlock(pos, Blocks.wheat(0));
        world.getScheduler().schedule(world, pos, TYPE, GROW_INTERVAL);
        return true;
    }

    @Override
    public void onScheduledTick(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!Blocks.isWheat(state)) {
            return;
        }
        if (!world.getBlockState(pos.below()).is("farmland")) {
            world.setBlock(pos, Blocks.AIR);
            return;
        }
        if (state.age() < Blocks.WHEAT_MAX_AGE && world.getBrightness(pos) >= MIN_BRIGHTNESS) {
            world.setBlock(pos, state.withAge(state.age() + 1));
            grown++;
        }
        if (world.getBlockState(pos).age() < Blocks.WHEAT_MAX_AGE) {
            world.getScheduler().schedule(world, pos, TYPE, GROW_INTERVAL);
        }
    }

    /** Harvests fully grown wheat and replants it. Returns the item count. */
    public int harvest(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!Blocks.isWheat(state) || state.age() < Blocks.WHEAT_MAX_AGE) {
            return 0;
        }
        world.setBlock(pos, Blocks.wheat(0));
        world.getScheduler().schedule(world, pos, TYPE, GROW_INTERVAL);
        return YIELD;
    }
}
