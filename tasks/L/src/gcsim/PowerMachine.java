package gcsim;

/**
 * Base class for powered machines. The electrical connection is on the right-hand side of the
 * machine (when looking at its front), the oxygen connection on the left-hand side.
 */
public class PowerMachine {
    protected final BlockPos pos;
    protected final Direction facing;
    protected final EnergyStorage storage;
    private final int usePerTick;
    private final int processTime;
    private int progress;
    private int completed;
    private boolean working;

    public PowerMachine(BlockPos pos, Direction facing, int capacity, int usePerTick, int processTime) {
        if (!facing.isHorizontal()) {
            throw new IllegalArgumentException("machines face horizontally: " + facing);
        }
        this.pos = pos;
        this.facing = facing;
        this.storage = new EnergyStorage("energy@" + pos, capacity, Math.max(usePerTick * 4, 1), usePerTick * 4);
        this.usePerTick = usePerTick;
        this.processTime = processTime;
    }

    public BlockPos getPos() {
        return pos;
    }

    public Direction getFacing() {
        return facing;
    }

    public EnergyStorage getStorage() {
        return storage;
    }

    public Direction getPowerInputFace() {
        return facing.getCounterClockWise();
    }

    public Direction getOxygenInputFace() {
        return facing.getCounterClockWise();
    }

    public boolean canConnectPower(Direction side) {
        return side == getPowerInputFace();
    }

    /** Called by a cable; side is the machine face the cable touches. */
    public int receiveEnergy(Direction side, int amount, boolean simulate) {
        if (!canConnectPower(side)) {
            return 0;
        }
        return storage.receive(amount, simulate);
    }

    /** Forge Energy entry point: converts FE to gJ, returns the FE actually accepted. */
    public int receiveForge(Direction side, int fe) {
        int accepted = receiveEnergy(side, EnergyUnits.toGj(fe), false);
        return EnergyUnits.toForge(accepted);
    }

    protected boolean canWork() {
        return true;
    }

    protected void onCycleComplete() {
    }

    public int getProgress() {
        return progress;
    }

    public int getProcessTime() {
        return processTime;
    }

    public int getCompleted() {
        return completed;
    }

    public boolean isWorking() {
        return working;
    }

    public int getProgressScaled(int scale) {
        return processTime == 0 ? 0 : progress * scale / processTime;
    }

    public void tick() {
        working = false;
        if (!canWork()) {
            progress = 0;
            return;
        }
        if (storage.extract(usePerTick, true) < usePerTick) {
            return;
        }
        storage.extract(usePerTick, false);
        working = true;
        progress++;
        if (progress >= processTime) {
            progress = 0;
            completed++;
            onCycleComplete();
        }
    }
}
