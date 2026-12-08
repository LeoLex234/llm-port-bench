package mobai;

/** Anything that stands on the grid and has health. */
public abstract class Entity {
    private static int nextId = 1;

    private final int id = nextId++;
    private final String name;
    protected final GridWorld world;
    private Cell cell;
    private float health;
    private final float maxHealth;

    protected Entity(GridWorld world, String name, Cell cell, float maxHealth) {
        this.world = world;
        this.name = name;
        this.cell = cell;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        world.add(this);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public GridWorld getWorld() {
        return world;
    }

    public Cell getCell() {
        return cell;
    }

    public void setCell(Cell cell) {
        this.cell = cell;
    }

    public float getHealth() {
        return health;
    }

    public float getMaxHealth() {
        return maxHealth;
    }

    public void setHealth(float health) {
        this.health = Math.max(0, Math.min(maxHealth, health));
    }

    public boolean isAlive() {
        return health > 0;
    }

    public double distanceTo(Entity other) {
        return cell.dist(other.cell);
    }

    /** Applies damage. Returns true if any damage was taken. */
    public boolean hurt(Entity attacker, float amount) {
        if (amount <= 0 || !isAlive()) {
            return false;
        }
        health = Math.max(0, health - amount);
        return true;
    }

    public void tick() {
    }

    @Override
    public String toString() {
        return name + "@" + cell;
    }
}
