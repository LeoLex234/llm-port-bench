package dev.galacticraftlegacy.galaxyspace.common;

import dev.galacticraftlegacy.galacticraft.common.entity.MeteorEntity;
import dev.galacticraftlegacy.galacticraft.common.item.LowGravityArmor;
import dev.galacticraftlegacy.galacticraft.common.entity.AstroMinerEntity;
import dev.galacticraftlegacy.galacticraft.common.station.Freefall;
import dev.galacticraftlegacy.galacticraft.world.CelestialGravityRegistry;
import dev.galacticraftlegacy.galaxyspace.GalaxySpaceLegacy;
import dev.galacticraftlegacy.galaxyspace.config.GSConfigs;
import dev.galacticraftlegacy.galaxyspace.registry.GSItems;
import dev.galacticraftlegacy.galaxyspace.world.GSRadiation;
import dev.galacticraftlegacy.asmodeuscore.api.detector.PressureEvent;
import dev.galacticraftlegacy.galacticraft.survival.SpaceSurvivalEvents;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GalaxySpaceLegacy.MOD_ID)
public final class GSMachineFields {
    private static final UUID GRAVITY_MODIFIER = UUID.fromString("cd6d0128-6671-4ad5-9538-db41df883502");
    private static final Map<Level, Map<GSMachineKind, Set<BlockPos>>> FIELDS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private GSMachineFields() { }

    static void track(GSMachineBlockEntity machine) {
        Level level = machine.getLevel();
        if (level == null) return;
        var kind = machine.kind();
        if (kind != GSMachineKind.RADIATION_STABILISER && kind != GSMachineKind.GRAVITATION_MODULE) return;
        FIELDS.computeIfAbsent(level, key -> new EnumMap<>(GSMachineKind.class))
            .computeIfAbsent(kind, key -> new HashSet<>()).add(machine.getBlockPos().immutable());
    }

