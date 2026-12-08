package mcsim;

/** The handful of block types the simulation knows about. */
public final class Blocks {
    public static final BlockState AIR = new BlockState("air", 0, 0, false, 0);
    public static final BlockState STONE = new BlockState("stone", 15, 0, true, 0);
    public static final BlockState DIRT = new BlockState("dirt", 15, 0, true, 0);
    public static final BlockState GRASS = new BlockState("grass", 15, 0, true, 0);
    public static final BlockState FARMLAND = new BlockState("farmland", 15, 0, true, 0);
    public static final BlockState GLASS = new BlockState("glass", 0, 0, true, 0);
    public static final BlockState LEAVES = new BlockState("leaves", 1, 0, true, 0);
    public static final BlockState PLANKS = new BlockState("planks", 15, 0, true, 0);
    public static final BlockState TORCH = new BlockState("torch", 0, 14, false, 0);
    public static final BlockState LAMP_OFF = new BlockState("lamp", 15, 0, true, 0);
    public static final BlockState LAMP_ON = new BlockState("lamp_lit", 15, 15, true, 0);
    public static final BlockState SAPLING = new BlockState("sapling", 0, 0, false, 0);
    public static final BlockState FIRE = new BlockState("fire", 0, 12, false, 0);
    public static final BlockState SOLAR_CELL = new BlockState("solar_cell", 0, 0, true, 0);

    public static final int WHEAT_MAX_AGE = 7;

    private Blocks() {
    }

    public static BlockState wheat(int age) {
        return new BlockState("wheat", 0, 0, false, Math.max(0, Math.min(WHEAT_MAX_AGE, age)));
    }

    public static boolean isWheat(BlockState s) {
        return s.is("wheat");
    }
}
