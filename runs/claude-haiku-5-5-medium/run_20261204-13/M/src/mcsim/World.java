package mcsim;

/** The level: chunks, time, weather, scheduled ticks and the light engine. */
public class World {
    private final ChunkSource chunks = new ChunkSource();
    private final DayNightCycle dayNight = new DayNightCycle();
    private final Weather weather;
    private final TickScheduler scheduler = new TickScheduler();
    private final LightEngine lightEngine = new LightEngine(this);
    private final LevelLightView lightView = new LevelLightView(chunks, lightEngine);
    private long gameTime;
    private int maxLightUpdatesPerTick = 256;

    public World(long seed) {
        this.weather = new Weather(seed);
        this.weather.setRaining(false, 1_000_000);
    }

    public Chunk getChunk(int cx, int cz, boolean create) {
        return chunks.getChunk(cx, cz, create);
    }

    public ChunkSource getChunkSource() {
        return chunks;
    }

    public long getGameTime() {
        return gameTime;
    }

    public DayNightCycle getDayNight() {
        return dayNight;
    }

    public Weather getWeather() {
        return weather;
    }

    public TickScheduler getScheduler() {
        return scheduler;
    }

    public LightEngine getLightEngine() {
        return lightEngine;
    }

    public void setMaxLightUpdatesPerTick(int n) {
        this.maxLightUpdatesPerTick = Math.max(0, n);
    }

    public int getMaxLightUpdatesPerTick() {
        return maxLightUpdatesPerTick;
    }

    public boolean isInBuildRange(BlockPos pos) {
        return pos.y() >= 0 && pos.y() < Chunk.HEIGHT;
    }

    public BlockState getBlockState(BlockPos pos) {
        return chunks.stateAt(pos);
    }

    public boolean isAir(BlockPos pos) {
        return getBlockState(pos).isAir();
    }

    /** Places a block. Returns false if nothing changed. */
    public boolean setBlock(BlockPos pos, BlockState state) {
        if (!isInBuildRange(pos)) {
            return false;
        }
        Chunk c = chunks.getChunk(pos.chunkX(), pos.chunkZ(), true);
        BlockState old = c.getState(pos.x() & 15, pos.y(), pos.z() & 15);
        if (old.equals(state)) {
            return false;
        }
        c.setState(pos.x() & 15, pos.y(), pos.z() & 15, state);
        lightEngine.onBlockChanged(pos, old, state);
        return true;
    }

    /** First free Y above the highest light-absorbing block of the column. */
    public int getHeight(int x, int z) {
        return chunks.heightAt(x, z);
    }

    public int getSkyLight(BlockPos pos) {
        return lightView.skyLight(pos);
    }

    public int getBlockLight(BlockPos pos) {
        return lightView.blockLight(pos);
    }

    public int getSkyDarken() {
        return dayNight.getSkyDarken() + (weather.isRaining() ? 3 : 0);
    }

    /** Effective light level at a position: the brighter of block light and darkened sky light. */
    public int getBrightness(BlockPos pos) {
        return lightView.brightness(pos, getSkyDarken());
    }

    /** True if the position is not covered by anything that absorbs light. */
    public boolean canSeeSky(BlockPos pos) {
        return lightView.isSkyVisible(pos);
    }

    /** True if nothing that absorbs light is above the position, read from the synchronous height index (never lags behind a block change). */
    public boolean isSkyExposedNow(BlockPos pos) {
        return pos.y() >= getHeight(pos.x(), pos.z());
    }

    public boolean isRainingAt(BlockPos pos) {
        return weather.isRaining() && pos.y() >= getHeight(pos.x(), pos.z());
    }

    /** Advances the world by one tick. */
    public void tick() {
        gameTime++;
        dayNight.tick();
        weather.tick();
        scheduler.runDue(this);
        lightEngine.runUpdates(maxLightUpdatesPerTick);
    }

    public void tick(int n) {
        for (int i = 0; i < n; i++) {
            tick();
        }
    }

    /** Works off the whole light queue at once; used after bulk world generation. */
    public void settleLighting() {
        lightEngine.runUpdates(Integer.MAX_VALUE);
    }
}
