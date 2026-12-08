package dev.galacticraftlegacy.galacticraft.common.rocket;

import dev.galacticraftlegacy.galacticraft.GalacticraftLegacy;
import dev.galacticraftlegacy.galacticraft.common.entity.TieredRocketEntity;
import dev.galacticraftlegacy.galacticraft.common.station.StationHomes;
import dev.galacticraftlegacy.galacticraft.common.station.StationRecord;
import dev.galacticraftlegacy.galacticraft.registry.GCBlocks;
import dev.galacticraftlegacy.galacticraft.registry.GCStationBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import dev.galacticraftlegacy.galacticraft.common.entity.MoonLanderEntity;
import dev.galacticraftlegacy.galacticraft.registry.GCEntities;
import dev.galacticraftlegacy.galacticraft.world.GCDimensions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;
import java.util.UUID;

/** Rocket/pilot handoff on the server thread. No client-supplied coordinates or dimension keys. */
public final class RocketTravel {
    public enum Result { SUCCESS, INVALID_SESSION, UNAVAILABLE, NO_LANDING_SITE, TRANSFER_REJECTED }
    private RocketTravel() { }

    public static Result transfer(ServerPlayer pilot, TieredRocketEntity source, UUID ticket, ServerLevel target) {
        if (target != null && StationHomes.isOrbit(target.dimension())) return Result.UNAVAILABLE;
        if (!source.isSelectionPilot(pilot, ticket) || pilot.getVehicle() != source) return Result.INVALID_SESSION;
        if (target == null) return Result.UNAVAILABLE;
        // TeleportTypeOverworld: no arrival vehicle; the pilot parachutes from Y=250 and the rocket follows in a parachest.
        if (OverworldReturn.appliesTo(target.dimension(), null)) return OverworldReturn.arrive(pilot, source, target);
        BlockPos landing = findLanding(target, source);
        if (landing == null) {
            GalacticraftLegacy.LOGGER.warn("No safe rocket arrival site: pilot={} source={} target={} x={} z={}",
                pilot.getUUID(), source.level().dimension().location(), target.dimension().location(), source.getX(), source.getZ());
            return Result.NO_LANDING_SITE;
        }
        if (target == source.level()) {
            LanderKind landerKind = LanderKind.forDestination(target.dimension());
            if (landerKind == null) {
                source.prepareArrival(landing);
                return Result.SUCCESS;
            }
            // WorldUtil.teleportEntity:651-662,751 also invokes the destination callback when
            // the selected world is the current one. Its Moon/Mars/Asteroids/Venus callback
            // replaces the departing rocket with a lander, balloons, or an entry pod.
            MoonLanderEntity lander = GCEntities.MOON_LANDER.get().create(target);
            if (lander == null) return Result.TRANSFER_REJECTED;
            lander.setKind(landerKind);
            lander.prepare(source, pilot);
            lander.setPos(landing.getX() + 0.5D, landerKind.entryY(), landing.getZ() + 0.5D);
            // The source still exists in this level, so the replacement keeps its new UUID.
            if (!target.addFreshEntity(lander)) return Result.TRANSFER_REJECTED;

            Vec3 originalPosition = source.position();
            float yaw = pilot.getYRot(), pitch = pilot.getXRot();
            boolean committed = false;
            try {
                pilot.closeContainer();
                pilot.stopRiding();
                pilot.teleportTo(lander.getX(), lander.getY() + lander.getPassengersRidingOffset(), lander.getZ());
                if (pilot.startRiding(lander, true)) {
                    pilot.fallDistance = 0.0F;
                    pilot.setDeltaMovement(Vec3.ZERO);
                    lander.resume(pilot);
                    dev.galacticraftlegacy.galacticraft.survival.ParachuteDeployment.onArrival(pilot, true);
                    source.discard();
                    committed = true;
                    return Result.SUCCESS;
                }
            } catch (RuntimeException failure) {
                GalacticraftLegacy.LOGGER.warn("Rocket arrival rejected for {}: {}", pilot.getUUID(), failure.toString());
            } finally {
                if (!committed) {
                    lander.pause();
                    pilot.stopRiding();
                    lander.discard();
                    try {
                        pilot.teleportTo(originalPosition.x, originalPosition.y + source.getPassengersRidingOffset(),
                            originalPosition.z);
                    } catch (RuntimeException failure) {
                        GalacticraftLegacy.LOGGER.warn("Rocket arrival rollback rejected for {}: {}",
                            pilot.getUUID(), failure.toString());
                    }
                    pilot.setYRot(yaw);
                    pilot.setXRot(pitch);
                    pilot.startRiding(source, true);
                    pilot.fallDistance = 0.0F;
                }
            }
            return Result.TRANSFER_REJECTED;
        }
        if (target.getEntity(source.getUUID()) != null
            || !ForgeHooks.onTravelToDimension(source, target.dimension())) return Result.TRANSFER_REJECTED;

        // Prepare a copy before touching the source/pilot. Passengers are transferred explicitly.
        CompoundTag saved = source.saveWithoutId(new CompoundTag());
        saved.remove("Passengers");
        // Each GC destination's ITeleportType.onSpaceDimensionChanged replaces the rocket with its own arrival vehicle
        // (Moon lander, Mars landing balloons, asteroid and Venus entry pods).
        LanderKind landerKind = LanderKind.forDestination(target.dimension());
        boolean moonEntry = landerKind != null;
        Entity arrival;
        if (moonEntry) {
            MoonLanderEntity lander = GCEntities.MOON_LANDER.get().create(target);
            if (lander == null) return Result.TRANSFER_REJECTED;
            lander.setUUID(source.getUUID());
            lander.setKind(landerKind);
            lander.prepare(source, pilot);
            arrival = lander;
        } else {
            Entity created = source.getType().create(target);
            if (!(created instanceof TieredRocketEntity rocket)) return Result.TRANSFER_REJECTED;
            rocket.load(saved);
            rocket.prepareArrival(landing);
            arrival = rocket;
        }
        double arrivalY = moonEntry ? landerKind.entryY() : RocketArrivalFlight.entryY(false, landing.getY());
        arrival.setPos(landing.getX() + 0.5D, arrivalY, landing.getZ() + 0.5D);
        if (!target.addFreshEntity(arrival)) return Result.TRANSFER_REJECTED;

        ServerLevel origin = pilot.serverLevel();
        Vec3 originalPosition = source.position();
        float yaw = pilot.getYRot(), pitch = pilot.getXRot();
        boolean committed = false;
        try {
            pilot.stopRiding();
            pilot.teleportTo(target, arrival.getX(), arrival.getY() + arrival.getPassengersRidingOffset(),
                arrival.getZ(), yaw, pitch);
            if (pilot.serverLevel() == target && pilot.startRiding(arrival, true)) {
                pilot.fallDistance = 0.0F;
                pilot.setDeltaMovement(Vec3.ZERO);
                if (arrival instanceof MoonLanderEntity lander) lander.resume(pilot);
                // WorldUtil.teleportEntity:675-682: an arrival with ridingRocket set always folds the parachute.
                dev.galacticraftlegacy.galacticraft.survival.ParachuteDeployment.onArrival(pilot, true);
                source.discard();
                committed = true;
                return Result.SUCCESS;
            }
        } catch (RuntimeException failure) {
            GalacticraftLegacy.LOGGER.warn("Rocket travel rejected for {}: {}", pilot.getUUID(), failure.toString());
        } finally {
            if (!committed) {
                if (arrival instanceof MoonLanderEntity lander) lander.pause();
                pilot.stopRiding();
                if (pilot.serverLevel() != origin) {
                    try {
                        pilot.teleportTo(origin, originalPosition.x, originalPosition.y + source.getPassengersRidingOffset(),
                            originalPosition.z, yaw, pitch);
                    } catch (RuntimeException failure) {
                        GalacticraftLegacy.LOGGER.warn("Rocket rollback rejected for {}: {}", pilot.getUUID(), failure.toString());
                    }
                }
                if (pilot.serverLevel() == origin) {
                    arrival.discard();
                    pilot.startRiding(source, true);
                } else if (pilot.serverLevel() == target) {
                    // An external hook vetoed rollback as well: retain the cargo at the pilot's destination,
                    // remove the old copy, and let the prepared rocket land. Never leave two saved rockets.
                    source.discard();
                    if (arrival instanceof MoonLanderEntity lander) lander.resume(pilot);
                } else arrival.discard();
                pilot.fallDistance = 0.0F;
            }
        }
        return Result.TRANSFER_REJECTED;
    }

