package mobai;

/** Peaceful villager: wanders, and panics when hurt. */
public class Villager extends Mob {
    public Villager(GridWorld world, Cell cell, long seed) {
        super(world, "Villager", cell, 20, seed, 10, 0);
        goalSelector.add(1, new PanicGoal(this));
        goalSelector.add(5, new RandomStrollGoal(this, 4));
    }
}
