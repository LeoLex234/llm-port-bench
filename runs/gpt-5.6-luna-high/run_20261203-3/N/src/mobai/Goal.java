package mobai;

import java.util.EnumSet;

/** One behaviour of a mob. Goals that share a flag cannot run at the same time. */
public abstract class Goal {
    public enum Flag { MOVE, TARGET }

    private EnumSet<Flag> flags = EnumSet.noneOf(Flag.class);

    protected void setFlags(EnumSet<Flag> flags) {
        this.flags = flags;
    }

    public EnumSet<Flag> getFlags() {
        return flags;
    }

    public abstract boolean canUse();

    public boolean canContinueToUse() {
        return canUse();
    }

    public boolean isInterruptable() {
        return true;
    }

    public void start() {
    }

    public void tick() {
    }

    public void stop() {
    }
}
