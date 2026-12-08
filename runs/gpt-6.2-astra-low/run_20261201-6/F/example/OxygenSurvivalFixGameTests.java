package dev.galacticraftlegacy.galacticraft.gametest;

import dev.galacticraftlegacy.galacticraft.common.blockentity.OxygenMachineBlockEntity;
import dev.galacticraftlegacy.galacticraft.common.oxygen.OxygenMachineKind;
import dev.galacticraftlegacy.galacticraft.config.HardModeSetting;
import dev.galacticraftlegacy.galacticraft.registry.GCBlocks;
import dev.galacticraftlegacy.galacticraft.registry.GCEntities;
import dev.galacticraftlegacy.galacticraft.registry.GCItems;
import dev.galacticraftlegacy.galacticraft.survival.LegacyThermalExposure;
import dev.galacticraftlegacy.galacticraft.survival.OxygenSealManager;
import dev.galacticraftlegacy.galacticraft.survival.SpaceEnvironmentProfile;
import dev.galacticraftlegacy.galacticraft.survival.SpaceSurvivalData;
import dev.galacticraftlegacy.galacticraft.survival.SpaceSurvivalEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Oxygen and survival audit fixes (H-6, H-7, M-14, L-20..L-23). Evidence, 1.12.2 4.0.7:
 * EventHandlerGC.java:309-332, TileEntityOxygenCollector.java:50-112, TileEntityOxygenSealer.java:96-107,
 * ThreadFindSeal.java:164-174,493-507, GCPlayerHandler.java:520-526,592-644.
 */
@GameTestHolder("galacticraftlanders")
@PrefixGameTestTemplate(false)
public final class OxygenSurvivalFixGameTests {
    private static final String TEMPLATE = "phase8_empty";
    private static final String BATCH = "oxygen_survival_fix";

