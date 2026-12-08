package mcsim;

/**
 * Per-chunk index of the highest light-absorbing block in every column. It is kept up to
 * date synchronously whenever a block in the chunk changes.
 */
public class HeightMap {
    public static final int NONE = -1;

    private final Chunk chunk;
    private final int[] top = new int[Chunk.SIZE * Chunk.SIZE];

    public HeightMap(Chunk chunk) {
        this.chunk = chunk;
        java.util.Arrays.fill(top, NONE);
    }

    private static int idx(int lx, int lz) {
        return lz * Chunk.SIZE + lx;
    }

    /** Y of the highest absorbing block, or NONE for an empty column. */
    public int getTop(int lx, int lz) {
        return top[idx(lx, lz)];
    }

    /** First free Y above the highest absorbing block (0 for an empty column). */
    public int getHeight(int lx, int lz) {
        return top[idx(lx, lz)] + 1;
    }

    /** Called after the block at (lx, y, lz) has been replaced. */
    public void onBlockSet(int lx, int y, int lz, BlockState state) {
        int i = idx(lx, lz);
        if (state.absorbsLight()) {
            if (y > top[i]) {
                top[i] = y;
            }
            return;
        }
        if (y == top[i]) {
            int scan = y - 1;
            while (scan >= 0 && !chunk.getState(lx, scan, lz).absorbsLight()) {
                scan--;
            }
            top[i] = scan < 0 ? NONE : scan;
        }
    }
}
