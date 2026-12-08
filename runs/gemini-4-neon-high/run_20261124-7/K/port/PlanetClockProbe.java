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
import java.util.Locale;

/**
 * W1 verification probe for dedicated servers without a client or console. Inert unless the JVM
 * property galacticraft.w1Probe=true is set. It reads the live Overworld, Moon, Mars, Venus, and
 * Asteroids through the same public calls the game uses (getTimeOfDay, getSkyDarken, isDay,
 * PlanetClock.isDaytime, sky light) and logs W1PROBE lines; with
 * galacticraft.w1LightProbe=[dim:]cx,cz;... (defaulting to moon) it also inspects those chunks,
 * then saves and stops.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClockProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("galacticraft.w1Probe");
    private static final int PROBE_TICK = 200, STOP_TICK = 260;
    private static final List<ResourceKey<Level>> PROBED_PLANETS = List.of(
        GCDimensions.MOON, GCDimensions.MARS, GCDimensions.VENUS, GCDimensions.ASTEROIDS
    );
    private static int ticks;

    private record ChunkTarget(ResourceKey<Level> dimension, int x, int z) { }

    private PlanetClockProbe() { }

    private static ResourceKey<Level> parseDimension(String name) {
        return switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "moon", "galacticraftcore:moon" -> GCDimensions.MOON;
            case "mars", "galacticraftplanets:mars" -> GCDimensions.MARS;
            case "venus", "galacticraftplanets:venus" -> GCDimensions.VENUS;
            case "asteroids", "galacticraftplanets:asteroids" -> GCDimensions.ASTEROIDS;
            default -> throw new IllegalArgumentException("Unknown W1 probe dimension: " + name);
        };
    }

    private static List<ChunkTarget> lightChunks() {
        List<ChunkTarget> chunks = new ArrayList<>();
        String spec = System.getProperty("galacticraft.w1LightProbe", "").trim();
        if (spec.isEmpty()) return chunks;
        for (String part : spec.split(";")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            int sep = trimmed.lastIndexOf(':');
            ResourceKey<Level> dim = sep >= 0 ? parseDimension(trimmed.substring(0, sep)) : GCDimensions.MOON;
            String coords = sep >= 0 ? trimmed.substring(sep + 1) : trimmed;
            String[] xz = coords.trim().split(",");
            chunks.add(new ChunkTarget(dim, Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim())));
        }
        return chunks;
    }

    @SubscribeEvent public static void chunkLoad(ChunkDataEvent.Load event) {
        if (!ENABLED || !(event.getLevel() instanceof ServerLevel level) || !PlanetClock.governs(level.dimension())) return;
        var pos = event.getChunk().getPos();
        for (ChunkTarget c : lightChunks()) {
            if (!c.dimension().equals(level.dimension()) || c.x() != pos.x || c.z() != pos.z) continue;
            var sections = event.getData().getList("sections", 10);
            int sky = 0;
            for (int i = 0; i < sections.size(); i++) if (sections.getCompound(i).contains("SkyLight", 7)) sky++;
            LOGGER.info("W1PROBE chunk_load {} {} {} marker={} isLightOn={} sectionsWithSkyLight={}/{} lightCorrectAfterLoad={}",
                level.dimension().location().getPath(), pos.x, pos.z,
                event.getData().getBoolean(PlanetClock.SKY_LIGHT_MARKER), event.getData().getBoolean("isLightOn"),
                sky, sections.size(), event.getChunk().isLightCorrect());
        }
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (ticks == 0) {
            for (ChunkTarget c : lightChunks()) {
                ServerLevel level = server.getLevel(c.dimension());
                if (level != null) level.setChunkForced(c.x(), c.z(), true);
            }
        }
        ticks++;
        if (ticks == PROBE_TICK) {
            report(Level.OVERWORLD, server.getLevel(Level.OVERWORLD), false);
            for (ResourceKey<Level> dim : PROBED_PLANETS) {
                report(dim, server.getLevel(dim), true);
            }
            for (ChunkTarget c : lightChunks()) {
                ServerLevel level = server.getLevel(c.dimension());
                if (level != null) light(level, c.x(), c.z());
            }
        }
        if (ticks == STOP_TICK && Boolean.getBoolean("galacticraft.w1ProbeStop")) {
            for (ChunkTarget c : lightChunks()) {
                ServerLevel level = server.getLevel(c.dimension());
                if (level != null) level.setChunkForced(c.x(), c.z(), false);
            }
            LOGGER.info("W1PROBE saving_and_stopping");
            server.saveEverything(false, true, true);
            server.halt(false);
        }
    }

    private static void report(ResourceKey<Level> dimension, ServerLevel level, boolean planet) {
        if (level == null) { LOGGER.info("W1PROBE level_missing {} planet={}", dimension.location(), planet); return; }
        float angle = level.getTimeOfDay(1.0F);
        float vanilla = level.dimensionType().timeOfDay(level.dayTime());
        long planetTime = PlanetClock.planetTime(level);
        float fixedAngle = PlanetClock.fixedCelestialAngle(level.dimension());
        float expected;
        if (!planet) {
            expected = vanilla;
        } else if (!Float.isNaN(fixedAngle)) {
            expected = fixedAngle;
        } else {
            expected = PlanetClock.celestialAngle(planetTime, 1.0F, PlanetClock.dayLength(level.dimension()));
        }
        double rain = 1.0 - level.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - level.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(angle * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        boolean expectedVanillaDay = !level.dimensionType().hasFixedTime() && darken < 4;
        boolean gcDay = PlanetClock.isDaytime(level);
        boolean expectedGcDay = PlanetClock.isAlwaysDaytime(level.dimension()) || expectedVanillaDay;
        boolean ok = angle == expected
            && level.getSkyDarken() == darken
            && level.isDay() == expectedVanillaDay
            && gcDay == expectedGcDay
            && (!planet || level.dimensionType().hasSkyLight());
        LOGGER.info("W1PROBE time {} dayTime={} planetTime={} angle={} expected={} vanilla24000={} skyDarken={} expectedDarken={} isDay={} gcDay={} hasSkyLight={} fixedTime={} result={}",
            level.dimension().location(), level.getDayTime(), planetTime, angle, expected, vanilla, level.getSkyDarken(), darken,
            level.isDay(), gcDay, level.dimensionType().hasSkyLight(), level.dimensionType().hasFixedTime(), ok ? "PASS" : "FAIL");
    }

    /** Open sky above the surface must read 15; the first solid block below must not exceed the light above it. */
    private static void light(ServerLevel level, int cx, int cz) {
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
            level.dimension().location().getPath(), cx, cz, level.getChunk(cx, cz).isLightCorrect(), open, checked, below, checked,
            sample.toString().trim(), open == checked ? "PASS" : "FAIL");
    }
}
