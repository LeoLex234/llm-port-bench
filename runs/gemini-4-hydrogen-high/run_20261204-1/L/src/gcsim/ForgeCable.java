package gcsim;

import java.util.Map;

/** A cable carrying Forge Energy: converts to gJ for the machines and reports FE consumed. */
public class ForgeCable {
    private final BlockPos pos;
    private long totalForge;

    public ForgeCable(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return pos;
    }

    public long getTotalForge() {
        return totalForge;
    }

    /** Offers fe to the neighbouring machines; returns the FE actually consumed. */
    public int pushForge(Map<BlockPos, PowerMachine> world, int fe) {
        int gjOffered = EnergyUnits.toGj(fe);
        int gjUsed = 0;
        for (Direction dir : Direction.values()) {
            if (gjUsed >= gjOffered) {
                break;
            }
            PowerMachine machine = world.get(pos.relative(dir));
            if (machine != null) {
                gjUsed += machine.receiveEnergy(dir.getOpposite(), gjOffered - gjUsed, false);
            }
        }
        int consumed = EnergyUnits.toForge(gjUsed);
        totalForge += consumed;
        return consumed;
    }
}
