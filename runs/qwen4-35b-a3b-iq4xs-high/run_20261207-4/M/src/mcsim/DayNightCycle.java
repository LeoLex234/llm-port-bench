package mcsim;

/** Time of day, 24000 ticks per day. */
public class DayNightCycle {
    public static final int DAY_LENGTH = 24000;
    public static final int MAX_DARKEN = 11;
    private static final int DUSK_START = 12000;
    private static final int NIGHT_START = 13000;
    private static final int DAWN_START = 23000;

    private long time;

    public long getTime() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public int getTimeOfDay() {
        return (int) (time % DAY_LENGTH);
    }

    public void tick() {
        time++;
    }

    /** How much sky light is lost to the darkness of the sky, 0 (noon) to 11 (night). */
    public int getSkyDarken() {
        int t = getTimeOfDay();
        if (t < DUSK_START) {
            return 0;
        }
        if (t < NIGHT_START) {
            return (t - DUSK_START) * MAX_DARKEN / (NIGHT_START - DUSK_START);
        }
        if (t < DAWN_START) {
            return MAX_DARKEN;
        }
        return MAX_DARKEN - (t - DAWN_START) * MAX_DARKEN / (DAY_LENGTH - DAWN_START);
    }

    public boolean isDay() {
        return getSkyDarken() < 4;
    }
}
