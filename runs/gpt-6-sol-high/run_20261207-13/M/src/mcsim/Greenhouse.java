package mcsim;

/** A rectangular glass roof; reports how much of the floor underneath is lit by the sky. */
public class Greenhouse {
    private final World world;
    private final int minX;
    private final int maxX;
    private final int minZ;
    private final int maxZ;
    private final int roofY;

    public Greenhouse(World world, int minX, int maxX, int minZ, int maxZ, int roofY) {
        this.world = world;
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
        this.roofY = roofY;
    }

    public void buildRoof() {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                world.setBlock(new BlockPos(x, roofY, z), Blocks.GLASS);
            }
        }
    }

    public int area() {
        return (maxX - minX + 1) * (maxZ - minZ + 1);
    }

    /** Number of floor columns whose brightness is enough for crops. */
    public int brightColumns(int floorY) {
        int n = 0;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (world.getBrightness(new BlockPos(x, floorY, z)) >= CropSystem.MIN_BRIGHTNESS) {
                    n++;
                }
            }
        }
        return n;
    }
}
