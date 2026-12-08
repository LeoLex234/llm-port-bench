package mcsim;

/** What the rest of the game is allowed to ask about light and sky exposure. */
public class LevelLightView {
    private final ChunkSource chunks;
    private final LightEngine engine;

    public LevelLightView(ChunkSource chunks, LightEngine engine) {
        this.chunks = chunks;
        this.engine = engine;
    }

    public int skyLight(BlockPos pos) {
        return engine.getSkyLevel(pos);
    }

    public int blockLight(BlockPos pos) {
        return engine.getBlockLevel(pos);
    }

    /**
     * True if nothing that absorbs light is above the position.
     *
     * <p>Answered from the synchronously maintained top-block index instead of the cached
     * sky-light array: the cached value is only refreshed when the light engine's queue is
     * worked off at the end of a tick (under a per-tick budget), so it can be stale for a
     * while after a block is placed. "Can see sky" must be correct immediately.</p>
     */
    public boolean isSkyVisible(BlockPos pos) {
        if (pos.y() >= Chunk.HEIGHT) {
            return true;
        }
        if (pos.y() < 0) {
            return false;
        }
        Chunk chunk = chunks.getChunk(pos.chunkX(), pos.chunkZ(), false);
        if (chunk == null) {
            return true;
        }
        return chunk.getHeights().getTop(pos.x() & 15, pos.z() & 15) < pos.y();
    }

    /** Light as the player would see it, given how dark the sky currently is. */
    public int brightness(BlockPos pos, int skyDarken) {
        return Math.max(Math.max(0, skyLight(pos) - skyDarken), blockLight(pos));
    }
}