    /** Call only after station UUID and current access were validated on the server. */
    public static Result transferToStation(ServerPlayer pilot, TieredRocketEntity source, UUID ticket,
                                           ServerLevel target, StationRecord station) {
        if (!source.isSelectionPilot(pilot, ticket) || pilot.getVehicle() != source) return Result.INVALID_SESSION;
        if (target == null || StationHomes.find(station.home()).filter(home -> home.orbit().equals(target.dimension())).isEmpty())
            return Result.UNAVAILABLE;

        BlockPos base = StationHomes.arrivalBase(station);
        BlockPos floor = base;
        if (!target.getBlockState(base).is(GCStationBlocks.SPACE_STATION_BASE.get())) {
            BlockPos legacyPad = StationHomes.legacyPad(station);
            if (target.getBlockState(legacyPad).is(GCBlocks.LANDING_PAD_FULL.get())) floor = legacyPad;
            else floor = base.below();
            if (!target.getBlockState(floor).isFaceSturdy(target, floor, Direction.UP) && !floor.equals(legacyPad))
                return Result.NO_LANDING_SITE;
            if (!target.isEmptyBlock(floor.above()) || !target.isEmptyBlock(floor.above(2))) return Result.NO_LANDING_SITE;
        }

        // TeleportTypeOrbit.java:20,25 spawns the pilot one block above the arrival base.
        Vec3 spawn = Vec3.atBottomCenterOf(floor.above());
        BlockPos dropDeck = base.offset(-9, -2, -2);
        if (!target.getBlockState(dropDeck).isFaceSturdy(target, dropDeck, Direction.UP)) {
            // A saved or edited station can be missing the original outside deck. Keep recovery over its arrival floor.
            dropDeck = floor;
        }
        // TeleportTypeOrbit.java:30 spawns the parachest at y=90, 26 blocks above the arrival base.
        Vec3 chest = Vec3.atBottomCenterOf(dropDeck.atY(base.getY() + 26));
        return OverworldReturn.arriveWithoutVehicle(pilot, source, target, spawn, chest);
    }

