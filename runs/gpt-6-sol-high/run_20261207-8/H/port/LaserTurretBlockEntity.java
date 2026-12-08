package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.api.energy.EnergyCapabilityHelper;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergyConnection;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergySideConfig;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion;
import dev.galacticraftlegacy.galacticraft.api.entity.ILaserTrackableFast;
import dev.galacticraftlegacy.galacticraft.common.block.LaserTurretBlock;
import dev.galacticraftlegacy.galacticraft.common.entity.MeteorEntity;
import dev.galacticraftlegacy.galacticraft.common.machine.LaserTurretEvents;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import dev.galacticraftlegacy.galacticraft.registry.GCDamageTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** TileEntityLaserTurret server rules; energy and capabilities use the shared solar-array base. */
public final class LaserTurretBlockEntity extends GCEnergyBlockEntity {
    private final List<Entity> tracked = new ArrayList<>();
    private final List<String> players = new ArrayList<>();
    private final List<ResourceLocation> entities = new ArrayList<>();
    private UUID ownerUUID;
    private String ownerName;
    private Set<String> ownerSpaceRace;
    private int ticks;
    private int inputFace;
    private boolean disabled;
    private int disableCooldown;
    public boolean active;
    public int targettedEntity = -1;
    public int chargeLevel;
    public boolean blacklistMode;
    public boolean targetMeteors = true;
    public boolean alwaysIgnoreSpaceRace = true;
    public int priorityClosest = 1;
    public int priorityLowestHealth = 2;
    public int priorityHighestHealth = 3;
    // Original :90-98,355-423: visual interpolation only; never gates server firing.
    public float pitch, yaw, targetPitch, targetYaw;
    public int timeSinceShot = -1;
    public final ItemStackHandler battery = new ItemStackHandler(1) {
        @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.getCapability(ForgeCapabilities.ENERGY).isPresent(); }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<ItemStackHandler> items = LazyOptional.of(() -> battery);
    private final Map<Direction, LazyOptional<IEnergyStorage>> sidedEnergy = new EnumMap<>(Direction.class);

    public LaserTurretBlockEntity(BlockPos pos, BlockState state) {
        // EnergyStorageTile:16-18 / EnergyStorage:18-20: 16000 capacity, 25 receive, 10 extract (gJ).
        super(GCBlockEntities.LASER_TURRET.get(), pos, state, GCEnergyConversion.galacticToFe(16000),
            GCEnergyConversion.galacticToFe(25), GCEnergyConversion.galacticToFe(10), new EnergySideConfig(EnergyConnection.INPUT));
        createInputCapabilities();
    }

