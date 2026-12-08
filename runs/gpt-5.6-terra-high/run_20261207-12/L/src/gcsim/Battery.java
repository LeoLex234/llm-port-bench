package gcsim;

import java.util.Map;

/** Energy cube: charges through its back face and discharges through its front face. */
public class Battery {
    private final BlockPos pos;
    private final Direction facing;
    private final EnergyStorage storage;

    public Battery(BlockPos pos, Direction facing, int capacity, int rate) {
        this.pos = pos;
        this.facing = facing;
        this.storage = new EnergyStorage("battery@" + pos, capacity, rate, rate);
    }

    public BlockPos getPos() {
        return pos;
    }

    public EnergyStorage getStorage() {
        return storage;
    }

    public Direction getOutputFace() {
        return facing;
    }

    public Direction getInputFace() {
        return facing.getOpposite();
    }

    public int charge(Direction side, int amount, boolean simulate) {
        return side == getInputFace() ? storage.receive(amount, simulate) : 0;
    }

    /** Pushes energy into the machine standing in front of the battery. Returns gJ moved. */
    public int discharge(Map<BlockPos, PowerMachine> world, int amount) {
        PowerMachine target = world.get(pos.relative(facing));
        if (target == null) {
            return 0;
        }
        int offered = storage.extract(amount, true);
        int accepted = target.receiveEnergy(facing.getOpposite(), offered, false);
        storage.extract(accepted, false);
        return accepted;
    }
}
