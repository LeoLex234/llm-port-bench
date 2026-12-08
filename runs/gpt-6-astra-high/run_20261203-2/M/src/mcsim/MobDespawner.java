package mcsim;

import java.util.Iterator;

/** Removes spawned mobs that stand in a bright spot, or that are far from every player. */
public class MobDespawner {
    public static final int FAR_DISTANCE = 32;

    private final World world;
    private final MobSpawner spawner;
    private int removed;

    public MobDespawner(World world, MobSpawner spawner) {
        this.world = world;
        this.spawner = spawner;
    }

    public int getRemoved() {
        return removed;
    }

    /** Despawns mobs in bright light (block light only, so daylight burning stays a separate rule). */
    public int purgeLit() {
        int n = 0;
        Iterator<MobSpawner.Mob> it = spawner.getMobs().iterator();
        while (it.hasNext()) {
            MobSpawner.Mob m = it.next();
            if (world.getBlockLight(m.getPos()) > MobSpawner.MAX_SPAWN_BRIGHTNESS) {
                it.remove();
                n++;
            }
        }
        removed += n;
        return n;
    }

    /** Despawns mobs farther than FAR_DISTANCE (Manhattan) from the given player position. */
    public int purgeFar(BlockPos player) {
        int n = 0;
        Iterator<MobSpawner.Mob> it = spawner.getMobs().iterator();
        while (it.hasNext()) {
            if (it.next().getPos().distManhattan(player) > FAR_DISTANCE) {
                it.remove();
                n++;
            }
        }
        removed += n;
        return n;
    }
}