    private void createInputCapabilities() {
        sidedEnergy.clear();
        IEnergyStorage input = EnergyCapabilityHelper.forConnection(energyStorage(), EnergyConnection.INPUT);
        IEnergyStorage disconnected = EnergyCapabilityHelper.forConnection(energyStorage(), EnergyConnection.NONE);
        for (Direction direction : Direction.values()) {
            sidedEnergy.put(direction, LazyOptional.of(() -> new IEnergyStorage() {
                private IEnergyStorage current() {
                    return direction == inputDirection() ? input : disconnected;
                }

                @Override public int receiveEnergy(int amount, boolean simulate) { return current().receiveEnergy(amount, simulate); }
                @Override public int extractEnergy(int amount, boolean simulate) { return current().extractEnergy(amount, simulate); }
                @Override public int getEnergyStored() { return current().getEnergyStored(); }
                @Override public int getMaxEnergyStored() { return current().getMaxEnergyStored(); }
                @Override public boolean canExtract() { return current().canExtract(); }
                @Override public boolean canReceive() { return current().canReceive(); }
            }));
        }
    }
    public UUID ownerUUID() { return ownerUUID; }
    public String ownerName() { return ownerName; }
    public List<String> players() { return List.copyOf(players); }
    public List<ResourceLocation> entities() { return List.copyOf(entities); }
    public boolean disabled() { return disabled; }
    public int disableCooldown() { return disableCooldown; }
    public int inputFace() { return inputFace; }
    public void setOwner(UUID id, String name) { ownerUUID = id; ownerName = name; setChanged(); }
    /** Mirrors setOwnerSpaceRace. Automatic lookup awaits the Space Race service port. */
    public void setOwnerSpaceRace(Collection<String> names) { ownerSpaceRace = names == null ? null : Set.copyOf(names); }
    public void addPlayer(String player) { players.add(player); sync(); }
    public void addEntity(ResourceLocation entity) { entities.add(entity); sync(); }
    public void removePlayer(String player) { players.removeIf(player::equals); sync(); }
    public void removeEntity(ResourceLocation entity) { entities.removeIf(entity::equals); sync(); }
    public void setDisabled(boolean value) { if (disableCooldown == 0) { disabled = value; disableCooldown = 10; sync(); } }
    public void setInputFace(int face) { if (face >= 0 && face < 5) { inputFace = face; sync(); } }
    public Direction inputDirection() {
        Direction front = getBlockState().getValue(LaserTurretBlock.FACING);
        return switch (inputFace) {
            case 1 -> front.getCounterClockWise();
            case 2 -> front.getOpposite();
            case 3 -> Direction.UP;
            case 4 -> Direction.DOWN;
            default -> front.getClockWise();
        };
    }
    public void trackEntity(Entity entity) { if (!tracked.contains(entity)) tracked.add(entity); }
    public Vec3 muzzle() { return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 1.78, worldPosition.getZ() + 0.5); }
    private Vec3 offset(Entity entity) { return entity.getEyePosition().subtract(muzzle()); }

    /** Original :210-241; duplicate list entries intentionally toggle once per matching entry. */
    public boolean shouldTarget(Entity entity) {
        boolean result = !blacklistMode;
        if (entity instanceof Player player) {
            if (alwaysIgnoreSpaceRace && (player.getUUID().equals(ownerUUID) || inOwnerSpaceRace(player))) return false;
            for (String name : players) if (name.equalsIgnoreCase(player.getName().getString())) result = !result;
        } else if (entity instanceof TamableAnimal animal && animal.getOwnerUUID() != null) {
            if (animal.getOwnerUUID().equals(ownerUUID) || alwaysIgnoreSpaceRace && animal.getOwner() instanceof Player player && inOwnerSpaceRace(player)) return false;
        } else {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
            for (ResourceLocation entry : entities) if (entry.equals(id)) result = !result;
        }
        return result;
    }
    private boolean inOwnerSpaceRace(Player player) { return ownerSpaceRace != null && ownerSpaceRace.contains(player.getName().getString()); }
    public boolean withinRange(Entity entity) {
        Vec3 vector = offset(entity);
        return (vector.lengthSqr() < 225 || targetMeteors && entity instanceof MeteorEntity && vector.x * vector.x + vector.z * vector.z < 8100)
            && Math.asin(vector.normalize().y) > -Math.PI / 3;
    }
    private boolean enabled() { return energyStorage().getEnergyStored() > GCEnergyConversion.galacticToFe(1000) && !disabled && !level.hasNeighborSignal(worldPosition); }
    public Entity updateTarget() {
        if (level == null || !enabled()) return null;
        List<LivingEntity> candidates = new ArrayList<>();
        tracked.removeIf(Entity::isRemoved);
        for (Entity entity : tracked) {
            if (!shouldTarget(entity) || !withinRange(entity)) continue;
            if (entity instanceof LivingEntity living) candidates.add(living);
            else if (targetMeteors && entity instanceof MeteorEntity) return entity; // :258-259: meteor precedes sorting AND LOS.
        }
        candidates.sort((first, second) -> {
            int distance = Double.compare(offset(first).length(), offset(second).length());
            int health = Float.compare(first.getHealth(), second.getHealth());
            if (priorityClosest < priorityHighestHealth && priorityClosest < priorityLowestHealth)
                return distance != 0 ? distance : priorityLowestHealth < priorityHighestHealth ? health : -health;
            if (priorityHighestHealth < priorityLowestHealth && priorityHighestHealth < priorityClosest) return health != 0 ? -health : distance;
            if (priorityLowestHealth < priorityHighestHealth && priorityLowestHealth < priorityClosest) return health != 0 ? health : distance;
            return 0;
        });
        for (LivingEntity entity : candidates) {
            Vec3 end = entity.getEyePosition();
            Vec3 start = muzzle().add(end.subtract(muzzle()).normalize());
            if (level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity)).getType() != HitResult.Type.BLOCK) return entity;
        }
        return null;
    }
    public void serverTick() {
        if (!(level instanceof ServerLevel server)) return;
        battery.getStackInSlot(0).getCapability(ForgeCapabilities.ENERGY).ifPresent(source -> {
            int request = energyStorage().receiveEnergy(Integer.MAX_VALUE, true);
            energyStorage().receiveEnergy(source.extractEnergy(request, false), false);
        });
        // TileBaseElectricBlock:85-88: even disabled turrets lose 5 gJ every ten ticks.
        if (ticks % 10 == 0) energyStorage().extractEnergy(GCEnergyConversion.galacticToFe(5), false);
        ticks++;
        if (disableCooldown > 0) disableCooldown--;
        if (!enabled()) chargeLevel = 0;
        else if (chargeLevel < 60) chargeLevel++;
        if (ticks % 20 == 0) {
            if (enabled()) {
                for (Entity entity : server.getAllEntities()) if (entity instanceof LivingEntity || entity instanceof ILaserTrackableFast) trackEntity(entity);
            } else tracked.clear();
            Entity target = updateTarget();
            active = target != null && chargeLevel > 0;
            targettedEntity = active ? target.getId() : -1;
        }
        if (chargeLevel >= 60 && targettedEntity != -1) {
            Entity target = level.getEntity(targettedEntity);
            // :338-350 deliberately does not recheck range, health, settings or LOS between scans.
            if (target != null) {
                if (target instanceof LivingEntity living) living.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(GCDamageTypes.LASER_TURRET)), 1.5F);
                else if (target instanceof MeteorEntity) target.discard();
                energyStorage().setEnergyStored(energyStorage().getEnergyStored() - GCEnergyConversion.galacticToFe(1000));
                chargeLevel = 0;
            }
        }
        setChanged();
        if (ticks % 3 == 0) sync();
    }
    public void clientTick() {
        if (chargeLevel > 0 && chargeLevel < 60) chargeLevel++;
        if (chargeLevel < 5) timeSinceShot = 0;
        timeSinceShot++;
        if (active && targettedEntity != -1) {
            Entity target = level.getEntity(targettedEntity);
            if (target != null && !target.isRemoved()) {
                Vec3 vector = offset(target).normalize();
                targetPitch = Math.max(-60, Math.min(90, (float)Math.toDegrees(Math.asin(vector.y))));
                targetYaw = (float)Math.toDegrees(Math.atan2(vector.x, vector.z)) + 90;
                while (targetYaw > 360) targetYaw -= 360;
                while (targetYaw < 0) targetYaw += 360;
            }
        } else targetPitch = -45;
        if (targetYaw > 270 && yaw < 90) yaw += (targetYaw - (yaw + 360)) / 3;
        else if (targetYaw < 90 && yaw > 270) yaw += (targetYaw + 360 - yaw) / 3;
        else yaw += (targetYaw - yaw) / 10;
        pitch += (targetPitch - pitch) / 3;
        while (yaw > 360) yaw -= 360;
        while (yaw < 0) yaw += 360;
        pitch = Math.max(-60, Math.min(90, pitch));
    }
    public void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }
    @Override public void onLoad() { super.onLoad(); LaserTurretEvents.register(this); }
    @Override public void setRemoved() { LaserTurretEvents.unregister(this); super.setRemoved(); }
    @Override public void onChunkUnloaded() { LaserTurretEvents.unregister(this); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag playerTags = new ListTag();
        for (String name : players) { CompoundTag entry = new CompoundTag(); entry.putString("PlayerName", name); playerTags.add(entry); }
        tag.put("PlayerList", playerTags);
        ListTag entityTags = new ListTag();
        for (ResourceLocation id : entities) { CompoundTag entry = new CompoundTag(); entry.putString("EntityRes", id.toString()); entityTags.add(entry); }
        tag.put("EntitiesList", entityTags);
        tag.putBoolean("active", active); tag.putInt("targettedEntity", targettedEntity); tag.putInt("chargeLevel", chargeLevel);
        tag.putBoolean("blacklistMode", blacklistMode); tag.putBoolean("targetMeteors", targetMeteors);
        tag.putBoolean("alwaysIgnoreSpaceRace", alwaysIgnoreSpaceRace);
        tag.putInt("priorityClosest", priorityClosest); tag.putInt("priorityLowestHealth", priorityLowestHealth); tag.putInt("priorityHighestHealth", priorityHighestHealth);
        if (ownerUUID != null) tag.putUUID("ownerUUID", ownerUUID);
        if (ownerName != null) tag.putString("ownerName", ownerName);
        tag.putBoolean("isDisabled", disabled); tag.put("Battery", battery.serializeNBT());
        // IMachineSides.java:226-243,336-354: ELECTRIC_IN ordinal 5, face ordinals LEFT..BOTTOM.
        ListTag sides = new ListTag(); CompoundTag side = new CompoundTag();
        side.putInt("ts", 5); side.putInt("cf", inputFace); sides.add(side); tag.put("macsides", sides);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        // Clear before reload: update packets repeatedly load the same tile in 1.20.1.
        players.clear(); entities.clear();
        ListTag playerTags = tag.getList("PlayerList", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerTags.size(); i++) players.add(playerTags.getCompound(i).getString("PlayerName"));
        ListTag entityTags = tag.getList("EntitiesList", Tag.TAG_COMPOUND);
        for (int i = 0; i < entityTags.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(entityTags.getCompound(i).getString("EntityRes"));
            if (id != null) entities.add(id);
        }
        active = tag.getBoolean("active"); targettedEntity = tag.getInt("targettedEntity"); chargeLevel = tag.getInt("chargeLevel");
        blacklistMode = tag.getBoolean("blacklistMode"); targetMeteors = tag.getBoolean("targetMeteors"); alwaysIgnoreSpaceRace = tag.getBoolean("alwaysIgnoreSpaceRace");
        priorityClosest = tag.getInt("priorityClosest"); priorityLowestHealth = tag.getInt("priorityLowestHealth"); priorityHighestHealth = tag.getInt("priorityHighestHealth");
        ownerUUID = tag.hasUUID("ownerUUID") ? tag.getUUID("ownerUUID") : null; ownerName = tag.contains("ownerName") ? tag.getString("ownerName") : null;
        disabled = tag.getBoolean("isDisabled");
        disableCooldown = tag.contains("disableCooldown") ? tag.getInt("disableCooldown") : 10;
        inputFace = 0;
        ListTag sides = tag.getList("macsides", Tag.TAG_COMPOUND);
        if (sides.size() == 1 && sides.getCompound(0).getInt("ts") == 5) {
            int face = sides.getCompound(0).getInt("cf");
            if (face >= 0 && face < 7) inputFace = face;
        }
        battery.deserializeNBT(tag.getCompound("Battery"));
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata(); tag.putInt("disableCooldown", disableCooldown); return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) load(packet.getTag());
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) return items.cast();
        if (capability == ForgeCapabilities.ENERGY && side != null)
            return side == inputDirection() ? sidedEnergy.get(side).cast() : LazyOptional.empty();
        return super.getCapability(capability, side);
    }
    @Override public void invalidateCaps() {
        super.invalidateCaps();
        items.invalidate();
        sidedEnergy.values().forEach(LazyOptional::invalidate);
    }
    @Override public void reviveCaps() {
        super.reviveCaps();
        items = LazyOptional.of(() -> battery);
        createInputCapabilities();
    }
}
