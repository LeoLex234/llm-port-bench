package gcsim;

/** A rocket entity: tier decides the fuel capacity and the cargo size. */
public class Rocket {
    public static final int FUEL_PER_TIER = 2000;

    private final int tier;
    private final FluidTank fuel;
    private final Inventory cargo;
    private boolean launched;

    public Rocket(int tier) {
        if (tier < 1 || tier > 3) {
            throw new IllegalArgumentException("tier " + tier);
        }
        this.tier = tier;
        this.fuel = new FluidTank("rocket_fuel", FUEL_PER_TIER * tier);
        this.cargo = new Inventory(tier == 1 ? 0 : 18 * (tier - 1));
    }

    public int getTier() {
        return tier;
    }

    public FluidTank getFuel() {
        return fuel;
    }

    public Inventory getCargo() {
        return cargo;
    }

    public boolean isLaunched() {
        return launched;
    }

    public void setLaunched(boolean launched) {
        this.launched = launched;
    }

    /** A rocket needs at least some fuel on board to be allowed to lift off. */
    public boolean canLaunch() {
        return !launched && !fuel.isEmpty();
    }

    /** Text shown next to the fuel gauge. */
    public String getFuelStatus() {
        if (fuel.isEmpty()) {
            return "EMPTY";
        }
        return fuel.isFull() ? "FULL" : "FILLING";
    }

    /** Fuel gauge on the rocket GUI: 0..scale. */
    public int getFuelGauge(int scale) {
        return fuel.getScaled(scale);
    }
}
