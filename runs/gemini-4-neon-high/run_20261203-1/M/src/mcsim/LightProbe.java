package mcsim;

/** Debug helper: describes the light situation at a position. */
public final class LightProbe {
    private LightProbe() {
    }

    public static String sample(World world, BlockPos pos) {
        return pos + " sky=" + world.getSkyLight(pos) + " block=" + world.getBlockLight(pos)
                + " bright=" + world.getBrightness(pos) + " height=" + world.getHeight(pos.x(), pos.z())
                + " open=" + world.canSeeSky(pos);
    }

    /** The sky light values from the top of the column down to y=minY, as a list. */
    public static int[] columnProfile(World world, int x, int z, int fromY, int toY) {
        int n = fromY - toY + 1;
        int[] out = new int[Math.max(0, n)];
        for (int i = 0; i < out.length; i++) {
            out[i] = world.getSkyLight(new BlockPos(x, fromY - i, z));
        }
        return out;
    }

    /** Index of the first (highest) block in the profile that is darker than the sky above. */
    public static int firstShadowIndex(int[] profile) {
        for (int i = 0; i < profile.length; i++) {
            if (profile[i] < LightEngine.MAX_LIGHT) {
                return i;
            }
        }
        return -1;
    }
}
