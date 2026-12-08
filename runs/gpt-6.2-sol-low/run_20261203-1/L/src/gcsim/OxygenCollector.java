package gcsim;

/** Oxygen collector: turns nearby leaves into oxygen while powered. */
public class OxygenCollector extends PowerMachine {
    public static final int MAX_OUTPUT_PER_CYCLE = 20;
    public static final int OXYGEN_PER_LEAF = 2;

    private final FluidTank output = new FluidTank("collector_o2", 600);
    private int leaves;
    private int lastProduced;

    public OxygenCollector(BlockPos pos, Direction facing) {
        super(pos, facing, 2000, 5, 1);
    }

    public FluidTank getOutput() {
        return output;
    }

    public void setLeaves(int leaves) {
        this.leaves = Math.max(0, leaves);
    }

    public int getLeaves() {
        return leaves;
    }

    public int getLastProduced() {
        return lastProduced;
    }

    public int productionPerCycle() {
        return Math.min(MAX_OUTPUT_PER_CYCLE, leaves * OXYGEN_PER_LEAF);
    }

    @Override
    protected boolean canWork() {
        return leaves > 0 && output.getFree() > 0;
    }

    @Override
    protected void onCycleComplete() {
        lastProduced = output.fill(productionPerCycle(), false);
    }
}
