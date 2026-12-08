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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * W1 verification probe for dedicated servers without a client or console. Inert unless the JVM
 * property galacticraft.w1Probe=true is set. It reports each W1 body and the Overworld control.
 * With galacticraft.w1LightProbe=cx,cz;... it also samples those chunks on each W1 body.
 */
@Mod.EventBusSubscriber(modid = GalacticraftLegacy.MOD_ID)
public final class PlanetClockProbe {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("galacticraft.w1Probe");
    private static final int PROBE_TICK = 200, STOP_TICK = 260;
    private static final Map<ResourceKey<Level>, Long> EXPECTED_LENGTHS = Map.of(
        GCDimensions.MOON, 192000L, GCDimensions.MARS, 24660L,
        GCDimensions.VENUS, 720000L, GCDimensions.ASTEROIDS, 0L);
    private record ForcedChunk(ResourceKey<Level> dimension, int x, int z) {}
    private static final List<ForcedChunk> forcedByProbe = new ArrayList<>();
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

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void chunkLoad(ChunkDataEvent.Load event) {
        if (!ENABLED || !(event.getLevel() instanceof ServerLevel level) || !EXPECTED_LENGTHS.containsKey(level.dimension())) return;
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
            List<int[]> chunks = lightChunks();
            for (ResourceKey<Level> key : EXPECTED_LENGTHS.keySet()) {
                ServerLevel level = server.getLevel(key);
                if (level == null) continue;
                for (int[] c : chunks) {
                    if (level.setChunkForced(c[0], c[1], true)) forcedByProbe.add(new ForcedChunk(key, c[0], c[1]));
                }
            }
        }
        ticks++;
        if (ticks == PROBE_TICK) {
            report(Level.OVERWORLD, server.overworld());
            List<int[]> chunks = lightChunks();
            for (ResourceKey<Level> key : EXPECTED_LENGTHS.keySet()) {
                ServerLevel level = server.getLevel(key);
                report(key, level);
                if (level != null) for (int[] c : chunks) light(level, c[0], c[1]);
            }
        }
        if (ticks == STOP_TICK) {
            for (ForcedChunk chunk : forcedByProbe) {
                ServerLevel level = server.getLevel(chunk.dimension());
                if (level != null) level.setChunkForced(chunk.x(), chunk.z(), false);
            }
            forcedByProbe.clear();
            if (!Boolean.getBoolean("galacticraft.w1ProbeStop")) return;
            LOGGER.info("W1PROBE saving_and_stopping");
            server.saveEverything(false, true, true);
            server.halt(false);
        }
    }

    private static void report(ResourceKey<Level> key, ServerLevel level) {
        if (level == null) { LOGGER.info("W1PROBE level_missing {} result=FAIL", key.location()); return; }
        float angle = level.getTimeOfDay(1.0F);
        float vanilla = level.dimensionType().timeOfDay(level.dayTime());
        long planetTime = PlanetClock.planetTime(level);
        boolean asteroids = GCDimensions.ASTEROIDS.equals(key);
        Long length = EXPECTED_LENGTHS.get(key);
        float expected = vanilla;
        if (asteroids) expected = 0.25F;
        else if (length != null) expected = PlanetClock.celestialAngle(planetTime, 1.0F, length);
        double rain = 1.0 - level.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - level.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(angle * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        boolean vanillaDay = !level.dimensionType().hasFixedTime() && darken < 4;
        boolean gcDay = PlanetClock.isDaytime(level);
        boolean configOk = length == null || (PlanetClock.dayLength(key) == length && level.dimensionType().hasSkyLight()
            && (asteroids || !level.dimensionType().hasFixedTime()));
        boolean ok = configOk && angle == expected && level.getSkyDarken() == darken
            && level.isDay() == vanillaDay && gcDay == (asteroids || vanillaDay);
        LOGGER.info("W1PROBE time {} dayTime={} planetTime={} angle={} expected={} vanilla24000={} skyDarken={} expectedDarken={} isDay={} hasSkyLight={} fixedTime={} gcDay={} result={}",
            level.dimension().location(), level.getDayTime(), planetTime, angle, expected, vanilla, level.getSkyDarken(), darken,
            level.isDay(), level.dimensionType().hasSkyLight(), level.dimensionType().hasFixedTime(), gcDay, ok ? "PASS" : "FAIL");
    }

    /** Check open sky above the heightmap and record light eight blocks below it for comparison. */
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
        boolean correct = level.getChunk(cx, cz).isLightCorrect();
        LOGGER.info("W1PROBE light {} {} {} lightCorrect={} marker_pending_save openSky15={}/{} deepBelow15={}/{} samples[x,top,z=above/deep]={} result={}",
            level.dimension().location().getPath(), cx, cz, correct, open, checked, below, checked, sample.toString().trim(),
            correct && open == checked ? "PASS" : "FAIL");
    }
}
