package mcsim;

/** Torches placed through this system burn out after a fixed lifetime (survival hardcore rule). */
public class TorchBurnout implements TickScheduler.Handler {
    public static final String TYPE = "torch";
    public static final int LIFETIME = 200;

    private int burnedOut;

    public TorchBurnout(World world) {
        world.getScheduler().register(TYPE, this);
    }

    public int getBurnedOut() {
        return burnedOut;
    }

    public boolean place(World world, BlockPos pos) {
        if (!world.isAir(pos)) {
            return false;
        }
        world.setBlock(pos, Blocks.TORCH);
        world.getScheduler().schedule(world, pos, TYPE, LIFETIME);
        return true;
    }

    @Override
    public void onScheduledTick(World world, BlockPos pos) {
        if (world.getBlockState(pos).is("torch")) {
            world.setBlock(pos, Blocks.AIR);
            burnedOut++;
        }
    }
}