    static void untrack(GSMachineBlockEntity machine) {
        Level level = machine.getLevel();
        if (level == null) return;
        var fields = FIELDS.get(level);
        if (fields != null && fields.containsKey(machine.kind())) fields.get(machine.kind()).remove(machine.getBlockPos());
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) FIELDS.remove(level);
    }

    private static Set<BlockPos> positions(Level level, GSMachineKind kind) {
        return FIELDS.getOrDefault(level, Map.of()).getOrDefault(kind, Set.of());
    }

    // GSEventHandler:906-916 / TileEntityRadiationStabiliser:279-295.
    public static boolean stabilises(ServerLevel level, Vec3 position) {
        for (BlockPos source : positions(level, GSMachineKind.RADIATION_STABILISER)) {
            if (level.hasChunkAt(source) && level.getBlockEntity(source) instanceof GSMachineBlockEntity field
                && inBubble(source, field.bubbleSize(), position)) return true;
        }
        return false;
    }

    public static boolean inBubble(BlockPos source, float radius, Vec3 position) {
        return Vec3.atCenterOf(source).distanceToSqr(position) < (double) radius * radius;
    }

    // TileEntityGravitationModule:142-182,339-345. The Forge gravity modifier also affects jump trajectories.
    public static boolean inGravityZone(BlockPos source, int radius, Vec3 position) {
        return position.x > source.getX() - radius && position.x < source.getX() + radius
            && position.y > source.getY() - 4 && position.y < source.getY() + 16
            && position.z > source.getZ() - radius && position.z < source.getZ() + radius;
    }

    // GSEventHandler.java:793-799,830-848,880-904 and GSClientTickHandler.java:182-189.
    public static boolean inGravityField(Level level, Vec3 position, boolean requiresStabiliser) {
        for (BlockPos pos : positions(level, GSMachineKind.GRAVITATION_MODULE)) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof GSMachineBlockEntity field)) continue;
            boolean active = level.isClientSide ? field.getBlockState().getValue(GSMachineBlock.ACTIVE) : field.active();
            if (active && inGravityZone(pos, field.gravityRange(), position)
                && (!requiresStabiliser || field.hasStabiliser())) return true;
        }
        return false;
    }

    @SubscribeEvent public static void onFreefall(Freefall.Check event) {
        LivingEntity entity = event.getEntity();
        if (inGravityField(entity.level(), entity.position(), false)) event.setCanceled(true);
    }

    @SubscribeEvent public static void onPressure(PressureEvent event) {
        ServerPlayer player = event.getEntity();
        if (!GSConfigs.COMMON.enablePressureSystem.get() || GSRadiation.protectArmor(player)
            || inGravityField(player.level(), player.position(), true) || SpaceSurvivalEvents.ridesSealedCraft(player)
            || !GSConfigs.COMMON.enablePressureEffectForAndroid.get() || !GSRadiation.isAndroid(player)) {
            event.setCanceled(true);
        }
    }

    // TileEntityGravitationModule.java:142-167. The original includes non-living entities and excludes the Astro Miner.
    static void adjustFallDistances(ServerLevel level, GSMachineBlockEntity field) {
        var profile = CelestialGravityRegistry.find(level).orElse(null);
        if (profile == null) return;
        BlockPos pos = field.getBlockPos();
        int range = field.gravityRange();
        AABB bounds = new AABB(pos.getX() - range, pos.getY() - 4, pos.getZ() - range,
            pos.getX() + range, pos.getY() + 16, pos.getZ() + range);
        float correction = (float) (strengthDifference(field, profile) * 10D);
        for (Entity entity : level.getEntities((Entity) null, bounds, entity -> !(entity instanceof AstroMinerEntity))) {
            entity.fallDistance = Math.max(0F, entity.fallDistance - correction);
        }
    }

    private static double strengthDifference(GSMachineBlockEntity field, CelestialGravityRegistry.GravityProfile profile) {
        double reduction = CelestialGravityRegistry.VANILLA_LIVING_GRAVITY - profile.livingGravity();
        return (field.gravityStrength() - reduction) / 0.08F;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void livingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;
        var gravity = entity.getAttribute(ForgeMod.ENTITY_GRAVITY.get());
        if (gravity == null) return;
        double adjustment = 0;
        var profile = CelestialGravityRegistry.find(level);
        if (profile.isPresent() && !entity.isNoGravity() && respondsToGravityField(entity)) {
            for (BlockPos pos : positions(level, GSMachineKind.GRAVITATION_MODULE)) {
                if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof GSMachineBlockEntity field)
                    || !field.active() || !inGravityZone(pos, field.gravityRange(), entity.position())) continue;
                double ticks = entity instanceof Player ? 300D : 200D;
                adjustment += strengthDifference(field, profile.get()) / ticks;
            }
        }
        AttributeModifier old = gravity.getModifier(GRAVITY_MODIFIER);
        if (old != null && old.getAmount() == adjustment) return;
        if (old != null) gravity.removeModifier(GRAVITY_MODIFIER);
        if (adjustment != 0) gravity.addTransientModifier(new AttributeModifier(GRAVITY_MODIFIER,
            "GalaxySpace gravity module", adjustment, AttributeModifier.Operation.ADDITION));
    }

    private static boolean respondsToGravityField(LivingEntity entity) {
        if (!(entity instanceof Player player)) return true;
        if (player.getAbilities().flying) return false;
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        return !(boots.getItem() instanceof LowGravityArmor armor && armor.negatesLowGravity(boots));
    }

    // TileEntityPlanetShield:186-232,348-365. Only the part of the bubble above the machine checks meteors.
    static void interceptMeteors(ServerLevel level, GSMachineBlockEntity shield) {
        BlockPos pos = shield.getBlockPos();
        float radius = shield.bubbleSize();
        AABB bounds = new AABB(Mth.floor(pos.getX() - radius), pos.getY(), Mth.floor(pos.getZ() - radius),
            Mth.floor(pos.getX() + radius), Mth.floor(pos.getY() + radius), Mth.floor(pos.getZ() + radius));
        for (MeteorEntity meteor : level.getEntitiesOfClass(MeteorEntity.class, bounds)) {
            Vec3 point = meteor.tickCount == 0 ? meteor.position() : new Vec3(meteor.xOld, meteor.yOld, meteor.zOld);
            if (!inBubble(pos, radius, point)) continue;
            level.explode(meteor, point.x, point.y, point.z, 5F, true, Level.ExplosionInteraction.BLOCK);
            int fragmentCount = meteorFragmentCount(level.random);
            if (fragmentCount > 0) {
                ItemStack fragments = new ItemStack(GSItems.PHASE4_ITEMS.get("meteoric_iron_fragments").get(), fragmentCount);
                if (shield.hasStabiliser()) {
                    ItemStack stack = shield.getItem(5);
                    int room = stack.isEmpty() || ItemStack.isSameItemSameTags(stack, fragments)
                        ? fragments.getMaxStackSize() - stack.getCount() : 0;
                    int collected = Math.min(room, fragments.getCount());
                    if (collected > 0) shield.addOutput(5, fragments.split(collected));
                }
                if (!fragments.isEmpty()) level.addFreshEntity(new ItemEntity(level, point.x, point.y, point.z, fragments));
            }
            meteor.discard();
            shield.spendOnMeteor();
        }
    }

    /** TileEntityPlanetShield.java:199-225. The count roll is only made on a successful drop roll. */
    public static int meteorFragmentCount(RandomSource random) {
        return random.nextInt(3) == 0 ? 1 + random.nextInt(3) : 0;
    }
}

