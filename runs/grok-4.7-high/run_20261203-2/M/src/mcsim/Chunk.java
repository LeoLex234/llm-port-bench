package mcsim;

import java.util.Arrays;

/** A 16 x HEIGHT x 16 slab of the world holding block states, light values and the top-block index. */
public class Chunk {
    public static final int SIZE = 16;
    public static final int HEIGHT = 128;

    private final int cx;
    private final int cz;
    private final BlockState[] states = new BlockState[SIZE * SIZE * HEIGHT];
    private final byte[] skyLight = new byte[SIZE * SIZE * HEIGHT];
    private final byte[] blockLight = new byte[SIZE * SIZE * HEIGHT];
    private final HeightMap heights;

    public Chunk(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
        Arrays.fill(states, Blocks.AIR);
        Arrays.fill(skyLight, (byte) 15);
        this.heights = new HeightMap(this);
    }

    public int getChunkX() {
        return cx;
    }

    public int getChunkZ() {
        return cz;
    }

    public HeightMap getHeights() {
        return heights;
    }

    private static int idx(int lx, int y, int lz) {
        return (y * SIZE + lz) * SIZE + lx;
    }

    public BlockState getState(int lx, int y, int lz) {
        return states[idx(lx, y, lz)];
    }

    /** Replaces a block and updates the top-block index. Returns the previous state. */
    public BlockState setState(int lx, int y, int lz, BlockState state) {
        int i = idx(lx, y, lz);
        BlockState old = states[i];
        states[i] = state;
        heights.onBlockSet(lx, y, lz, state);
        return old;
    }

    public int getSkyLight(int lx, int y, int lz) {
        return skyLight[idx(lx, y, lz)];
    }

    public void setSkyLight(int lx, int y, int lz, int level) {
        skyLight[idx(lx, y, lz)] = (byte) level;
    }

    public int getBlockLight(int lx, int y, int lz) {
        return blockLight[idx(lx, y, lz)];
    }

    public void setBlockLight(int lx, int y, int lz, int level) {
        blockLight[idx(lx, y, lz)] = (byte) level;
    }
}
