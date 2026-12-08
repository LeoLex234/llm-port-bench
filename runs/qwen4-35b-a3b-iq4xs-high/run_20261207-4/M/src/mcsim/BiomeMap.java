package mcsim;

/** Decides, per column, whether precipitation is rain or snow, from a simple temperature field. */
public class BiomeMap {
    public enum Precipitation { RAIN, SNOW }

    private final int seaLevel;
    private final int baseTemperature;

    public BiomeMap(int seaLevel, int baseTemperature) {
        this.seaLevel = seaLevel;
        this.baseTemperature = baseTemperature;
    }

    /** Temperature in degrees; drops 1 per 4 blocks above sea level and 1 per 16 columns to the north. */
    public int temperatureAt(BlockPos pos) {
        int altitudeLoss = Math.max(0, pos.y() - seaLevel) / 4;
        int latitudeLoss = Math.max(0, -pos.z()) / 16;
        return baseTemperature - altitudeLoss - latitudeLoss;
    }

    public boolean isCold(BlockPos pos) {
        return temperatureAt(pos) <= 0;
    }

    public Precipitation precipitationAt(World world, BlockPos pos) {
        BlockPos surface = new BlockPos(pos.x(), world.getHeight(pos.x(), pos.z()), pos.z());
        return isCold(surface) ? Precipitation.SNOW : Precipitation.RAIN;
    }

    /** True if something falls from the sky at pos right now. */
    public boolean isPrecipitating(World world, BlockPos pos) {
        return world.isRainingAt(pos);
    }
}
