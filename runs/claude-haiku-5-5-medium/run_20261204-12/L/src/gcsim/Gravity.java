package gcsim;

/** Surface gravity of the planets and the fall damage that follows from it. */
public final class Gravity {
    private Gravity() {
    }

    /** Gravity in percent of the overworld's. */
    public static int percent(String planet) {
        switch (planet) {
            case "overworld": return 100;
            case "moon": return 16;
            case "mars": return 38;
            case "venus": return 90;
            case "asteroids": return 5;
            default: throw new IllegalArgumentException("unknown planet " + planet);
        }
    }

    /** Fall damage in half hearts: every block beyond 3 hurts, scaled by gravity, rounded up. */
    public static int fallDamage(String planet, int blocks) {
        if (blocks <= 3) {
            return 0;
        }
        int raw = (blocks - 3) * percent(planet);
        return (raw + 99) / 100;
    }

    /** Ticks to fall the given number of blocks, assuming constant acceleration of g * 0.08 blocks/tick^2. */
    public static int fallTicks(String planet, int blocks) {
        double a = percent(planet) / 100.0 * 0.08;
        return (int) Math.ceil(Math.sqrt(2 * blocks / a));
    }
}
