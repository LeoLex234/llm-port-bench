package mcsim;

/** Energy buffer in gJ. */
public class EnergyStorage {
    private final int capacity;
    private final int maxIn;
    private final int maxOut;
    private int energy;

    public EnergyStorage(int capacity, int maxIn, int maxOut) {
        this.capacity = capacity;
        this.maxIn = maxIn;
        this.maxOut = maxOut;
    }

    public int getEnergy() {
        return energy;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setEnergy(int value) {
        energy = Math.max(0, Math.min(capacity, value));
    }

    public int receive(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(Math.min(maxIn, amount), capacity - energy);
        energy += accepted;
        return accepted;
    }

    public int extract(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int taken = Math.min(Math.min(maxOut, amount), energy);
        energy -= taken;
        return taken;
    }
}