    public static @Nullable BlockPos findLanding(ServerLevel target, TieredRocketEntity rocket) {
        BlockPos known = rocket.visitedPad(target.dimension().location());
        if (known != null && clearLanding(target, known, true)) return known;
        int x = (int)Math.floor(Math.max(target.getWorldBorder().getMinX() + 4.0D,
            Math.min(target.getWorldBorder().getMaxX() - 4.0D, rocket.getX())));
        int z = (int)Math.floor(Math.max(target.getWorldBorder().getMinZ() + 4.0D,
            Math.min(target.getWorldBorder().getMaxZ() - 4.0D, rocket.getZ())));
        // Search a bounded neighborhood; void/fluid/obstructed destinations fail without editing terrain.
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                BlockPos surface = landingSurface(target, x + dx * 8, z + dz * 8);
                if (surface != null && clearLanding(target, surface, false)) return surface;
            }
        }
        // If the local 24-block neighborhood is obstructed, try nearby wider rings
        // automatically. Only 8 samples per ring; no unbounded terrain scan/generation.
        for (int distance : new int[]{48, 80, 128}) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos surface = landingSurface(target, x + dx * distance, z + dz * distance);
                if (surface != null && clearLanding(target, surface, false)) return surface;
            }
        }
        if (target.dimension().equals(GCDimensions.ASTEROIDS)) return asteroidFallback(target, x, z);
        return null;
    }

    /**
     * TeleportTypeAsteroids.makeSmallLandingSpot: find the highest block in the original four columns
     * (x,z),(x-1,z),(x-1,z-1),(x,z-1) from y255 down to y49 and build makePlatform one layer below it;
     * an empty column gets a platform at 48+nextInt(128). The 3x3 rocket corridor above is then drilled
     * through asteroid blocks only, as goodAsteroidEntry does; anything else still fails safely.
     */
    public static @Nullable BlockPos asteroidFallback(ServerLevel level, int x, int z) {
        // Original scans from y255; stay below clearLanding's arrival ceiling (maxBuildHeight - 8).
        int top = Math.min(255, level.getMaxBuildHeight() - 10);
        int bottom = Math.max(48, level.getMinBuildHeight() + 3);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) level.getChunkAt(new BlockPos(x + dx * 3, 0, z + dz * 3));
        int[][] columns = {{0, 0}, {-1, 0}, {-1, -1}, {0, -1}};
        BlockPos landing = null;
        for (int k = top; k > bottom && landing == null; k--) {
            for (int[] column : columns) {
                if (!level.isEmptyBlock(new BlockPos(x + column[0], k, z + column[1]))) {
                    makePlatform(level, x + column[0], k - 1, z + column[1]);
                    landing = new BlockPos(x, k + 1, z);
                    break;
                }
            }
        }
        if (landing == null) {
            int y = Math.min(top - 1, 48 + level.random.nextInt(128));
            makePlatform(level, x, y, z);
            landing = new BlockPos(x, y + 1, z);
        }
        for (BlockPos cell : BlockPos.betweenClosed(landing.offset(-1, 0, -1),
            new BlockPos(landing.getX() + 1, level.getMaxBuildHeight() - 1, landing.getZ() + 1))) {
            if (isAsteroidBlock(level.getBlockState(cell))) level.removeBlock(cell, false);
        }
        if (clearLanding(level, landing, false)) return landing.immutable();
        GalacticraftLegacy.LOGGER.warn("Asteroid fallback platform at {} is still obstructed by non-asteroid blocks", landing);
        return null;
    }

    private static void makePlatform(ServerLevel level, int x, int y, int z) {
        for (int xx = -3; xx < 3; xx++) for (int zz = -3; zz < 3; zz++)
            if ((xx != -3 || zz != -3 && zz != 2) && (xx != 2 || zz != -3 && zz != 2)) platformBlock(level, x + xx, y, z + zz);
        for (int xx = -2; xx < 2; xx++) for (int zz = -2; zz < 2; zz++) platformBlock(level, x + xx, y - 1, z + zz);
        platformBlock(level, x - 1, y - 2, z - 1);
        platformBlock(level, x - 1, y - 2, z);
        platformBlock(level, x, y - 2, z);
        platformBlock(level, x, y - 2, z - 1);
    }

    /** doBlock: (int)(nextFloat()*1.5F) picks asteroid rock meta 0 (two thirds) or 1, only into air. */
    private static void platformBlock(ServerLevel level, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        int meta = (int) (level.random.nextFloat() * 1.5F);
        if (level.isEmptyBlock(pos)) level.setBlock(pos, dev.galacticraftlegacy.galacticraft.registry.GCBlocks.PHASE4_PLANETS_BLOCKS
            .get("asteroid_rock_" + meta).get().defaultBlockState(), 2);
    }

    /** AsteroidBlocks.blockBasic: the three rocks, the three ores and the decoration block. */
    private static boolean isAsteroidBlock(net.minecraft.world.level.block.state.BlockState state) {
        var blocks = dev.galacticraftlegacy.galacticraft.registry.GCBlocks.PHASE4_PLANETS_BLOCKS;
        for (String id : new String[]{"asteroid_rock_0", "asteroid_rock_1", "asteroid_rock_2", "ore_aluminum_asteroids",
            "ore_ilmenite_asteroids", "ore_iron_asteroids", "asteroid_deco"})
            if (state.is(blocks.get(id).get())) return true;
        return false;
    }

    private static @Nullable BlockPos landingSurface(ServerLevel target, int x, int z) {
        BlockPos probe = new BlockPos(x, target.getMinBuildHeight(), z);
        if (!target.getWorldBorder().isWithinBounds(probe.offset(-2, 0, -2))
            || !target.getWorldBorder().isWithinBounds(probe.offset(2, 0, 2))) return null;
        int top = target.getMinBuildHeight();
        // Load the complete footprint before reading height: Level.getHeight would
        // return minBuildHeight for unloaded chunks, falsely rejecting a first visit.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos column = probe.offset(dx, 0, dz);
            var chunk = target.getChunkAt(column);
            top = Math.max(top, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                column.getX() & 15, column.getZ() & 15) + 1);
        }
        return new BlockPos(x, top, z);
    }

    private static boolean clearLanding(ServerLevel level, BlockPos pos, boolean knownPad) {
        if (pos.getY() <= level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight() - 8) return false;
        if (!level.getWorldBorder().isWithinBounds(pos.offset(-2, 0, -2))
            || !level.getWorldBorder().isWithinBounds(pos.offset(2, 0, 2))) return false;
        level.getChunkAt(pos);
        BlockPos floor = knownPad ? pos : pos.below();
        boolean support = false;
        for (BlockPos cell : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1))) {
            if (!level.getFluidState(cell).isEmpty()) return false;
            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) support = true;
        }
        if (!support || knownPad && level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()) return false;
        int corridorTop = level.getMaxBuildHeight() - 1;
        for (BlockPos cell : BlockPos.betweenClosed(pos.offset(-1, knownPad ? 1 : 0, -1),
            new BlockPos(pos.getX() + 1, corridorTop, pos.getZ() + 1))) {
            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()
                || !level.getFluidState(cell).isEmpty()) return false;
        }
        return true;
    }
}
