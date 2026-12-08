package mcsim;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Spawns undead on dark ground and burns them in daylight. */
public class MobSpawner {
    public static final int MAX_SPAWN_BRIGHTNESS = 7;

    public static final class Mob {
        private final BlockPos pos;
        private int health = 20;

        Mob(BlockPos pos) {
            this.pos = pos;
        }

        public BlockPos getPos() {
            return pos;
        }

        public int getHealth() {
            return health;
        }
    }

    private final World world;
    private final Random random;
    private final int cap;
    private final List<Mob> mobs = new ArrayList<>();
    private int burned;

    public MobSpawner(World world, long seed, int cap) {
        this.world = world;
        this.random = new Random(seed);
        this.cap = cap;
    }

    public List<Mob> getMobs() {
        return mobs;
    }

    public int getBurned() {
        return burned;
    }

    public boolean canSpawnAt(BlockPos pos) {
        if (!world.getBlockState(pos.below()).solid()) {
            return false;
        }
        if (!world.isAir(pos) || !world.isAir(pos.above())) {
            return false;
        }
        return world.getBrightness(pos) <= MAX_SPAWN_BRIGHTNESS;
    }

    /** Tries to place mobs at random surface positions inside the box. Returns the number spawned. */
    public int spawnCycle(int minX, int maxX, int minZ, int maxZ, int attempts) {
        int spawned = 0;
        for (int i = 0; i < attempts && mobs.size() < cap; i++) {
            int x = minX + random.nextInt(maxX - minX + 1);
            int z = minZ + random.nextInt(maxZ - minZ + 1);
            BlockPos pos = new BlockPos(x, world.getHeight(x, z), z);
            if (canSpawnAt(pos)) {
                mobs.add(new Mob(pos));
                spawned++;
            }
        }
        return spawned;
    }

    public boolean shouldBurn(Mob mob) {
        return world.getDayNight().isDay() && !world.getWeather().isRaining() && world.canSeeSky(mob.getPos());
    }

    /** Burns every mob that stands in the open during the day. Returns how many died. */
    public int tickBurning() {
        int died = 0;
        Iterator<Mob> it = mobs.iterator();
        while (it.hasNext()) {
            Mob m = it.next();
            if (shouldBurn(m)) {
                m.health -= 4;
                if (m.health <= 0) {
                    it.remove();
                    died++;
                    burned++;
                }
            }
        }
        return died;
    }
}