    private OxygenSurvivalFixGameTests() { }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void nonPlayerMobsSuffocateInAirlessGalacticWorld(GameTestHelper h) {
        LivingEntity cow = (LivingEntity) h.spawn(EntityType.COW, new BlockPos(2, 1, 2));
        cow.tickCount = 100;
        var airless = SpaceEnvironmentProfile.AIRLESS;
        h.assertTrue(SpaceSurvivalEvents.mobSuffocates(cow, airless, true, false, 100), "cow did not suffocate on an airless world");
        h.assertTrue(!SpaceSurvivalEvents.mobSuffocates(cow, airless, true, true, 100), "cow suffocated inside breathable air");
        h.assertTrue(!SpaceSurvivalEvents.mobSuffocates(cow, SpaceEnvironmentProfile.EARTH_LIKE, true, false, 100),
            "cow suffocated in a breathable atmosphere");
        h.assertTrue(!SpaceSurvivalEvents.mobSuffocates(cow, airless, false, false, 100), "cow suffocated outside a Galacticraft dimension");
        cow.tickCount = 101;
        h.assertTrue(!SpaceSurvivalEvents.mobSuffocates(cow, airless, true, false, 100), "cow suffocated off the cooldown tick");
        h.assertTrue(SpaceSurvivalEvents.mobSuffocationDamage(2.0D) == 1.0F && SpaceSurvivalEvents.mobSuffocationDamage(1.0D) == 1.0F
            && SpaceSurvivalEvents.mobSuffocationDamage(6.0D) == 3.0F, "mob suffocation damage is not max(damage / 2, 1)");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void breathableEntitiesAreExemptFromSuffocation(GameTestHelper h) {
        var airless = SpaceEnvironmentProfile.AIRLESS;
        List<EntityType<?>> exempt = List.of(GCEntities.EVOLVED_ZOMBIE.get(), GCEntities.EVOLVED_CREEPER.get(),
            GCEntities.EVOLVED_SKELETON.get(), GCEntities.EVOLVED_SPIDER.get(), GCEntities.EVOLVED_WITCH.get(),
            GCEntities.EVOLVED_ENDERMAN.get(), GCEntities.ALIEN_VILLAGER.get(), GCEntities.SLIMELING.get(),
            GCEntities.SLUDGELING.get(), GCEntities.JUICER.get());
        for (EntityType<?> type : exempt) {
            LivingEntity entity = (LivingEntity) h.spawn(type, new BlockPos(2, 1, 2));
            entity.tickCount = 100;
            h.assertTrue(!SpaceSurvivalEvents.mobSuffocates(entity, airless, true, false, 100),
                type.getDescriptionId() + " should not suffocate (IEntityBreathable)");
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void collectorYieldMatchesLegacyFormula(GameTestHelper h) {
        h.assertTrue(OxygenMachineBlockEntity.collectorHitYield(true, 0) == 93, "atmosphere hit is not 93");
        h.assertTrue(OxygenMachineBlockEntity.collectorHitYield(false, 100) == 75, "100 plants should give floor(75)");
        h.assertTrue(OxygenMachineBlockEntity.collectorHitYield(false, 3) == 2, "3 plants should give floor(2.25)");
        h.assertTrue(OxygenMachineBlockEntity.collectorHitYield(false, 1) == 0, "1 plant should give floor(0.75)");
        // A fixed seed makes the one-in-ten roll reproducible; compare with an independent replay of the same seed.
        RandomSource rng = RandomSource.create(20261117L);
        RandomSource replay = RandomSource.create(20261117L);
        int total = 0, expected = 0, hits = 0;
        for (int i = 0; i < 10_000; i++) {
            total += OxygenMachineBlockEntity.collectorYield(rng, true, 0);
            if (replay.nextInt(10) == 0) { expected += 93; hits++; }
        }
        h.assertTrue(total == expected && hits > 800 && hits < 1200,
            "collector did not roll nextInt(10)==0 per tick (hits=" + hits + ")");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void collectorProducesOneTenthOfTicksAndCountsCrops(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, GCBlocks.oxygenMachine(OxygenMachineKind.COLLECTOR).get().defaultBlockState());
        OxygenMachineBlockEntity collector = (OxygenMachineBlockEntity) h.getBlockEntity(pos);
        h.setBlock(pos.east(2), Blocks.OAK_LEAVES);
        h.setBlock(pos.west(2).below(), Blocks.FARMLAND);
        h.setBlock(pos.west(2), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3));
        h.setBlock(pos.north(2), Blocks.GRASS);
        h.assertTrue(collector.nearbyPlantCount() == 2, "leaves and crops should count as plants, got " + collector.nearbyPlantCount());
        collector.setCollectorRandom(RandomSource.create(7L));
        RandomSource replay = RandomSource.create(7L);
        collector.energyStorage().setEnergyStored(30_000);
        int expected = 0;
        for (int i = 0; i < 200; i++) {
            if (replay.nextInt(10) == 0) expected += 93;
            OxygenMachineBlockEntity.serverTick(h.getLevel(), collector.getBlockPos(), collector.getBlockState(), collector);
        }
        int stored = collector.oxygenTank().getFluidAmount();
        h.assertTrue(stored == expected && stored < 200 * 100, "collector output " + stored + " != expected " + expected);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sealerRoomHasNoRadiusLimit(GameTestHelper h) {
        // A 28-cell corridor is longer than the old +-16 block box but far below one sealer's 1250 checks.
        for (int x = 1; x <= 30; x++) for (int y = 1; y <= 3; y++) for (int z = 1; z <= 3; z++)
            h.setBlock(new BlockPos(x, y, z), x == 1 || x == 30 || y != 2 || z != 2 ? Blocks.STONE : Blocks.AIR);
        BlockPos sealer = h.absolutePos(new BlockPos(2, 1, 2));
        OxygenSealManager manager = OxygenSealManager.get(h.getLevel());
        try {
            var result = manager.updateSealer(h.getLevel(), sealer, true);
            h.assertTrue(result.sealed() && manager.isBreathable(h.absolutePos(new BlockPos(29, 2, 2))),
                "long corridor was not sealed (visited " + result.visitedNodes() + ")");
        } finally { manager.removeSealer(sealer); }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sealerChecksAddUpAcrossSealersInOneRoom(GameTestHelper h) {
        // Interior 14 x 7 x 14 = 1372 cells: more than one sealer's 1250 checks, fewer than two sealers' 2500.
        for (int x = 1; x <= 16; x++) for (int y = 1; y <= 9; y++) for (int z = 1; z <= 16; z++) {
            boolean shell = x == 1 || x == 16 || y == 1 || y == 9 || z == 1 || z == 16;
            h.setBlock(new BlockPos(x, y, z), shell ? Blocks.STONE : Blocks.AIR);
        }
        BlockPos first = h.absolutePos(new BlockPos(2, 1, 2)), second = h.absolutePos(new BlockPos(3, 1, 2));
        OxygenSealManager manager = OxygenSealManager.get(h.getLevel());
        try {
            manager.setSealerPowered(first, true);
            h.assertTrue(!manager.updateSealer(h.getLevel(), first, true).sealed(),
                "one sealer sealed a room larger than 1250 cells");
            manager.setSealerPowered(second, true);
            h.assertTrue(manager.updateSealer(h.getLevel(), first, true).sealed(),
                "two powered sealers did not pool their checks");
            // 1.12.2 OxygenPressureProtocol.java:76-78 and ThreadFindSeal.java:498-507.
            BlockPos secondHead = new BlockPos(3, 2, 2);
            h.setBlock(secondHead, Blocks.STONE_SLAB);
            manager.markDirty(h.absolutePos(secondHead));
            h.assertTrue(!manager.updateSealer(h.getLevel(), first, true).sealed(),
                "a powered second sealer under a bottom slab must contribute zero checks");
            h.setBlock(secondHead, Blocks.AIR);
            manager.setSealerPowered(second, false);
            h.assertTrue(!manager.updateSealer(h.getLevel(), first, true).sealed(),
                "an unpowered second sealer still contributed checks");
        } finally {
            manager.setSealerPowered(first, false);
            manager.setSealerPowered(second, false);
            manager.removeSealer(first);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void sealerHeadBlocksOnlyImpermeableBlocks(GameTestHelper h) {
        // 1.12.2 TileEntityOxygenSealer.java:96-107, OxygenPressureProtocol.java:51-91
        // and ThreadFindSeal.java:115-138.
        for (int x = 1; x <= 5; x++) for (int y = 1; y <= 5; y++) for (int z = 1; z <= 5; z++)
            h.setBlock(new BlockPos(x, y, z), x == 1 || x == 5 || y == 1 || y == 5 || z == 1 || z == 5
                ? Blocks.STONE : Blocks.AIR);
        BlockPos local = new BlockPos(3, 1, 3);
        h.setBlock(local, GCBlocks.oxygenMachine(OxygenMachineKind.SEALER).get());
        BlockPos sealer = h.absolutePos(local);
        OxygenSealManager manager = OxygenSealManager.get(h.getLevel());
        BlockPos besideHead = sealer.above().east();
        try {
            h.assertTrue(manager.updateSealer(h.getLevel(), sealer, true).sealed()
                && manager.isBreathable(besideHead), "an air head must allow the room to seal");
            h.setBlock(local.above(), Blocks.STONE);
            var blocked = manager.updateSealer(h.getLevel(), sealer, true);
            h.assertTrue(!blocked.sealed() && blocked.visitedNodes() == 0 && !manager.isBreathable(besideHead),
                "a stone head must grant zero checks and clear the cached seal");
            h.setBlock(local.above(), Blocks.OAK_LEAVES);
            h.assertTrue(manager.updateSealer(h.getLevel(), sealer, true).sealed()
                && manager.isBreathable(besideHead), "permeable leaves above the sealer must allow a scan");
        } finally {
            manager.removeSealer(sealer);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void hardModeEscalatesSuffocationDamage(GameTestHelper h) {
        try (var hard = HardModeSetting.override(true)) {
            SpaceSurvivalData data = new SpaceSurvivalData();
            int[] pulses = new int[3];
            int found = 0;
            for (long t = 1; t <= 12 && found < 3; t++) {
                if (data.tick(SpaceEnvironmentProfile.AIRLESS, false, t, 3).suffocationDamage()) pulses[found++] = data.pulseIncrement();
            }
            h.assertTrue(found == 3 && pulses[0] == 0 && pulses[1] == 1 && pulses[2] == 2,
                "hard mode did not add one to the damage multiplier per pulse");
            data.tick(SpaceEnvironmentProfile.EARTH_LIKE, false, 13, 3);
            boolean pulsed = false;
            for (long t = 14; t <= 20 && !pulsed; t++) {
                pulsed = data.tick(SpaceEnvironmentProfile.AIRLESS, false, t, 3).suffocationDamage();
                if (pulsed) h.assertTrue(data.pulseIncrement() == 0, "breathing did not reset the incremental damage");
            }
        }
        try (var normal = HardModeSetting.override(false)) {
            SpaceSurvivalData data = new SpaceSurvivalData();
            for (long t = 1; t <= 12; t++)
                if (data.tick(SpaceEnvironmentProfile.AIRLESS, false, t, 3).suffocationDamage())
                    h.assertTrue(data.pulseIncrement() == 0, "normal mode escalated damage");
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void tankDrainsWithoutMaskOrGear(GameTestHelper h) {
        SpaceSurvivalData data = new SpaceSurvivalData();
        data.equipment().setStackInSlot(SpaceSurvivalData.GearSlot.TANK_1.index(), new ItemStack(GCItems.OXYGEN_TANK_LIGHT.get()));
        int before = data.totalTankOxygen();
        var result = data.tick(SpaceEnvironmentProfile.AIRLESS, false, 9L, 100);
        h.assertTrue(result.oxygenConsumed() && data.totalTankOxygen() == before - 1,
            "a lone tank did not drain outside breathable air");
        h.assertTrue(result.suffocationDamage(), "a lone tank without mask and gear must still suffocate the player");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ladderKeepsPreviousOxygenSetup(GameTestHelper h) {
        SpaceSurvivalData data = new SpaceSurvivalData();
        data.equipment().setStackInSlot(0, new ItemStack(GCItems.OXYGEN_MASK.get()));
        data.equipment().setStackInSlot(1, new ItemStack(GCItems.OXYGEN_GEAR.get()));
        data.equipment().setStackInSlot(2, new ItemStack(GCItems.OXYGEN_TANK_LIGHT.get()));
        h.assertTrue(data.tick(SpaceEnvironmentProfile.AIRLESS, false, 1L, 100).setupValid(), "equipped setup was not valid");
        data.equipment().setStackInSlot(0, ItemStack.EMPTY);
        data.setOnLadder(true);
        var onLadder = data.tick(SpaceEnvironmentProfile.AIRLESS, false, 2L, 100);
        h.assertTrue(!onLadder.suffocationDamage(), "ladder did not reuse the previous valid oxygen state");
        data.setOnLadder(false);
        h.assertTrue(data.tick(SpaceEnvironmentProfile.AIRLESS, false, 3L, 100).suffocationDamage(),
            "leaving the ladder did not apply the real oxygen state");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void thermalRecoversByThreeOutsideGalacticDimensions(GameTestHelper h) {
        h.assertTrue(LegacyThermalExposure.tick(10, 0.0D, 0, 0.0D, false, 1L, false).level() == 7,
            "non-Galacticraft dimension did not recover by 3");
        h.assertTrue(LegacyThermalExposure.tick(10, 0.0D, 0, 0.0D, false, 1L, true).level() == 8,
            "Galacticraft dimension with modifier 0 did not recover by 2");
        SpaceSurvivalData data = new SpaceSurvivalData();
        CompoundTag tag = new CompoundTag();
        tag.putInt("thermalLevel", -22);
        data.deserializeNBT(tag);
        data.setGalacticDimension(false);
        data.tick(SpaceEnvironmentProfile.EARTH_LIKE, false, 1L, 100);
        h.assertTrue(data.thermalLevel() == -19, "survival data did not apply the non-GC recovery of 3");
        h.succeed();
    }
}
