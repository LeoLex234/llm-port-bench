package mobai;

public enum GameMode {
    SURVIVAL,
    CREATIVE,
    SPECTATOR;

    /** Hostile mobs may only pick survival players as targets. */
    public boolean isTargetable() {
        return this == SURVIVAL;
    }
}
