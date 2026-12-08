package mcsim;

import java.util.Random;

/** Rain on/off with random durations. */
public class Weather {
    private final Random random;
    private boolean raining;
    private int timer;

    public Weather(long seed) {
        this.random = new Random(seed);
        this.timer = 6000 + random.nextInt(6000);
    }

    public boolean isRaining() {
        return raining;
    }

    public void setRaining(boolean raining, int duration) {
        this.raining = raining;
        this.timer = duration;
    }

    public int getTimer() {
        return timer;
    }

    public void tick() {
        if (--timer > 0) {
            return;
        }
        raining = !raining;
        timer = raining ? 1200 + random.nextInt(2400) : 6000 + random.nextInt(12000);
    }
}
