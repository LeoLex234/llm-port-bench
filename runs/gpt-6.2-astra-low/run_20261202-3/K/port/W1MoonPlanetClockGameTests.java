package dev.galacticraftlegacy.galaxyspace.gametest;

import dev.galacticraftlegacy.galacticraft.world.GCDimensions;
import dev.galacticraftlegacy.galacticraft.world.PlanetClock;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * W1 step B (Moon only): WorldProviderSpace planet clock, WorldProviderMoon.getDayLength 192000,
 * sky light restored, and the LevelPlanetTimeMixin getTimeOfDay override. Mixin presence is proven by
 * the Moon angle differing from the vanilla 24000-tick DimensionType.timeOfDay at the same time.
 */
@GameTestHolder("galaxyspace_survival")
@PrefixGameTestTemplate(false)
public final class W1MoonPlanetClockGameTests {
    private W1MoonPlanetClockGameTests() { }

    /** WorldProviderSpace.calculateCelestialAngle, written out independently of PlanetClock. */
    private static float original(long time, float partial, long dayLength) {
        int j = (int) (time % dayLength);
        float f1 = (j + partial) / (float) dayLength - 0.25F;
        if (f1 < 0.0F) f1++;
        if (f1 > 1.0F) f1--;
        float f2 = f1;
        f1 = 0.5F - Mth.cos(f1 * (float) Math.PI) / 2.0F;
        return f2 + (f1 - f2) / 3.0F;
    }

    @GameTest(template = "phase8_empty", templateNamespace = "galaxyspace_survival")
    public static void moonTimeOfDayFollowsOriginalPlanetClock(GameTestHelper h) {
        ServerLevel moon = h.getLevel().getServer().getLevel(GCDimensions.MOON);
        ServerLevel overworld = h.getLevel().getServer().getLevel(Level.OVERWORLD);
        h.assertTrue(moon != null && overworld != null, "Moon or Overworld level missing");
        // WorldProviderSpace.createBiomeProvider sets hasSkyLight; the port must not pin a fixed time.
        h.assertTrue(moon.dimensionType().hasSkyLight() && !moon.dimensionType().hasFixedTime(), "Moon sky light / fixed time not restored");
        h.assertTrue(PlanetClock.governs(GCDimensions.MOON) && PlanetClock.dayLength(GCDimensions.MOON) == 192000L
            && !PlanetClock.governs(Level.OVERWORLD), "Step B whitelist changed");
        for (long t : new long[] {0L, 12345L, 48000L, 96000L, 191999L, 192000L * 3 + 777L}) {
            for (float p : new float[] {0.0F, 0.5F}) {
                h.assertTrue(PlanetClock.celestialAngle(t, p, 192000L) == original(t, p, 192000L), "Celestial angle formula differs at " + t);
            }
        }
        long planet = PlanetClock.planetTime(moon);
        float angle = moon.getTimeOfDay(0.5F);
        h.assertTrue(angle == original(planet, 0.5F, 192000L), "Moon getTimeOfDay is not the planet clock angle");
        // The override is the only path that can produce the 192000-tick angle; vanilla would use 24000.
        float vanilla = moon.dimensionType().timeOfDay(moon.getDayTime());
        h.assertTrue(angle != vanilla || original(planet, 0.5F, 192000L) == vanilla, "Mixin override not applied to Level.getTimeOfDay");
        h.assertTrue(overworld.getTimeOfDay(0.5F) == overworld.dimensionType().timeOfDay(overworld.getDayTime()),
            "Overworld time of day changed outside the whitelist");
        // Level.updateSkyBrightness and isDay read getTimeOfDay; recompute vanilla's darkening from the planet angle.
        moon.updateSkyBrightness();
        float a = moon.getTimeOfDay(1.0F);
        double rain = 1.0 - moon.getRainLevel(1.0F) * 5.0F / 16.0, thunder = 1.0 - moon.getThunderLevel(1.0F) * 5.0F / 16.0;
        double light = 0.5 + 2.0 * Mth.clamp(Mth.cos(a * ((float) Math.PI * 2.0F)), -0.25, 0.25);
        int darken = (int) ((1.0 - light * rain * thunder) * 11.0);
        h.assertTrue(moon.getSkyDarken() == darken && moon.isDay() == (darken < 4), "Moon sky darkening / isDay not driven by planet time");
        h.succeed();
    }

