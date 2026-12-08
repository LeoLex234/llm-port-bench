package gcsim;

/** Fills rockets from fuel buckets or from a ground tank. */
public final class FuelLoader {
    public static final int BUCKET_MB = 1000;
    public static final String FUEL_BUCKET = "fuel_bucket";

    private FuelLoader() {
    }

    /**
     * Pours whole buckets into the rocket until it cannot take another one.
     * Returns the remaining (unused) stack.
     */
    public static ItemStack loadFromBuckets(Rocket rocket, ItemStack buckets) {
        if (buckets.isEmpty() || !buckets.getItem().equals(FUEL_BUCKET)) {
            return buckets;
        }
        ItemStack rest = buckets.copy();
        FluidTank tank = rocket.getFuel();
        while (!rest.isEmpty() && tank.getFree() >= BUCKET_MB) {
            tank.fill(BUCKET_MB, false);
            rest.shrink(1);
        }
        return rest.isEmpty() ? ItemStack.empty() : rest;
    }

    /** Pumps from a ground tank into the rocket; returns the mB moved. */
    public static int pump(FluidTank source, Rocket rocket, int rate) {
        if (rocket.isLaunched() || source.isEmpty()) {
            return 0;
        }
        int offered = source.drain(rate, true);
        int accepted = rocket.getFuel().fill(offered, false);
        source.drain(accepted, false);
        return accepted;
    }

    /** Returns how many whole buckets the rocket can still take. */
    public static int bucketsNeeded(Rocket rocket) {
        return rocket.getFuel().getFree() / BUCKET_MB;
    }
}
