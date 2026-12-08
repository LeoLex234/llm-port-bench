package gcsim;

/** Single-fluid tank in millibuckets (fuel, oxygen). */
public class FluidTank implements Syncable {
    private final String name;
    private final int capacity;
    private int amount;
    private boolean dirty;

    public FluidTank(String name, int capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    public int getAmount() {
        return amount;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getFree() {
        return capacity - amount;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean isFull() {
        return amount >= capacity;
    }

    public void setAmount(int value) {
        int clamped = Math.max(0, Math.min(capacity, value));
        if (clamped != amount) {
            amount = clamped;
            dirty = true;
        }
    }

    public int fill(int toFill, boolean simulate) {
        if (toFill <= 0) {
            return 0;
        }
        int accepted = Math.min(toFill, capacity - amount);
        if (accepted > 0 && !simulate) {
            amount += accepted;
            dirty = true;
        }
        return accepted;
    }

    public int drain(int toDrain, boolean simulate) {
        if (toDrain <= 0) {
            return 0;
        }
        int drained = Math.min(toDrain, amount);
        if (drained > 0 && !simulate) {
            amount -= drained;
            dirty = true;
        }
        return drained;
    }

    /** Scaled value for gauges, 0..scale. */
    public int getScaled(int scale) {
        if (capacity <= 0) {
            return 0;
        }
        return (int) ((long) amount * scale / capacity);
    }

    @Override
    public String syncKey() {
        return name;
    }

    @Override
    public int syncValue() {
        return amount;
    }

    @Override
    public boolean isDirty() {
        return dirty;
    }

    @Override
    public void clearDirty() {
        dirty = false;
    }

    @Override
    public String toString() {
        return name + "[" + amount + "/" + capacity + " mB]";
    }
}
