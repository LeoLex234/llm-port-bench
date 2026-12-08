package mcsim;

import java.util.HashMap;
import java.util.Map;

/** Owns the loaded chunks and answers per-column questions that only need chunk data. */
public class ChunkSource {
    private final Map<Long, Chunk> chunks = new HashMap<>();

    private static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
    }

    public Chunk getChunk(int cx, int cz, boolean create) {
        long key = key(cx, cz);
        Chunk c = chunks.get(key);
        if (c == null && create) {
            c = new Chunk(cx, cz);
            chunks.put(key, c);
        }
        return c;
    }

    public int loadedCount() {
        return chunks.size();
    }

    public boolean isLoaded(int cx, int cz) {
        return chunks.containsKey(key(cx, cz));
    }

    /** First free Y above the highest light-absorbing block of the column; 0 if the chunk is not loaded. */
    public int heightAt(int x, int z) {
        Chunk c = getChunk(x >> 4, z >> 4, false);
        return c == null ? 0 : c.getHeights().getHeight(x & 15, z & 15);
    }

    public BlockState stateAt(BlockPos pos) {
        Chunk c = getChunk(pos.chunkX(), pos.chunkZ(), false);
        if (c == null || pos.y() < 0 || pos.y() >= Chunk.HEIGHT) {
            return Blocks.AIR;
        }
        return c.getState(pos.x() & 15, pos.y(), pos.z() & 15);
    }
}
