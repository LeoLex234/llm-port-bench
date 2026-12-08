package dev.galacticraftlegacy.galaxyspace.gametest;

import com.mojang.authlib.GameProfile;
import dev.galacticraftlegacy.asmodeuscore.api.detector.PressureEvent;
import dev.galacticraftlegacy.galacticraft.common.station.Freefall;
import dev.galacticraftlegacy.galacticraft.registry.GCEntities;
import dev.galacticraftlegacy.galacticraft.registry.GCItems;
import dev.galacticraftlegacy.galacticraft.survival.SpaceSurvivalCapability;
import dev.galacticraftlegacy.galacticraft.survival.SpaceSurvivalData.GearSlot;
import dev.galacticraftlegacy.galacticraft.world.CelestialGravityRegistry;
import dev.galacticraftlegacy.galacticraft.world.GCDimensions;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineBlockEntity;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineFields;
import dev.galacticraftlegacy.galaxyspace.common.GSMachineKind;
import dev.galacticraftlegacy.galaxyspace.common.block.GSGeyserBlock;
import dev.galacticraftlegacy.galaxyspace.common.block.GSNaturalGasBlock;
import dev.galacticraftlegacy.galaxyspace.registry.GSBlocks;
import dev.galacticraftlegacy.galaxyspace.registry.GSItems;
import dev.galacticraftlegacy.galaxyspace.world.gen.GSWorldDecorationFeature;
import dev.galacticraftlegacy.galaxyspace.world.gen.GSWorldgenRegistries;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("galaxyspace_survival")
@PrefixGameTestTemplate(false)
public final class M3LogicBatch2GameTests {
    private static final String TEMPLATE = "phase8_empty";
    private static final String NAMESPACE = "galaxyspace_survival";
    private static final BlockPos MACHINE = new BlockPos(3, 2, 3);

    // BiomeDecoratorIo.java:60-81; IoBlocks.java:239-265,305-309; TileEntityFuelGenerator.java:95-100.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void ioGeyserIsRegisteredAndHarvestable(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var registries = level.registryAccess();
        var id = id("io_geysers_decoration");
        var configured = registries.registryOrThrow(Registries.CONFIGURED_FEATURE).get(id);
        var placed = registries.registryOrThrow(Registries.PLACED_FEATURE).get(id);
        var biome = registries.registryOrThrow(Registries.BIOME).get(id("io"));
        h.assertTrue(configured != null && placed != null && placed.feature().value() == configured
            && biome.getGenerationSettings().features().stream().flatMap(set -> set.stream()).anyMatch(holder -> holder.value() == placed),
            "Io biome is missing its geyser pass");

        BlockPos surface = h.absolutePos(MACHINE);
        var geyser = (GSGeyserBlock) GSBlocks.WORLD_BLOCKS.get("io_lava_geyser").get();
        level.setBlockAndUpdate(surface.below(2), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(surface.below(), Blocks.LAVA.defaultBlockState());
        GSWorldDecorationFeature.placeIoLavaGeyser(level, surface, RandomSource.create(1));
        BlockPos vent = surface.below();
        h.assertTrue(level.getBlockState(vent).is(geyser) && geyser.hasEnergySource(level, vent), "Lava-top geyser lacks its feed");
        var drops = Block.getDrops(level.getBlockState(vent), level, vent, null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(geyser.asItem()), "Survival harvest did not return the geyser block");

        level.setBlockAndUpdate(vent, GSBlocks.PHASE4_BLOCKS.get("io_ash").get().defaultBlockState());
        GSWorldDecorationFeature.placeIoLavaGeyser(level, surface, RandomSource.create(4096));
        h.assertTrue(level.getBlockState(surface).is(geyser) && geyser.hasEnergySource(level, surface)
            && level.getBlockState(surface.above()).is(Blocks.LAVA), "Ash geyser column differs from the original");
        h.succeed();
    }

