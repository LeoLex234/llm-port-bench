package gcsim;

/** Turns crude oil into rocket fuel (2 mB crude per 1 mB fuel) while powered. */
public class FuelRefinery extends PowerMachine {
    public static final int CRUDE_PER_CYCLE = 100;
    public static final int FUEL_PER_CYCLE = 50;

    private final FluidTank crude = new FluidTank("refinery_crude", 4000);
    private final FluidTank fuel = new FluidTank("refinery_fuel", 4000);

    public FuelRefinery(BlockPos pos, Direction facing) {
        super(pos, facing, 5000, 20, 10);
    }

    public FluidTank getCrude() {
        return crude;
    }

    public FluidTank getFuel() {
        return fuel;
    }

    @Override
    protected boolean canWork() {
        return crude.getAmount() >= CRUDE_PER_CYCLE && fuel.getFree() >= FUEL_PER_CYCLE;
    }

    @Override
    protected void onCycleComplete() {
        crude.drain(CRUDE_PER_CYCLE, false);
        fuel.fill(FUEL_PER_CYCLE, false);
    }

    /** Fills a rocket from the output tank. */
    public int fillRocket(Rocket rocket, int rate) {
        return FuelLoader.pump(fuel, rocket, rate);
    }
}
