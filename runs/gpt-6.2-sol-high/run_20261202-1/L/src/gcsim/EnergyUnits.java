package gcsim;

/** Conversion between Galacticraft joules (gJ, used internally) and Forge Energy (FE). */
public final class EnergyUnits {
    /** FE per gJ. */
    public static final float RATIO = 2.5F;

    private EnergyUnits() {
    }

    public static int toGj(int fe) {
        if (fe <= 0) {
            return 0;
        }
        return (int) (fe / (double) RATIO);
    }

    public static int toForge(int gj) {
        if (gj <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.round(gj * (double) RATIO));
    }
}
