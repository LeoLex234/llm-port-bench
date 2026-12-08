package dev.galacticraftlegacy.galacticraft.world;

import com.mojang.logging.LogUtils;
import dev.galacticraftlegacy.galacticraft.GalacticraftLegacy;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * W1 verification probe for dedicated servers without a client or console. Inert unless the JVM
 * property galacticraft.w1Probe=true is set. It reads the live planets and the Overworld through the
 * same public calls the game uses (getTimeOfDay, getSkyDarken, isDay, the mod-side PlanetClock.isDaytime,
 * sky light) and logs W1PROBE lines; with galacticraft.w1LightProbe=[body:]cx,cz;... (body defaults to
 * moon) it also inspects those chunks, then saves and stops.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClockProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("galacticraft.w1Probe");
    private static final int PROBE_TICK = 200, STOP_TICK = 260;
    private static int ticks;

    /**
     * The four original providers, written out here independently of PlanetClock: getDayLength, the
     * constant calculateCelestialAngle where one exists, and a forced isDaytime where one exists.
     * WorldProviderMoon 45-47, WorldProviderMars 46-48, WorldProviderVenus 80-82,
     * WorldProviderAsteroids 56-58 / 69-72 / 60-62.
     */
    private record Planet(String name, ResourceKey<Level> dimension, long dayLength,
                          Float fixedAngle, Boolean forcedDaytime) { }

    private static final List<Planet> PLANETS = List.of(
        new Planet("moon", GCDimensions.MOON, 192000L, null, null),
        new Planet("mars", GCDimensions.MARS, 24660L, null, null),
        new Planet("venus", GCDimensions.VENUS, 720000L, null, null),
        new Planet("asteroids", GCDimensions.ASTEROIDS, 0L, 0.25F, Boolean.TRUE));

    private record LightChunk(Planet planet, int x, int z) { }

    private PlanetClockProbe() { }

    private static Planet planet(String name) {
        for (Planet planet : PLANETS) if (planet.name().equals(name)) return planet;
        LOGGER.info("W1PROBE unknown_light_probe_body {}", name);
        return null;
    }

    private static List<LightChunk> lightChunks() {
        List<LightChunk> chunks = new ArrayList<>();
        String spec = System.getProperty("galacticraft.w1LightProbe", "").trim();
        if (spec.isEmpty()) return chunks;
        for (String part : spec.split(";")) {
            String entry = part.trim();
            int colon = entry.indexOf(':');
            Planet planet = colon < 0 ? planet("moon") : planet(entry.substring(0, colon).trim());
            if (colon >= 0) entry = entry.substring(colon + 1).trim();
            String[] xz = entry.split(",");
            if (planet != null) {
                chunks.add(new LightChunk(planet, Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim())));
            }
        }
        return chunks;
    }

    @SubscribeEvent public static void chunkLoad(ChunkDataEvent.Load event) {
        if (!ENABLED || !(event.getLevel() instanceof ServerLevel level)) return;
        var pos = event.getChunk().getPos();
        for (LightChunk c : lightChunks()) {
            if (!level.dimension().equals(c.planet().dimension()) || c.x() != pos.x || c.z() != pos.z) continue;
            var sections = event.getData().getList("sections", 10);
            int sky = 0;
            for (int i = 0; i < sections.size(); i++) if (sections.getCompound(i).contains("SkyLight", 7)) sky++;
            LOGGER.info("W1PROBE chunk_load {} {} {} marker={} isLightOn={} sectionsWithSkyLight={}/{} lightCorrectAfterLoad={}",
                c.planet().name(), pos.x, pos.z, event.getData().getBoolean(PlanetClock.SKY_LIGHT_MARKER),
                event.getData().getBoolean("isLightOn"), sky, sections.size(), event.getChunk().isLightCorrect());
        }
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (ticks == 0) {
            for (LightChunk c : lightChunks()) {
                ServerLevel level = server.getLevel(c.planet().dimension());
                if (level != null) level.setChunkForced(c.x(), c.z(), true);
            }
        }
        ticks++;
        if (ticks == PROBE_TICK) {
            report(server.getLevel(Level.OVERWORLD), null);
            for (Planet planet : PLANETS) report(server.getLevel(planet.dimension()), planet);
            for (LightChunk c : lightChunks()) {
                ServerLevel level = server.getLevel(c.planet().dimension());
                if (level != null) light(level, c);
            }
        }
        if (ticks == STOP_TICK && Boolean.getBoolean("galacticraft.w1ProbeStop")) {
            for (LightChunk c : lightChunks()) {
                ServerLevel level = server.getLevel(c.planet().dimension());
                if (level != null) level.setChunkForced(c.x(), c.z(), false);
            }
            LOGGER.info("W1PROBE saving_and_stopping");
            server.saveEverything(false, true, true);
            server.halt(false);
        }
    }

    private static void report(ServerLevel level, Planet planet) {
        String body = planet == null ? "overworld" : planet.name();
        if (level == null) { LOGGER.info("W1PROBE level_missing body={}", body); return; }
        float angle = level.getTimeOfDay(1.0F);
        float vanilla = level.dimensionType().timeOfDay(level.dayTime());
        long planetTime = PlanetClock.planetTime(level);
        float expected = vanilla;
        if (planet != null && planet.fixedAngle() != null) {
            expected = planet.fixedAngle();
        } else if (planet != null && planet.dayLength() > 0L) {
            expected = PlanetClock.celestialAngle(planetTime, 1.0F, planet.dayLength());
        }
        double rain = 1.0 - level.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - level.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(angle * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        boolean vanillaDay = !level.dimensionType().hasFixedTime() && darken < 4;
        // WorldProvider.isDaytime, which 1.12.2 World.isDaytime delegates to: the Forge default is the
        // vanilla skylightSubtracted test, so only a provider override may differ from it.
        boolean expectedDaytime = planet != null && planet.forcedDaytime() != null ? planet.forcedDaytime() : vanillaDay;
        boolean ok = angle == expected && level.getSkyDarken() == darken && level.isDay() == vanillaDay
            && PlanetClock.isDaytime(level) == expectedDaytime;
        if (planet != null) {
            ok = ok && PlanetClock.governs(planet.dimension())
                && PlanetClock.dayLength(planet.dimension()) == planet.dayLength()
                && level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime();
        }
        LOGGER.info("W1PROBE time {} {} dayTime={} planetTime={} dayLength={} angle={} expected={} vanilla24000={} skyDarken={} expectedDarken={} isDay={} gcIsDaytime={} expectedGcIsDaytime={} hasSkyLight={} fixedTime={} result={}",
            body, level.dimension().location(), level.getDayTime(), planetTime, PlanetClock.dayLength(level.dimension()),
            angle, expected, vanilla, level.getSkyDarken(), darken, level.isDay(), PlanetClock.isDaytime(level),
            expectedDaytime, level.dimensionType().hasSkyLight(), level.dimensionType().hasFixedTime(), ok ? "PASS" : "FAIL");
    }

    /** Open sky above the surface must read 15; the first solid block below must not exceed the light above it. */
    private static void light(ServerLevel level, LightChunk c) {
        int cx = c.x(), cz = c.z();
        int checked = 0, open = 0, below = 0;
        StringBuilder sample = new StringBuilder();
        for (int dx = 0; dx < 16; dx += 5) {
            for (int dz = 0; dz < 16; dz += 5) {
                int x = cx * 16 + dx, z = cz * 16 + dz;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                int skyAbove = level.getBrightness(LightLayer.SKY, new BlockPos(x, top + 1, z));
                int skyDeep = level.getBrightness(LightLayer.SKY, new BlockPos(x, top - 8, z));
                checked++;
                if (skyAbove == 15) open++;
                if (skyDeep < 15) below++;
                if (sample.length() < 120) sample.append(x).append(',').append(top).append(',').append(z)
                    .append('=').append(skyAbove).append('/').append(skyDeep).append(' ');
            }
        }
        LOGGER.info("W1PROBE light {} {} {} lightCorrect={} marker_pending_save openSky15={}/{} deepBelow15={}/{} samples[x,top,z=above/deep]={} result={}",
            c.planet().name(), cx, cz, level.getChunk(cx, cz).isLightCorrect(), open, checked, below, checked,
            sample.toString().trim(), open == checked ? "PASS" : "FAIL");
    }
}