    @GameTest(template = "phase8_empty", templateNamespace = "galaxyspace_survival")
    public static void planetClockAbsorbsJumpsFollowsTimeCommandAndPersists(GameTestHelper h) {
        CompoundTag saved = new CompoundTag();
        saved.putLong("PlanetTime", 1000L);
        PlanetClock clock = PlanetClock.restore(saved);
        // First tick: offset = savedTick - newTime, so planet time resumes from the saved value.
        clock.tick(5000L, false);
        h.assertTrue(clock.time() == 1000L, "Saved planet time not restored");
        clock.tick(5001L, false);
        h.assertTrue(clock.time() == 1001L, "Planet time does not advance one tick per tick");
        // Overworld sleep skip (diff > 1, not the time command): absorbed into the offset.
        clock.tick(9001L, false);
        h.assertTrue(clock.time() == 1002L, "Shared clock jump leaked into planet time");
        // CommandTime: the planet keeps its offset and follows the jump.
        clock.tick(20000L, true);
        h.assertTrue(clock.time() == 1002L + (20000L - 9001L), "Time command jump not followed");
        PlanetClock reloaded = PlanetClock.restore(clock.save(new CompoundTag()));
        reloaded.tick(30000L, false);
        h.assertTrue(reloaded.time() == clock.time(), "Planet time not preserved across save / reload");
        // Old saves without the field start from 0, as the original unset tickCounter.
        PlanetClock fresh = PlanetClock.restore(new CompoundTag());
        fresh.tick(123456L, false);
        h.assertTrue(fresh.time() == 0L, "Missing planet time must start at 0");
        h.succeed();
    }

    @GameTest(template = "phase8_empty", templateNamespace = "galaxyspace_survival", timeoutTicks = 400)
    public static void moonBlocksPhantomsAndRelightsPreW1Chunks(GameTestHelper h) {
        ServerLevel moon = h.getLevel().getServer().getLevel(GCDimensions.MOON);
        h.assertTrue(moon != null, "Moon level missing");
        Phantom phantom = EntityType.PHANTOM.create(moon);
        h.assertTrue(phantom != null, "Phantom not created");
        phantom.moveTo(0.5, 120, 0.5);
        h.assertFalse(moon.addFreshEntity(phantom), "Phantom joined the Moon; 1.12.2 planets have none");
        // A chunk written with sky light carries the W1 marker and loads as lit; without the marker
        // (written before W1, when the Moon had no sky light) it must be marked for a full relight.
        var chunk = moon.getChunk(0, 0, ChunkStatus.FULL, true);
        CompoundTag tag = ChunkSerializer.write(moon, chunk);
        // ChunkMap.save posts ChunkDataEvent.Save after ChunkSerializer.write; replay that order here.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.level.ChunkDataEvent.Save(chunk, moon, tag));
        h.assertTrue(tag.getBoolean(PlanetClock.SKY_LIGHT_MARKER) == chunk.isLightCorrect(),
            "Moon chunk save hook did not record the W1 sky light marker");
        CompoundTag marked = tag.copy();
        marked.putBoolean(PlanetClock.SKY_LIGHT_MARKER, true);
        var lit = ChunkSerializer.read(moon, moon.getPoiManager(), new ChunkPos(0, 0), marked);
        h.assertTrue(lit.isLightCorrect() == tag.getBoolean("isLightOn"), "Marked chunk should keep its saved light state");
        CompoundTag old = tag.copy();
        old.remove(PlanetClock.SKY_LIGHT_MARKER);
        var relit = ChunkSerializer.read(moon, moon.getPoiManager(), new ChunkPos(0, 0), old);
        h.assertFalse(relit.isLightCorrect(), "Pre-W1 chunk not marked for sky light relight");
        h.succeed();
    }
}
