package mobai;

import java.util.Random;

/** A dungeon spawner: while a survival player is close, it keeps zombies around up to a cap. */
public class MobSpawnerBlock {
    public static final int PLAYER_RANGE = 12;
    public static final int INTERVAL = 40;
    public static final int RADIUS = 3;

    private final GridWorld world;
    private final Cell pos;
    private final Random random;
    private final int cap;
    private int cooldown = INTERVAL;
    private int spawned;

    public MobSpawnerBlock(GridWorld world, Cell pos, long seed, int cap) {
        this.world = world;
        this.pos = pos;
        this.random = new Random(seed);
        this.cap = cap;
    }

    public int getSpawned() {
        return spawned;
    }

    public boolean playerNearby() {
        for (Player p : world.getEntitiesOfType(Player.class)) {
            if (p.isAlive() && p.getMode().isTargetable() && p.getCell().dist(pos) <= PLAYER_RANGE) {
                return true;
            }
        }
        return false;
    }

    private int nearbyZombies() {
        int n = 0;
        for (Zombie z : world.getEntitiesOfType(Zombie.class)) {
            if (z.isAlive() && z.getCell().dist(pos) <= RADIUS * 3) {
                n++;
            }
        }
        return n;
    }

    public void tick() {
        if (--cooldown > 0) {
            return;
        }
        cooldown = INTERVAL;
        if (!playerNearby() || nearbyZombies() >= cap) {
            return;
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            Cell c = pos.offset(random.nextInt(2 * RADIUS + 1) - RADIUS, random.nextInt(2 * RADIUS + 1) - RADIUS);
            if (world.isWalkable(c) && !world.isDoor(c.x(), c.z())) {
                new Zombie(world, c, random.nextLong());
                spawned++;
                return;
            }
        }
    }
}
