package gcsim;

import java.util.Map;

/** An aluminium wire block that pushes energy into adjacent machines. */
public class PowerCable {
    private final BlockPos pos;

    public PowerCable(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return pos;
    }

    /** Offers up to amount gJ to every neighbouring machine; returns how much was taken. */
    public int pushInto(Map<BlockPos, PowerMachine> world, int amount) {
        int remaining = amount;
        for (Direction dir : Direction.values()) {
            if (remaining <= 0) {
                break;
            }
            PowerMachine machine = world.get(pos.relative(dir));
            if (machine == null) {
                continue;
            }
            // the machine face that touches this cable points back at us
            remaining -= machine.receiveEnergy(dir.getOpposite(), remaining, false);
        }
        return amount - remaining;
    }
}
