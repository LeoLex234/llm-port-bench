package gcsim;

/** Builds the text bars shown on machine screens. */
public final class GaugeRenderer {
    private GaugeRenderer() {
    }

    public static String bar(String label, int filled, int width) {
        int f = Math.max(0, Math.min(width, filled));
        StringBuilder sb = new StringBuilder(label).append(" [");
        for (int i = 0; i < width; i++) {
            sb.append(i < f ? '#' : '-');
        }
        return sb.append(']').toString();
    }

    public static String energyBar(EnergyStorage storage, int width) {
        return bar("ENERGY", storage.getScaled(width), width);
    }

    public static String fluidBar(String label, FluidTank tank, int width) {
        return bar(label, tank.getScaled(width), width);
    }

    /** The fuel line of the rocket screen, e.g. "FUEL [####----] FILLING". */
    public static String rocketPanel(Rocket rocket, int width) {
        return fluidBar("FUEL", rocket.getFuel(), width) + " " + rocket.getFuelStatus();
    }

    /** Percentage text such as "37%", rounded down. */
    public static String percent(int value, int capacity) {
        if (capacity <= 0) {
            return "0%";
        }
        return (int) ((long) value * 100 / capacity) + "%";
    }

    public static String machinePanel(PowerMachine m, int width) {
        return energyBar(m.getStorage(), width) + " " + bar("WORK", m.getProgressScaled(width), width);
    }
}
