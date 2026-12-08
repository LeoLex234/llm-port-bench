package gcsim;

import java.util.ArrayDeque;

/** Flood fill over a 2D floor plan to find out whether a room is airtight and how big it is. */
public class SealedRoom {
    private final boolean[][] wall;
    private final int width;
    private final int depth;

    public SealedRoom(String... rows) {
        depth = rows.length;
        width = rows[0].length();
        wall = new boolean[depth][width];
        for (int z = 0; z < depth; z++) {
            for (int x = 0; x < width; x++) {
                wall[z][x] = rows[z].charAt(x) == '#';
            }
        }
    }

    /** Number of open cells reachable from (x, z); -1 if the fill reaches the edge of the plan (a leak). */
    public int volumeFrom(int x, int z) {
        if (wall[z][x]) {
            return 0;
        }
        boolean[][] seen = new boolean[depth][width];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{x, z});
        seen[z][x] = true;
        int count = 0;
        boolean leak = false;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            int[] c = open.poll();
            count++;
            if (c[0] == 0 || c[1] == 0 || c[0] == width - 1 || c[1] == depth - 1) {
                leak = true;
            }
            for (int[] d : dirs) {
                int nx = c[0] + d[0];
                int nz = c[1] + d[1];
                if (nx >= 0 && nz >= 0 && nx < width && nz < depth && !wall[nz][nx] && !seen[nz][nx]) {
                    seen[nz][nx] = true;
                    open.add(new int[]{nx, nz});
                }
            }
        }
        return leak ? -1 : count;
    }

    public boolean isAirtight(int x, int z) {
        return volumeFrom(x, z) > 0;
    }

    /** Oxygen (mB) needed to fill the room: 25 per cell, rounded up to a multiple of 100. */
    public int oxygenToFill(int x, int z) {
        int v = volumeFrom(x, z);
        if (v <= 0) {
            return -1;
        }
        int raw = v * 25;
        return (raw + 99) / 100 * 100;
    }
}
