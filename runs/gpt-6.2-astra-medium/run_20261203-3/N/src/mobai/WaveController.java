package mobai;

import java.util.ArrayList;
import java.util.List;

/** Boss-room waves: every wave spawns a few zombies at fixed points and the next one waits for the room to clear. */
public class WaveController {
    private final GridWorld world;
    private final List<Cell> spawnPoints;
    private final int[] waveSizes;
    private final List<Zombie> current = new ArrayList<>();
    private int wave;
    private int delay;
    private long seed;

    public WaveController(GridWorld world, List<Cell> spawnPoints, int[] waveSizes, long seed) {
        this.world = world;
        this.spawnPoints = spawnPoints;
        this.waveSizes = waveSizes;
        this.seed = seed;
    }

    public int getWave() {
        return wave;
    }

    public boolean isFinished() {
        return wave >= waveSizes.length && aliveCount() == 0;
    }

    public int aliveCount() {
        int n = 0;
        for (Zombie z : current) {
            if (z.isAlive()) {
                n++;
            }
        }
        return n;
    }

    public void tick() {
        if (wave >= waveSizes.length || aliveCount() > 0) {
            return;
        }
        if (++delay < 20) {
            return;
        }
        delay = 0;
        current.clear();
        for (int i = 0; i < waveSizes[wave]; i++) {
            Cell c = spawnPoints.get(i % spawnPoints.size());
            current.add(new Zombie(world, c, seed++));
        }
        wave++;
    }
}
