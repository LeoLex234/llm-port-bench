package gcsim;

/** Simple capped energy buffer measured in gJ. */
public class EnergyStorage implements Syncable {
    private final String name;
    private final int capacity;
    private final int maxReceive;
    private final int maxExtract;
    private int energy;
    private boolean dirty;

    public EnergyStorage(String name, int capacity, int maxReceive, int maxExtract) {
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity");
        }
        this.name = name;
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
    }

    public int getEnergy() {
        return energy;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setEnergy(int value) {
        int clamped = Math.max(0, Math.min(capacity, value));
        if (clamped != energy) {
            energy = clamped;
            dirty = true;
        }
    }

    public boolean isEmpty() {
        return energy <= 0;
    }

    public boolean isFull() {
        return energy >= capacity;
    }

    public int getFree() {
        return capacity - energy;
    }

    /** Returns how much was (or would be) accepted. */
    public int receive(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(Math.min(maxReceive, amount), capacity - energy);
        if (accepted > 0 && !simulate) {
            energy += accepted;
            dirty = true;
        }
        return accepted;
    }

    public int extract(int amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        int taken = Math.min(Math.min(maxExtract, amount), energy);
        if (taken > 0 && !simulate) {
            energy -= taken;
            dirty = true;
        }
        return taken;
    }

    /** Scaled value for gauges, 0..scale. */
    public int getScaled(int scale) {
        if (capacity == 0) {
            return 0;
        }
        return (int) ((long) energy * scale / capacity);
    }

    @Override
    public String syncKey() {
        return name;
    }

    @Override
    public int syncValue() {
        return energy;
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
        return name + "[" + energy + "/" + capacity + "]";
    }
}
