package gcsim;

/** Something that holds oxygen and pulls up to `rate` mB from the distributor each tick. */
public class OxygenSink {
    private final String name;
    private final FluidTank tank;
    private final int rate;

    public OxygenSink(String name, int capacity, int rate) {
        this.name = name;
        this.tank = new FluidTank("o2@" + name, capacity);
        this.rate = rate;
    }

    public String getName() {
        return name;
    }

    public FluidTank getTank() {
        return tank;
    }

    public int getRate() {
        return rate;
    }

    public int demand() {
        return Math.min(rate, tank.getFree());
    }
}
