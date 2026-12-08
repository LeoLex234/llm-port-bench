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
 * property galacticraft.w1Probe=true is set. It reads the four live planets and Overworld through the same
 * public calls the game uses (getTimeOfDay, getSkyDarken, isDay, sky light) and logs W1PROBE lines;
 * with galacticraft.w1LightProbe=cx,cz;... it also inspects those chunks on each planet.
 * Saving and stopping still requires galacticraft.w1ProbeStop=true.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClockProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("galacticraft.w1Probe");
    private static final int PROBE_TICK = 200, STOP_TICK = 260;
    private static final List<ResourceKey<Level>> PLANETS = List.of(
        GCDimensions.MOON, GCDimensions.MARS, GCDimensions.VENUS, GCDimensions.ASTEROIDS);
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

    @SubscribeEvent public static void chunkLoad(ChunkDataEvent.Load event) {
        if (!ENABLED || !(event.getLevel() instanceof ServerLevel level) || !PLANETS.contains(level.dimension())) return;
        var pos = event.getChunk().getPos();
        for (int[] c : lightChunks()) {
            if (c[0] != pos.x || c[1] != pos.z) continue;
            var sections = event.getData().getList("sections", 10);
            int sky = 0;
            for (int i = 0; i < sections.size(); i++) if (sections.getCompound(i).contains("SkyLight", 7)) sky++;
            LOGGER.info("W1PROBE chunk_load {} {} {} marker={} isLightOn={} sectionsWithSkyLight={}/{} lightCorrectAfterLoad={}",
                level.dimension().location().getPath(), pos.x, pos.z, event.getData().getBoolean(PlanetClock.SKY_LIGHT_MARKER), event.getData().getBoolean("isLightOn"),
                sky, sections.size(), event.getChunk().isLightCorrect());
        }
    }

    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (ticks == 0) {
            for (ResourceKey<Level> dimension : PLANETS) {
                ServerLevel level = server.getLevel(dimension);
                if (level != null) for (int[] c : lightChunks()) level.setChunkForced(c[0], c[1], true);
            }
        }
        ticks++;
        if (ticks == PROBE_TICK) {
            report(server, Level.OVERWORLD);
            for (ResourceKey<Level> dimension : PLANETS) {
                report(server, dimension);
                ServerLevel level = server.getLevel(dimension);
                if (level != null) for (int[] c : lightChunks()) light(level, c[0], c[1]);
            }
        }
        if (ticks == STOP_TICK && Boolean.getBoolean("galacticraft.w1ProbeStop")) {
            for (ResourceKey<Level> dimension : PLANETS) {
                ServerLevel level = server.getLevel(dimension);
                if (level != null) for (int[] c : lightChunks()) level.setChunkForced(c[0], c[1], false);
            }
            LOGGER.info("W1PROBE saving_and_stopping");
            server.saveEverything(false, true, true);
            server.halt(false);
        }
    }

    /** Independent reference: Moon 45-46, Mars 46-47, Venus 80-81, Asteroids 56-57. */
    private static long expectedDayLength(ResourceKey<Level> dimension) {
        if (dimension.equals(GCDimensions.MOON)) return 192000L;
        if (dimension.equals(GCDimensions.MARS)) return 24660L;
        if (dimension.equals(GCDimensions.VENUS)) return 720000L;
        return 0L;
    }

    /** WorldProviderSpace 179-193, independent of the production angle implementation. */
    private static float expectedAngle(long time, float partialTick, long dayLength) {
        int j = (int) (time % dayLength);
        float f1 = (j + partialTick) / (float) dayLength - 0.25F;
        if (f1 < 0.0F) f1++;
        if (f1 > 1.0F) f1--;
        float f2 = f1;
        f1 = 0.5F - Mth.cos(f1 * (float) Math.PI) / 2.0F;
        return f2 + (f1 - f2) / 3.0F;
    }

    private static void report(MinecraftServer server, ResourceKey<Level> dimension) {
        ServerLevel level = server.getLevel(dimension);
        if (level == null) { LOGGER.info("W1PROBE level_missing dimension={} result=FAIL", dimension.location()); return; }
        boolean planet = PLANETS.contains(dimension);
        boolean asteroids = dimension.equals(GCDimensions.ASTEROIDS);
        long length = expectedDayLength(dimension);
        float angle = level.getTimeOfDay(1.0F);
        float vanilla = level.dimensionType().timeOfDay(level.dayTime());
        long planetTime = PlanetClock.planetTime(level);
        // Asteroids 70-71: never feed its zero day length into the common modulo formula.
        float expected = asteroids ? 0.25F : length > 0L ? expectedAngle(planetTime, 1.0F, length) : vanilla;
        double rain = 1.0 - level.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - level.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(expected * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        boolean expectedVanillaDay = !level.dimensionType().hasFixedTime() && darken < 4;
        boolean expectedGcDay = asteroids || expectedVanillaDay;
        boolean ok = PlanetClock.governs(dimension) == planet && PlanetClock.dayLength(dimension) == length
            && (!planet || (level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime()))
            && angle == expected && level.getSkyDarken() == darken && level.isDay() == expectedVanillaDay
            && PlanetClock.isDay(level) == expectedGcDay;
        LOGGER.info("W1PROBE time {} dayTime={} planetTime={} angle={} expected={} vanilla24000={} skyDarken={} expectedDarken={} isDay={} expectedVanillaDay={} gcIsDay={} expectedGcDay={} hasSkyLight={} fixedTime={} result={}",
            level.dimension().location(), level.getDayTime(), planetTime, angle, expected, vanilla, level.getSkyDarken(), darken,
            level.isDay(), expectedVanillaDay, PlanetClock.isDay(level), expectedGcDay,
            level.dimensionType().hasSkyLight(), level.dimensionType().hasFixedTime(), ok ? "PASS" : "FAIL");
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
            level.dimension().location().getPath(), cx, cz, level.getChunk(cx, cz).isLightCorrect(), open, checked, below, checked, sample.toString().trim(),
            open == checked ? "PASS" : "FAIL");
    }
}
