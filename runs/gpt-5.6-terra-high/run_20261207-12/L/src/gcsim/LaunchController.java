package gcsim;

/** Launch controller: a ten second countdown that can be aborted until lift-off. */
public class LaunchController {
    public enum State { IDLE, COUNTDOWN, LAUNCHED }

    public static final int TICKS_PER_SECOND = 20;
    public static final int COUNTDOWN_SECONDS = 10;
    public static final int COUNTDOWN_TICKS = COUNTDOWN_SECONDS * TICKS_PER_SECOND;
    public static final int IGNITION_TICKS = 3 * TICKS_PER_SECOND;

    private final Rocket rocket;
    private State state = State.IDLE;
    private int ticksLeft = COUNTDOWN_TICKS;
    private int launches;

    public LaunchController(Rocket rocket) {
        this.rocket = rocket;
    }

    public State getState() {
        return state;
    }

    public int getTicksLeft() {
        return ticksLeft;
    }

    public int getLaunches() {
        return launches;
    }

    public int getSecondsLeft() {
        return (ticksLeft + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
    }

    /** Restores a saved state. */
    public void restore(State state, int ticksLeft, int launches) {
        this.state = state;
        this.ticksLeft = Math.max(0, Math.min(COUNTDOWN_TICKS, ticksLeft));
        this.launches = launches;
        rocket.setLaunched(state == State.LAUNCHED);
    }

    public boolean isIgnited() {
        return state == State.COUNTDOWN && ticksLeft <= IGNITION_TICKS;
    }

    public boolean start() {
        if (state != State.IDLE || !rocket.canLaunch()) {
            return false;
        }
        ticksLeft = COUNTDOWN_TICKS;
        state = State.COUNTDOWN;
        return true;
    }

    public void abort() {
        if (state != State.COUNTDOWN) {
            return;
        }
        state = State.IDLE;
        ticksLeft = COUNTDOWN_TICKS;
    }

    /** Puts the controller back to its initial state after a launch. */
    public void reset() {
        state = State.IDLE;
        ticksLeft = COUNTDOWN_TICKS;
        rocket.setLaunched(false);
    }

    public void tick() {
        if (state != State.COUNTDOWN) {
            return;
        }
        if (rocket.getFuel().isEmpty()) {
            abort();
            return;
        }
        ticksLeft--;
        if (ticksLeft <= 0) {
            ticksLeft = 0;
            state = State.LAUNCHED;
            launches++;
            rocket.setLaunched(true);
        }
    }
}
