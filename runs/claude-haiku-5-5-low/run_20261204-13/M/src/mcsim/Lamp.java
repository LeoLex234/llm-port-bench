package mcsim;

/** A powered lamp block; it swaps between its lit and unlit block states. */
public class Lamp implements PowerGrid.Consumer {
    public static final int DEMAND = 5;

    private final World world;
    private final BlockPos pos;
    private boolean lit;

    public Lamp(World world, BlockPos pos) {
        this.world = world;
        this.pos = pos;
        world.setBlock(pos, Blocks.LAMP_OFF);
    }

    public BlockPos getPos() {
        return pos;
    }

    public boolean isLit() {
        return lit;
    }

    @Override
    public int demand() {
        return DEMAND;
    }

    @Override
    public void supply(int amount) {
        boolean powered = amount >= DEMAND;
        if (powered != lit) {
            lit = powered;
            world.setBlock(pos, lit ? Blocks.LAMP_ON : Blocks.LAMP_OFF);
        }
    }
}
