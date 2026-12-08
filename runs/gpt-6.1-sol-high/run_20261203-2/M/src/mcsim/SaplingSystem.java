package mcsim;

import java.util.ArrayList;
import java.util.List;

/** Saplings need light to grow into a tree and need room above them. */
public class SaplingSystem implements TickScheduler.Handler {
    public static final String TYPE = "sapling";
    public static final int GROW_DELAY = 40;
    public static final int MIN_BRIGHTNESS = 9;
    public static final int TRUNK = 3;

    private final List<BlockPos> grown = new ArrayList<>();

    public SaplingSystem(World world) {
        world.getScheduler().register(TYPE, this);
    }

    public List<BlockPos> getGrown() {
        return grown;
    }

    public boolean plant(World world, BlockPos pos) {
        if (!world.isAir(pos) || !world.getBlockState(pos.below()).is("grass")) {
            return false;
        }
        world.setBlock(pos, Blocks.SAPLING);
        world.getScheduler().schedule(world, pos, TYPE, GROW_DELAY);
        return true;
    }

    private boolean hasRoom(World world, BlockPos base) {
        for (int i = 1; i <= TRUNK + 2; i++) {
            if (world.getBlockState(base.above(i)).blocksLight()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onScheduledTick(World world, BlockPos pos) {
        if (!world.getBlockState(pos).is("sapling")) {
            return;
        }
        if (world.getBrightness(pos) >= MIN_BRIGHTNESS && hasRoom(world, pos)) {
            world.setBlock(pos, Blocks.AIR);
            TreeGenerator.grow(world, pos, TRUNK);
            grown.add(pos);
        } else {
            world.getScheduler().schedule(world, pos, TYPE, GROW_DELAY);
        }
    }
}
