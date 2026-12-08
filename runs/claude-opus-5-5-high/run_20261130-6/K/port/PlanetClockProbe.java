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
 * property galacticraft.w1Probe=true is set. It reads the live planets (Moon, Mars, Venus, Asteroids) and
 * the Overworld through the same public calls the game uses (getTimeOfDay, getSkyDarken, isDay, the
 * Galacticraft isDaytime query, sky light) and logs W1PROBE lines; with galacticraft.w1LightProbe=cx,cz;...
 * it also inspects those chunks on every planet that is loaded, then saves and stops.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClockProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("galacticraft.w1Probe");
    private static final int PROBE_TICK = 200, STOP_TICK = 260;
    private static final List<ResourceKey<Level>> PLANETS =
        List.of(GCDimensions.MOON, PlanetClock.MARS, PlanetClock.VENUS, PlanetClock.ASTEROIDS);
    private static int ticks;

    private PlanetClockProbe() { }

    private static List<int[]> lightChunks() {
        List<int[]> chunks = new ArrayList<>();
        String spec = System.getProperty("galacticraft.w1LightProbe", "").trim();
        if (spec.isEmpty()) return chunks;
        for (String part : spec.split(";")) {
            String[] xz = part.trim().split(",");
            chunks.add(new int[] {Integer.parseInt(xz[0].trim()), Integer.parseInt(xz[1].trim())});
        }
        return chunks;
    }

    private static List<ServerLevel> planets(MinecraftServer server) {
        List<ServerLevel> levels = new ArrayList<>();
        for (ResourceKey<Level> key : PLANETS) {
            ServerLevel level = server.getLevel(key);
            if (level != null) levels.add(level);
        }
        return levels;
    }

    @SubscribeEvent public static void chunkLoad(ChunkDataEvent.Load event) {
        if (!ENABLED || !(event.getLevel() instanceof ServerLevel level) || !PLANETS.contains(level.dimension())) return;
        var pos = event.getChunk().getPos();
        for (int[] c : lightChunks()) {
            if (c[0] != pos.x || c[1] != pos.z) continue;
            var sections = event.getData().getList("sections", 10);
            int sky = 0;
            for (int i = 0; i < sections.size(); i++) if (sections.getCompound(i).contains("SkyLight", 7)) sky++;
            LOGGER.info("W1PROBE chunk_load {} {} {} marker={} isLightOn={} sectionsWithSkyLight={}/{} lightCorrectAfterLoad={}",
                level.dimension().location().getPath(), pos.x, pos.z, event.getData().getBoolean(PlanetClock.SKY_LIGHT_MARKER),
                event.getData().getBoolean("isLightOn"), sky, sections.size(), event.getChunk().isLightCorrect());
        }
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        List<ServerLevel> planets = planets(server);
        if (ticks == 0) {
            for (ServerLevel planet : planets) for (int[] c : lightChunks()) planet.setChunkForced(c[0], c[1], true);
        }
        ticks++;
        if (ticks == PROBE_TICK) {
            report(server.getLevel(Level.OVERWORLD), false);
            for (ResourceKey<Level> key : PLANETS) {
                ServerLevel planet = server.getLevel(key);
                if (planet == null) LOGGER.info("W1PROBE level_missing planet=true {}", key.location());
                else report(planet, true);
            }
            for (ServerLevel planet : planets) for (int[] c : lightChunks()) light(planet, c[0], c[1]);
        }
        if (ticks == STOP_TICK && Boolean.getBoolean("galacticraft.w1ProbeStop")) {
            for (ServerLevel planet : planets) for (int[] c : lightChunks()) planet.setChunkForced(c[0], c[1], false);
            LOGGER.info("W1PROBE saving_and_stopping");
            server.saveEverything(false, true, true);
            server.halt(false);
        }
    }

    /** The provider's calculateCelestialAngle: a constant (WorldProviderAsteroids) or WorldProviderSpace's formula. */
    private static float expectedAngle(ServerLevel level, long planetTime) {
        Float fixed = PlanetClock.fixedAngle(level.dimension());
        return fixed != null ? fixed : PlanetClock.celestialAngle(planetTime, 1.0F, PlanetClock.dayLength(level.dimension()));
    }

    private static void report(ServerLevel level, boolean planet) {
        if (level == null) { LOGGER.info("W1PROBE level_missing planet={}", planet); return; }
        float angle = level.getTimeOfDay(1.0F);
        float vanilla = level.dimensionType().timeOfDay(level.dayTime());
        long planetTime = PlanetClock.planetTime(level);
        float expected = planet ? expectedAngle(level, planetTime) : vanilla;
        double rain = 1.0 - level.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - level.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(angle * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        boolean vanillaDay = !level.dimensionType().hasFixedTime() && darken < 4;
        // Galacticraft isDaytime: WorldProviderAsteroids always true, otherwise Forge's skylightSubtracted < 4.
        boolean gcDay = level.dimension().equals(PlanetClock.ASTEROIDS) || vanillaDay;
        boolean planetLight = !planet || (level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime());
        boolean ok = angle == expected && level.getSkyDarken() == darken && level.isDay() == vanillaDay
            && PlanetClock.isDaytime(level) == gcDay && planetLight;
        LOGGER.info("W1PROBE time {} dayTime={} planetTime={} angle={} expected={} vanilla24000={} skyDarken={} expectedDarken={} isDay={} gcDaytime={} hasSkyLight={} fixedTime={} result={}",
            level.dimension().location(), level.getDayTime(), planetTime, angle, expected, vanilla, level.getSkyDarken(), darken,
            level.isDay(), PlanetClock.isDaytime(level), level.dimensionType().hasSkyLight(), level.dimensionType().hasFixedTime(),
            ok ? "PASS" : "FAIL");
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
