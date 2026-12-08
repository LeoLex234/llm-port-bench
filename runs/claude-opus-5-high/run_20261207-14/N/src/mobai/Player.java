package mobai;

public class Player extends Entity {
    private GameMode mode = GameMode.SURVIVAL;
    private boolean invulnerable;

    public Player(GridWorld world, String name, Cell cell) {
        super(world, name, cell, 20);
    }

    public GameMode getMode() {
        return mode;
    }

    public void setMode(GameMode mode) {
        this.mode = mode;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public void setInvulnerable(boolean invulnerable) {
        this.invulnerable = invulnerable;
    }

    @Override
    public boolean hurt(Entity attacker, float amount) {
        if (invulnerable || mode != GameMode.SURVIVAL) {
            return false;
        }
        return super.hurt(attacker, amount);
    }
}