    // BlockFluidNatureGas.java:27-85; GSEventHandler.java:704-734; SolarSystemBodies.java:444-446.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void naturalGasRisesSpreadsAndAffectsPlayers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("natural_gas"));
        h.assertTrue(configured != null && configured.feature() == GSWorldgenRegistries.NATURAL_GAS.get()
            && configured.config() instanceof OreConfiguration ore && ore.size == 45, "Natural gas generation is missing");
        var gas = (GSNaturalGasBlock) GSBlocks.NATURAL_GAS.get();
        BlockPos start = h.absolutePos(MACHINE);
        BlockPos top = start.above();
        BlockPos side = top.east();
        level.setBlockAndUpdate(top.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(side.above(), Blocks.STONE.defaultBlockState());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            level.setBlockAndUpdate(start.relative(direction), Blocks.STONE.defaultBlockState());
            if (direction != Direction.EAST) level.setBlockAndUpdate(top.relative(direction), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(start, gas.defaultBlockState());
        gas.tick(level.getBlockState(start), level, start, RandomSource.create(1));
        h.assertTrue(level.getBlockState(start).isAir() && level.getBlockState(top).getFluidState().isSource(), "Gas did not rise as a finite volume");
        gas.tick(level.getBlockState(top), level, top, RandomSource.create(1));
        h.assertTrue(level.getBlockState(top).getValue(GSNaturalGasBlock.QUANTA) == 4
            && level.getBlockState(side).getValue(GSNaturalGasBlock.QUANTA) == 4
            && !level.getFluidState(side).isSource(), "Lateral equalization lost or duplicated gas");

        var unprotected = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "M3GasBare"));
        gas.entityInside(level.getBlockState(side), level, side, unprotected);
        h.assertTrue(unprotected.hasEffect(MobEffects.BLINDNESS) && unprotected.hasEffect(MobEffects.POISON)
            && unprotected.getEffect(MobEffects.BLINDNESS).getAmplifier() == 4
            && unprotected.getEffect(MobEffects.POISON).getDuration() == 100, "Gas contact effects differ");

