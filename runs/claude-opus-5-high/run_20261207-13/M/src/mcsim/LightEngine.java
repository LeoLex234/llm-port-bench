package mcsim;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Computes sky light and block light. Block changes only queue work here; the queue is
 * worked off by runUpdates(), which the world calls at the end of each tick with a budget.
 */
public class LightEngine {
    public static final int MAX_LIGHT = 15;
    public static final int BLOCK_RADIUS = 14;

    private enum Kind { SKY_COLUMN, BLOCK_REGION }

    private record Task(Kind kind, int x, int y, int z) {
    }

    private final World world;
    private final Set<Task> queue = new LinkedHashSet<>();
    private final Set<BlockPos> emitters = new HashSet<>();
    private long processedTotal;

    public LightEngine(World world) {
        this.world = world;
    }

    public int pending() {
        return queue.size();
    }

    public long getProcessedTotal() {
        return processedTotal;
    }

    public int emitterCount() {
        return emitters.size();
    }

    /** Stored sky light at a position (what the engine has computed so far). */
    public int getSkyLevel(BlockPos pos) {
        if (pos.y() >= Chunk.HEIGHT) {
            return MAX_LIGHT;
        }
        if (pos.y() < 0) {
            return 0;
        }
        Chunk c = world.getChunk(pos.chunkX(), pos.chunkZ(), false);
        return c == null ? MAX_LIGHT : c.getSkyLight(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    /** Stored block light at a position. */
    public int getBlockLevel(BlockPos pos) {
        if (pos.y() < 0 || pos.y() >= Chunk.HEIGHT) {
            return 0;
        }
        Chunk c = world.getChunk(pos.chunkX(), pos.chunkZ(), false);
        return c == null ? 0 : c.getBlockLight(pos.x() & 15, pos.y(), pos.z() & 15);
    }

    /** Called by the world right after a block was replaced. */
    public void onBlockChanged(BlockPos pos, BlockState old, BlockState now) {
        if (old.emission() != now.emission()) {
            if (now.emission() > 0) {
                emitters.add(pos);
            } else {
                emitters.remove(pos);
            }
        }
        if (old.opacity() != now.opacity()) {
            queue.add(new Task(Kind.SKY_COLUMN, pos.x(), 0, pos.z()));
        }
        boolean emissionChanged = old.emission() != now.emission();
        if (emissionChanged || (old.opacity() != now.opacity() && hasEmitterNear(pos))) {
            queue.add(new Task(Kind.BLOCK_REGION, pos.x(), pos.y(), pos.z()));
        }
    }

    private boolean hasEmitterNear(BlockPos pos) {
        for (BlockPos e : emitters) {
            if (Math.abs(e.x() - pos.x()) <= BLOCK_RADIUS && Math.abs(e.y() - pos.y()) <= BLOCK_RADIUS
                    && Math.abs(e.z() - pos.z()) <= BLOCK_RADIUS) {
                return true;
            }
        }
        return false;
    }

    /** Works off up to max queued tasks. Returns how many were processed. */
    public int runUpdates(int max) {
        int done = 0;
        while (done < max && !queue.isEmpty()) {
            Task t = queue.iterator().next();
            queue.remove(t);
            if (t.kind() == Kind.SKY_COLUMN) {
                relightColumn(t.x(), t.z());
            } else {
                relightRegion(new BlockPos(t.x(), t.y(), t.z()));
            }
            done++;
        }
        processedTotal += done;
        return done;
    }

    private void relightColumn(int x, int z) {
        Chunk chunk = world.getChunk(x >> 4, z >> 4, true);
        int lx = x & 15;
        int lz = z & 15;
        int level = MAX_LIGHT;
        for (int y = Chunk.HEIGHT - 1; y >= 0; y--) {
            BlockState s = chunk.getState(lx, y, lz);
            if (s.blocksLight()) {
                level = 0;
            } else {
                level = Math.max(0, level - s.opacity());
            }
            chunk.setSkyLight(lx, y, lz, level);
        }
    }

    private void relightRegion(BlockPos centre) {
        int minY = Math.max(0, centre.y() - BLOCK_RADIUS);
        int maxY = Math.min(Chunk.HEIGHT - 1, centre.y() + BLOCK_RADIUS);
        for (int x = centre.x() - BLOCK_RADIUS; x <= centre.x() + BLOCK_RADIUS; x++) {
            for (int z = centre.z() - BLOCK_RADIUS; z <= centre.z() + BLOCK_RADIUS; z++) {
                Chunk chunk = world.getChunk(x >> 4, z >> 4, true);
                for (int y = minY; y <= maxY; y++) {
                    chunk.setBlockLight(x & 15, y, z & 15, 0);
                }
            }
        }
        List<BlockPos> sources = new ArrayList<>();
        for (BlockPos e : emitters) {
            if (Math.abs(e.x() - centre.x()) <= 2 * BLOCK_RADIUS && Math.abs(e.y() - centre.y()) <= 2 * BLOCK_RADIUS
                    && Math.abs(e.z() - centre.z()) <= 2 * BLOCK_RADIUS) {
                sources.add(e);
            }
        }
        for (BlockPos e : sources) {
            flood(e, centre, minY, maxY);
        }
    }

    private void flood(BlockPos source, BlockPos centre, int minY, int maxY) {
        Map<BlockPos, Integer> best = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        int start = world.getBlockState(source).emission();
        best.put(source, start);
        open.add(source);
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            int level = best.get(p);
            if (Math.abs(p.x() - centre.x()) <= BLOCK_RADIUS && Math.abs(p.z() - centre.z()) <= BLOCK_RADIUS
                    && p.y() >= minY && p.y() <= maxY) {
                Chunk chunk = world.getChunk(p.chunkX(), p.chunkZ(), true);
                if (chunk.getBlockLight(p.x() & 15, p.y(), p.z() & 15) < level) {
                    chunk.setBlockLight(p.x() & 15, p.y(), p.z() & 15, level);
                }
            }
            if (level <= 1) {
                continue;
            }
            for (BlockPos n : p.neighbors()) {
                if (n.y() < 0 || n.y() >= Chunk.HEIGHT) {
                    continue;
                }
                BlockState ns = world.getBlockState(n);
                if (ns.blocksLight()) {
                    continue;
                }
                int next = level - Math.max(1, ns.opacity());
                if (next > best.getOrDefault(n, 0)) {
                    best.put(n, next);
                    open.add(n);
                }
            }
        }
    }
}
