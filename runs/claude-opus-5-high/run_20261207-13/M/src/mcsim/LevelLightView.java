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
     * True if nothing that absorbs light is above the position. Answered from the chunk's
     * top-block index, which every block change keeps up to date synchronously, so cover placed
     * this tick counts right away instead of only once the light queue has been worked off.
     */
    public boolean isSkyVisible(BlockPos pos) {
        if (pos.y() < 0) {
            return false;
        }
        return pos.y() >= chunks.heightAt(pos.x(), pos.z());
    }

    /** Light as the player would see it, given how dark the sky currently is. */
    public int brightness(BlockPos pos, int skyDarken) {
        return Math.max(Math.max(0, skyLight(pos) - skyDarken), blockLight(pos));
    }
}