        var protectedPlayer = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "M3GasTank"));
        var data = SpaceSurvivalCapability.get(protectedPlayer).orElseThrow(IllegalStateException::new);
        data.equipment().setStackInSlot(GearSlot.TANK_1.index(), new ItemStack(GCItems.OXYGEN_TANK_LIGHT.get()));
        int before = data.totalTankOxygen();
        protectedPlayer.tickCount = 1;
        gas.entityInside(level.getBlockState(side), level, side, protectedPlayer);
        h.assertTrue(before > 0 && data.totalTankOxygen() == before && protectedPlayer.hasEffect(MobEffects.BLINDNESS)
            && !protectedPlayer.hasEffect(MobEffects.POISON), "Tank does not protect against the original poison branch");
        h.succeed();
    }

    // GSEventHandler.java:793-799,880-904; GSClientTickHandler.java:182-189.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void gravityFieldCancelsFreefallWithinItsBounds(GameTestHelper h) {
        var machine = placeMachine(h.getLevel(), h.absolutePos(MACHINE), GSMachineKind.GRAVITATION_MODULE);
        var player = h.makeMockPlayer();
        Vec3 inside = Vec3.atCenterOf(machine.getBlockPos().above(2));
        player.setPos(inside);
        h.assertTrue(Freefall.testFreefall(player), "Unpowered field canceled freefall");
        fillEnergy(machine);
        tick(machine);
        h.assertTrue(!Freefall.testFreefall(player), "Powered field did not cancel freefall");
        player.setPos(inside.add(9, 0, 0));
        h.assertTrue(Freefall.testFreefall(player), "Freefall was canceled beyond the original range");
        machine.setItem(1, new ItemStack(GSItems.MODULE_EXPANDER.get()));
        tick(machine);
        h.assertTrue(!Freefall.testFreefall(player) && machine.getUpdateTag().getInt("Range") == 10, // the merged client sync (GSMachineBlockEntity.getUpdateTag) sends the range as "Range"
            "Expanded range was not applied and shared");
        machine.toggleDisabled();
        tick(machine);
        h.assertTrue(Freefall.testFreefall(player), "Disabled field still canceled freefall");
        h.succeed();
    }

    // GSEventHandler.java:830-848,880-904; AsmodeusCore AsmodeusEvent.java:296-329.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void pressureStabilisationRequiresItsUpgrade(GameTestHelper h) {
        var level = h.getLevel();
        var machine = placeMachine(level, h.absolutePos(MACHINE), GSMachineKind.GRAVITATION_MODULE);
        fillEnergy(machine);
        tick(machine);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "M3Pressure"));
        player.setPos(Vec3.atCenterOf(machine.getBlockPos().above()));
        h.assertTrue(!GSMachineFields.inGravityField(level, player.position(), true), "A plain gravity module stabilised pressure");
        machine.setItem(1, new ItemStack(GSItems.MODULE_STABILISER.get()));
        h.assertTrue(GSMachineFields.inGravityField(level, player.position(), true)
            && MinecraftForge.EVENT_BUS.post(new PressureEvent(player, 50F)), "Stabiliser did not supply pressure protection");
        machine.toggleDisabled();
        tick(machine);
        h.assertTrue(!GSMachineFields.inGravityField(level, player.position(), true), "Unpowered output still stabilised pressure");
        h.succeed();
    }

    // TileEntityGravitationModule.java:142-167. Nonliving entities also receive the server-side correction.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void gravityModuleCorrectsAndClampsFallDistance(GameTestHelper h) {
        ServerLevel moon = h.getLevel().getServer().getLevel(GCDimensions.MOON);
        BlockPos pos = new BlockPos(24008, 245, 24008);
        var chunk = new ForcedChunkScope(moon, new ChunkPos(pos));
        chunk.force();
        checkFallDistanceWhenReady(h, moon, pos, chunk);
    }

    private static void checkFallDistanceWhenReady(GameTestHelper h, ServerLevel moon, BlockPos pos, ForcedChunkScope chunk) {
        chunk.runReleasingOnFailure(() -> {
            // TileEntityGravitationModule.java:151-158 queries entities in the ticking machine's world.
            if (!moon.isPositionEntityTicking(pos) || !moon.areEntitiesLoaded(ChunkPos.asLong(pos))) {
                h.assertTrue(h.getTick() < 90, "Moon gravity fixture chunk did not become entity-ticking and loaded");
                h.runAfterDelay(1, () -> checkFallDistanceWhenReady(h, moon, pos, chunk));
                return;
            }
            var original = moon.getBlockState(pos);
            var field = placeMachine(moon, pos, GSMachineKind.GRAVITATION_MODULE);
            var items = new ItemEntity(moon, pos.getX() + 0.5, pos.getY() + 4, pos.getZ() + 0.5, new ItemStack(Items.STICK));
            try {
                h.assertTrue(moon.addFreshEntity(items), "Moon item fixture did not spawn");
                h.assertTrue(moon.getEntitiesOfClass(ItemEntity.class, items.getBoundingBox()).contains(items),
                    "Moon item fixture was outside the world's entity query");
                fillEnergy(field);
                items.fallDistance = 200F;
                tick(field);
                double reduction = 0.08D - CelestialGravityRegistry.find(moon).orElseThrow().livingGravity();
                float expected = (float) (200F - (1F - reduction) / 0.08F * 10D);
                h.assertTrue(field.active() && Math.abs(items.fallDistance - expected) < 0.001,
                    "Expected fall distance " + expected + ", got " + items.fallDistance + ", powered " + field.active());
                items.fallDistance = 1F;
                tick(field);
                h.assertTrue(items.fallDistance == 0F, "Fall distance was not clamped to zero");
            } finally {
                items.discard();
                moon.setBlockAndUpdate(pos, original);
            }
            chunk.release();
            h.succeed();
        });
    }

    // TileEntityPlanetShield.java:175-232,348-365.
    @GameTest(template = TEMPLATE, templateNamespace = NAMESPACE)
    public static void planetaryShieldInterceptsOnlyUpperBubbleAndRollsFragments(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(MACHINE).atY(240);
        var original = level.getBlockState(pos);
        var shield = placeMachine(level, pos, GSMachineKind.PLANET_SHIELD);
        var inbound = GCEntities.METEOR.get().create(level);
        var below = GCEntities.METEOR.get().create(level);
        try {
            for (int tick = 0; tick < 100; tick++) {
                if (tick % 30 == 0) fillEnergy(shield);
                tick(shield);
            }
            fillEnergy(shield);
            Vec3 center = Vec3.atCenterOf(pos);
            inbound.setPos(center.add(0, 8, 0));
            below.setPos(center.add(0, -2, 0));
            h.assertTrue(level.addFreshEntity(inbound) && level.addFreshEntity(below), "Meteor fixtures did not spawn");
            tick(shield);
            h.assertTrue(inbound.isRemoved() && !below.isRemoved(), "Shield did not intercept only the upper bubble");
            RandomSource expected = RandomSource.create(42);
            RandomSource actual = RandomSource.create(42);
            for (int roll = 0; roll < 60; roll++) {
                h.assertTrue(GSMachineFields.meteorFragmentCount(actual) == (expected.nextInt(3) == 0 ? 1 + expected.nextInt(3) : 0),
                    "Fragment probability or stack size differs");
            }
        } finally {
            inbound.discard();
            below.discard();
            level.setBlockAndUpdate(pos, original);
        }
        h.succeed();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("galaxyspace", path);
    }

    private static GSMachineBlockEntity placeMachine(ServerLevel level, BlockPos pos, GSMachineKind kind) {
        level.setBlockAndUpdate(pos, GSBlocks.MACHINES.get(kind).get().defaultBlockState());
        return (GSMachineBlockEntity) level.getBlockEntity(pos);
    }

    private static void fillEnergy(GSMachineBlockEntity machine) {
        var energy = machine.getCapability(ForgeCapabilities.ENERGY, machine.powerSide()).orElseThrow(IllegalStateException::new);
        while (energy.receiveEnergy(Integer.MAX_VALUE, false) > 0) { }
    }

    private static void tick(GSMachineBlockEntity machine) {
        GSMachineBlockEntity.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
}
