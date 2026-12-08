package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.GalacticraftLegacy;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergyConnection;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergySideConfig;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion;
import dev.galacticraftlegacy.galacticraft.common.block.LaunchControllerBlock;
import dev.galacticraftlegacy.galacticraft.common.rocket.CoreRocketDestinations;
import dev.galacticraftlegacy.galacticraft.config.GCConfigs;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Server launch scheduling, frequency routing and controller chunk tickets. */
public final class LaunchControllerBlockEntity extends GCEnergyBlockEntity {
    public enum LaunchMode { CARGO_IS_UNLOADED, CARGO_IS_FULL, ROCKET_IS_FUELED, INSTANT,
        TIME_10_SECONDS, TIME_30_SECONDS, TIME_1_MINUTE, REDSTONE_SIGNAL }
    // Original :300-361 considers loaded controllers across every server dimension, including conflicts.
    private static final Map<MinecraftServer, Set<LaunchControllerBlockEntity>> CONTROLLERS = new WeakHashMap<>();
    private int frequency = -1;
    private int destinationFrequency = -1;
    private LaunchMode mode = LaunchMode.CARGO_IS_UNLOADED;
    private String owner = "";
    private boolean disabled;
    private boolean schedulingEnabled;
    private boolean hideDestination = true;
    private boolean padRemovalDisabled = true;
    private boolean enoughEnergy;
    private int disableCooldown;
    private int ticks;
    private final Set<Long> forcedChunks = new HashSet<>();
    public final ItemStackHandler battery = new ItemStackHandler(1) {
        @Override public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private LazyOptional<ItemStackHandler> items = LazyOptional.of(() -> battery);

    public LaunchControllerBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntities.LAUNCH_CONTROLLER.get(), pos, state, GCEnergyConversion.galacticToFe(16000),
            GCEnergyConversion.galacticToFe(25), 0, new EnergySideConfig(EnergyConnection.NONE).set(
                state.getValue(LaunchControllerBlock.FACING).getClockWise(), EnergyConnection.INPUT));
    }

    public int frequency() { return frequency; }
    public int destinationFrequency() { return destinationFrequency; }
    public LaunchMode mode() { return mode; }
    public String owner() { return owner; }
    public boolean disabled() { return disabled; }
    public boolean schedulingEnabled() { return schedulingEnabled; }
    public boolean hideDestination() { return hideDestination; }
    public boolean padRemovalDisabled() { return padRemovalDisabled; }
    public int disableCooldown() { return disableCooldown; }
    public boolean hasEnoughEnergyToRun() { return enoughEnergy; }
    public boolean controlEnabled() { return schedulingEnabled && enoughEnergy && !disabled; }
    public int forcedChunkCount() { return forcedChunks.size(); }
    public void setOwner(String value) { owner = value; setChanged(); }
    public void setFrequency(int value) { frequency = value; registerController(); setChanged(); }
    public void setDestinationFrequency(int value) { destinationFrequency = value; setChanged(); }
    public void setMode(int value) {
        if (value >= 0 && value < LaunchMode.values().length && mode != LaunchMode.values()[value]) {
            mode = LaunchMode.values()[value]; setChanged(); updateDockedRockets();
        }
    }
    public void setSchedulingEnabled(boolean value) {
        if (schedulingEnabled != value) { schedulingEnabled = value; setChanged(); updateDockedRockets(); }
    }

    // TileEntityLaunchController:368-389 pushes mode/scheduling edits to the docked rocket immediately.
    private void updateDockedRockets() {
        for (LandingPadBlockEntity pad : attachedPads()) {
            if (pad.launchControllers().contains(this) && pad.dockedRocket() != null)
                pad.dockedRocket().updateControllerSettings(pad);
        }
    }
    public void setPadRemovalDisabled(boolean value) { padRemovalDisabled = value; setChanged(); }
    public void setDisabled(boolean value) {
        if (disableCooldown != 0) return;
        disabled = value; disableCooldown = 10; setChanged();
    }
    public void setHideDestination(boolean value) {
        if (disableCooldown != 0) return;
        hideDestination = value; disableCooldown = 10; setChanged();
    }

    private Set<LaunchControllerBlockEntity> controllers() {
        if (!(level instanceof ServerLevel server)) return Set.of();
        return CONTROLLERS.computeIfAbsent(server.getServer(), key -> Collections.newSetFromMap(new WeakHashMap<>()));
    }
    private void registerController() { if (level instanceof ServerLevel && !isRemoved()) controllers().add(this); }
    private boolean live() {
        return !isRemoved() && level != null && level.isLoaded(worldPosition) && level.getBlockEntity(worldPosition) == this;
    }
    public boolean frequencyValid() {
        registerController();
        return frequency >= 0 && controllers().stream().noneMatch(other -> other != this && other.live() && other.frequency == frequency);
    }
    public @Nullable LaunchControllerBlockEntity destination() {
        registerController();
        if (destinationFrequency < 0) return null;
        return controllers().stream().filter(other -> other != this && other.live() && other.frequency == destinationFrequency)
            .findFirst().orElse(null);
    }
    public static @Nullable LaunchControllerBlockEntity findFrequency(ServerLevel level, int frequency) {
        if (frequency < 0) return null;
        return CONTROLLERS.getOrDefault(level.getServer(), Set.of()).stream()
            .filter(controller -> controller.live() && controller.frequency == frequency).findFirst().orElse(null);
    }
    public boolean destinationFrequencyValid() { return destination() != null; }
    public boolean validFrequency() { return !disabled && enoughEnergy && frequencyValid() && destinationFrequencyValid(); }

    /** Original EntityAutoRocket:165-175 scans +/-2 on the same Y; proxy pads resolve to their center. */
    public List<LandingPadBlockEntity> attachedPads() {
        List<LandingPadBlockEntity> result = new ArrayList<>();
        if (level == null) return result;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos pos = worldPosition.offset(x, 0, z);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LandingPadBlockEntity pad) {
                LandingPadBlockEntity center = pad.controller();
                if (center != null && !result.contains(center)) result.add(center);
            }
        }
        return result;
    }

    /** Destination preflight only; this does not ignite or transfer a rocket. */
    public @Nullable LandingPadBlockEntity destinationPad(int rocketTier) {
        LaunchControllerBlockEntity target = destination();
        if (!validFrequency() || target == null || !(target.level instanceof ServerLevel server)
            || !allowsDimension(server.dimension(), rocketTier)) return null;
        return target.attachedPads().stream().findFirst().orElse(null);
    }
    public static boolean allowsDimension(net.minecraft.resources.ResourceKey<Level> dimension, int rocketTier) {
        var known = CoreRocketDestinations.all().stream().filter(entry -> entry.dimension().equals(dimension)).findFirst();
        if (known.isPresent()) return rocketTier >= known.get().tier();
        // Vanilla Nether/End remain excluded, as in EntityTieredRocket:250-260 (legacy IDs -1 and 1).
        return !dimension.equals(Level.NETHER) && !dimension.equals(Level.END) && GCConfigs.COMMON.launchControllerAllDims.get();
    }

    /** TileBaseElectricBlock:65-87 actually uses maxExtract=6, not the unused WATTS_PER_TICK=1. */
    public void serverTick() {
        if (!(level instanceof ServerLevel)) return;
        registerController();
        battery.getStackInSlot(0).getCapability(ForgeCapabilities.ENERGY).ifPresent(source -> {
            int amount = source.extractEnergy(Math.min(GCEnergyConversion.galacticToFe(25),
                energyStorage().getMaxEnergyStored() - energyStorage().getEnergyStored()), false);
            energyStorage().setEnergyStored(energyStorage().getEnergyStored() + amount);
        });
        int cost = Math.max(1, GCEnergyConversion.galacticToFe(6));
        enoughEnergy = energyStorage().getEnergyStored() > cost;
        if (enoughEnergy && !disabled) energyStorage().setEnergyStored(energyStorage().getEnergyStored() - cost);
        else if (ticks % 10 == 0) energyStorage().setEnergyStored(energyStorage().getEnergyStored() - GCEnergyConversion.galacticToFe(5));
        if (disableCooldown > 0) disableCooldown--;
        if (ticks++ % 20 == 0) updateChunkLoading();
    }

    public void updateChunkLoading() {
        if (!(level instanceof ServerLevel server)) return;
        Set<Long> desired = new HashSet<>();
        if (GCConfigs.COMMON.launchControllerChunkLoad.get()) {
            desired.add(new ChunkPos(worldPosition).toLong());
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                BlockPos pos = worldPosition.offset(x, 0, z);
                if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof LandingPadBlockEntity) desired.add(new ChunkPos(pos).toLong());
            }
        }
        for (long packed : new HashSet<>(forcedChunks)) if (!desired.contains(packed)) {
            ChunkPos chunk = new ChunkPos(packed);
            ForgeChunkManager.forceChunk(server, GalacticraftLegacy.PLANETS_MOD_ID, worldPosition, chunk.x, chunk.z, false, true);
            forcedChunks.remove(packed); setChanged();
        }
        for (long packed : desired) if (!forcedChunks.contains(packed)) {
            ChunkPos chunk = new ChunkPos(packed);
            if (ForgeChunkManager.forceChunk(server, GalacticraftLegacy.PLANETS_MOD_ID, worldPosition, chunk.x, chunk.z, true, true)) {
                forcedChunks.add(packed); setChanged();
            }
        }
    }
    public void releaseChunkTickets() {
        if (level instanceof ServerLevel server) for (long packed : forcedChunks) {
            ChunkPos chunk = new ChunkPos(packed);
            ForgeChunkManager.forceChunk(server, GalacticraftLegacy.PLANETS_MOD_ID, worldPosition, chunk.x, chunk.z, false, true);
        }
        forcedChunks.clear();
    }
    public static void registerChunkLoading() {
        ForgeChunkManager.setForcedChunkLoadingCallback(GalacticraftLegacy.PLANETS_MOD_ID, (server, tickets) -> {
            for (BlockPos owner : tickets.getBlockTickets().keySet()) {
                if (!GCConfigs.COMMON.launchControllerChunkLoad.get()
                    || !(server.getBlockEntity(owner) instanceof LaunchControllerBlockEntity)) tickets.removeAllTickets(owner);
            }
        });
    }
    @Override public void onLoad() { super.onLoad(); registerController(); }
    @Override public void setRemoved() { if (level instanceof ServerLevel) controllers().remove(this); super.setRemoved(); }
    @Override public void onChunkUnloaded() { if (level instanceof ServerLevel) controllers().remove(this); super.onChunkUnloaded(); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("OwnerName", owner); tag.putInt("LaunchSelection", mode.ordinal());
        tag.putInt("ControllerFrequency", frequency); tag.putInt("TargetFrequency", destinationFrequency);
        tag.putBoolean("LaunchPadRemovalDisabled", padRemovalDisabled);
        tag.putBoolean("LaunchPadSchedulingEnabled", schedulingEnabled); tag.putBoolean("HideTargetDestination", hideDestination);
        tag.putBoolean("Disabled", disabled); tag.put("Battery", battery.serializeNBT());
        tag.putLongArray("ForcedChunks", forcedChunks.stream().mapToLong(Long::longValue).toArray());
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.getString("OwnerName"); setMode(tag.getInt("LaunchSelection"));
        frequency = tag.contains("ControllerFrequency") ? tag.getInt("ControllerFrequency") : -1;
        destinationFrequency = tag.contains("TargetFrequency") ? tag.getInt("TargetFrequency") : -1;
        padRemovalDisabled = !tag.contains("LaunchPadRemovalDisabled") || tag.getBoolean("LaunchPadRemovalDisabled");
        schedulingEnabled = tag.getBoolean("LaunchPadSchedulingEnabled");
        hideDestination = !tag.contains("HideTargetDestination") || tag.getBoolean("HideTargetDestination");
        disabled = tag.getBoolean("Disabled"); battery.deserializeNBT(tag.getCompound("Battery"));
        forcedChunks.clear(); for (long chunk : tag.getLongArray("ForcedChunks")) forcedChunks.add(chunk);
        enoughEnergy = false; disableCooldown = 0;
    }
    @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) return items.cast();
        if (capability == ForgeCapabilities.ENERGY && side != null)
            // TileEntityLaunchController:404-407 getElectricInputDirection() = facing.rotateY() == getClockWise().
            return side == getBlockState().getValue(LaunchControllerBlock.FACING).getClockWise()
                ? super.getCapability(capability, null) : LazyOptional.empty();
        return super.getCapability(capability, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); items.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); items = LazyOptional.of(() -> battery); }
}
