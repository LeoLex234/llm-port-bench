package dev.galacticraftlegacy.galacticraft.world;

import dev.galacticraftlegacy.galacticraft.GalacticraftLegacy;
import dev.galacticraftlegacy.galacticraft.network.GCNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * W1: per-dimension planet time from WorldProviderSpace (1.12.2). Planet time is the shared day time
 * plus a per-dimension offset; jumps of the shared clock (sleeping in the Overworld) are absorbed into
 * the offset, except jumps made by the time command, which planets follow. The celestial angle uses
 * WorldProviderSpace.calculateCelestialAngle with each body's getDayLength.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClock extends SavedData {
    /** Planets module dimensions, keyed as their dimension_type/effects ids (galacticraftplanets namespace). */
    public static final ResourceKey<Level> MARS = planet("mars");
    public static final ResourceKey<Level> VENUS = planet("venus");
    public static final ResourceKey<Level> ASTEROIDS = planet("asteroids");
    /**
     * Step C whitelist: every WorldProviderSpace body with its getDayLength. WorldProviderMoon 192000,
     * WorldProviderMars 24660, WorldProviderVenus 720000, WorldProviderAsteroids 0.
     */
    private static final Map<ResourceKey<Level>, Long> DAY_LENGTHS = Map.of(
        GCDimensions.MOON, 192000L, MARS, 24660L, VENUS, 720000L, ASTEROIDS, 0L);
    /** WorldProviderAsteroids overrides calculateCelestialAngle with a constant 0.25F. */
    private static final Map<ResourceKey<Level>, Float> FIXED_ANGLES = Map.of(ASTEROIDS, 0.25F);
    /** WorldProviderAsteroids.isDaytime always returns true; other bodies keep Forge's skylightSubtracted < 4. */
    private static final Set<ResourceKey<Level>> ALWAYS_DAYTIME = Set.of(ASTEROIDS);
    private static final String DATA_NAME = "galacticraftcore_planet_clock";
    /** Chunks saved before W1 enabled sky light carry no sky light data and must be relit once. */
    public static final String SKY_LIGHT_MARKER = "galacticraftcore:W1SkyLight";
    private static final Map<ResourceKey<Level>, PlanetClock> SERVER = new ConcurrentHashMap<>();
    private static final Map<ResourceKey<Level>, Long> CLIENT_OFFSETS = new ConcurrentHashMap<>();
    private static volatile boolean timeCommandPending;

    private long savedPlanetTime;
    private long offset;
    private long preTickTime = Long.MIN_VALUE;

    private PlanetClock(long savedPlanetTime) { this.savedPlanetTime = savedPlanetTime; }

    private static ResourceKey<Level> planet(String path) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation("galacticraftplanets", path));
    }

    public static boolean governs(ResourceKey<Level> dimension) { return DAY_LENGTHS.containsKey(dimension); }
    public static long dayLength(ResourceKey<Level> dimension) { return DAY_LENGTHS.getOrDefault(dimension, 0L); }
    /** The provider's constant celestial angle, or null when the angle follows the planet clock. */
    public static Float fixedAngle(ResourceKey<Level> dimension) { return FIXED_ANGLES.get(dimension); }

    /** WorldProviderSpace.calculateCelestialAngle, verbatim. */
    public static float celestialAngle(long planetTime, float partialTick, long dayLength) {
        int j = (int) (planetTime % dayLength);
        float f1 = (j + partialTick) / (float) dayLength - 0.25F;
        if (f1 < 0.0F) f1++;
        if (f1 > 1.0F) f1--;
        float f2 = f1;
        f1 = 0.5F - Mth.cos(f1 * (float) Math.PI) / 2.0F;
        return f2 + (f1 - f2) / 3.0F;
    }

    /** Planet time on either side; levels outside the whitelist keep the shared day time. */
    public static long planetTime(Level level) {
        long shared = level.getDayTime();
        if (!governs(level.dimension())) return shared;
        if (level.isClientSide()) return shared + CLIENT_OFFSETS.getOrDefault(level.dimension(), 0L);
        PlanetClock clock = SERVER.get(level.dimension());
        return clock == null || clock.preTickTime == Long.MIN_VALUE ? shared : shared + clock.offset;
    }

    /** Body of the Level.getTimeOfDay override added by the W1 mixin. */
    public static float timeOfDay(Level level, float partialTick) {
        Float fixed = fixedAngle(level.dimension());
        if (fixed != null) return fixed;
        long length = dayLength(level.dimension());
        if (length <= 0L) return level.dimensionType().timeOfDay(level.dayTime());
        return celestialAngle(planetTime(level), partialTick, length);
    }

    /**
     * Galacticraft-side World.isDaytime: the provider's isDaytime. Forge's default is skylightSubtracted < 4,
     * which Level.isDay() matches on bodies without a fixed time; WorldProviderAsteroids returns true.
     */
    public static boolean isDaytime(Level level) {
        return ALWAYS_DAYTIME.contains(level.dimension()) || level.isDay();
    }

    public static long offset(ServerLevel level) {
        PlanetClock clock = SERVER.get(level.dimension());
        return clock == null ? 0L : clock.offset;
    }

    public static void acceptClientOffset(ResourceKey<Level> dimension, long offset) {
        if (governs(dimension)) CLIENT_OFFSETS.put(dimension, offset);
    }

    /** WorldProviderSpace.updateWeather: first tick restores the saved time, later jumps are absorbed. */
    public boolean tick(long sharedTime, boolean commandJump) {
        long before = offset;
        if (preTickTime == Long.MIN_VALUE) {
            offset = Math.max(savedPlanetTime, 0L) - sharedTime;
        } else {
            long diff = sharedTime - preTickTime;
            if (diff > 1L && !commandJump) offset -= diff - 1L;
        }
        preTickTime = sharedTime;
        savedPlanetTime = sharedTime + offset;
        setDirty();
        return offset != before;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putLong("PlanetTime", savedPlanetTime);
        return tag;
    }

    private static PlanetClock load(CompoundTag tag) { return new PlanetClock(tag.getLong("PlanetTime")); }

    /** Test seam: a detached clock restored from saved data, as on world load. */
    public static PlanetClock restore(CompoundTag tag) { return load(tag); }
    public long time() { return savedPlanetTime; }

    /** Test seam: the server clock of a whitelisted level, created on demand. */
    public static PlanetClock of(ServerLevel level) {
        return SERVER.computeIfAbsent(level.dimension(), key -> level.getDataStorage()
            .computeIfAbsent(PlanetClock::load, () -> new PlanetClock(0L), DATA_NAME));
    }

    @SubscribeEvent public static void levelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && governs(level.dimension())) of(level);
    }

    @SubscribeEvent public static void levelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) SERVER.remove(level.dimension());
    }

    @SubscribeEvent public static void command(CommandEvent event) {
        var nodes = event.getParseResults().getContext().getNodes();
        if (!nodes.isEmpty() && "time".equals(nodes.get(0).getNode().getName())) timeCommandPending = true;
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) timeCommandPending = false;
    }

    @SubscribeEvent public static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel level)
            || !governs(level.dimension())) return;
        if (of(level).tick(level.getDayTime(), timeCommandPending)) {
            for (ServerPlayer player : level.players()) sync(player);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) { syncPlayer(event.getEntity()); }
    @SubscribeEvent public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) { syncPlayer(event.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { syncPlayer(event.getEntity()); }

    private static void syncPlayer(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer serverPlayer) sync(serverPlayer);
    }

    public static void sync(ServerPlayer player) {
        if (player.level() instanceof ServerLevel level && governs(level.dimension())) {
            GCNetwork.sendPlanetClock(player, level.dimension(), of(level).offset);
        }
    }

    /** Original 1.12.2 planets have no phantoms; sky light at night would otherwise let PhantomSpawner run. */
    @SubscribeEvent public static void blockPhantoms(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof Phantom
            && governs(event.getLevel().dimension())) event.setCanceled(true);
    }

    /** Chunks written before W1 have isLightOn=true but no sky light layers; force one full relight. */
    @SubscribeEvent public static void chunkLoad(ChunkDataEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && governs(level.dimension())
            && level.dimensionType().hasSkyLight() && !event.getData().getBoolean(SKY_LIGHT_MARKER)) {
            event.getChunk().setLightCorrect(false);
        }
    }

    @SubscribeEvent public static void chunkSave(ChunkDataEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel level && governs(level.dimension())
            && level.dimensionType().hasSkyLight() && event.getChunk().isLightCorrect()) {
            event.getData().putBoolean(SKY_LIGHT_MARKER, true);
        }
    }
}
