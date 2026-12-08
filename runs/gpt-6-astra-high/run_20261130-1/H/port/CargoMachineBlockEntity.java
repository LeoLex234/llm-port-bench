package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyStorage;
import dev.galacticraftlegacy.galacticraft.api.entity.ICargoEntity;
import dev.galacticraftlegacy.galacticraft.common.block.CargoMachineBlock;
import dev.galacticraftlegacy.galacticraft.common.item.AtomicBatteryItem;
import dev.galacticraftlegacy.galacticraft.common.item.BatteryItem;
import dev.galacticraftlegacy.galacticraft.common.item.InfiniteBatteryItem;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** Legacy cargo machines use one battery slot and fourteen item slots. */
public final class CargoMachineBlockEntity extends BlockEntity {
    public static final int SLOT_COUNT = 15;
    public static final int DATA_COUNT = 5;

    public enum Status { NO_TARGET, NO_ITEMS, NO_INVENTORY, FULL, EMPTY, REDSTONE, READY, NO_POWER, LOW_POWER, ACTIVE }

    private final boolean unloader;
    private final GCEnergyStorage energy = new GCEnergyStorage(
        GCEnergyConversion.galacticToFe(16_000), (int) (112.5D / GCEnergyConversion.configuredGjPerFe()), 0, 0) {
        @Override protected void onEnergyChanged() { setChanged(); }
    };
    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return slot != 0 || stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        }
    };
    private LazyOptional<IItemHandler> automation = LazyOptional.of(Automation::new);
    private LazyOptional<GCEnergyStorage> power = LazyOptional.of(() -> energy);
    private final Map<Direction, LazyOptional<IEnergyStorage>> sidedPower = new EnumMap<>(Direction.class);
    private @Nullable BlockPos targetPos;
    private int ticks;
    private int poweredTier = 1;
    private int disableCooldown;
    private boolean disabled;
    private Status status = Status.NO_TARGET;

    public CargoMachineBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntities.CARGO_MACHINE.get(), pos, state);
        unloader = ((CargoMachineBlock) state.getBlock()).unloader();
    }

    public boolean unloader() { return unloader; }
    public GCEnergyStorage energyStorage() { return energy; }
    public ItemStackHandler items() { return items; }
    public void setPoweredTier(int tier) { poweredTier = tier; }

    public final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> energy.getEnergyStored() & 0xFFFF;
                case 1 -> energy.getEnergyStored() >>> 16;
                case 2 -> status.ordinal();
                case 3 -> disabled ? 1 : 0;
                case 4 -> disableCooldown;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public boolean toggleDisabled() {
        if (disableCooldown > 0) return false;
        disabled = !disabled;
        disableCooldown = 10;
        setChanged();
        return true;
    }

    public void serverTick() {
        if (level == null) return;
        // TileBaseElectricBlock:55-87 debits every enabled tick, even with no cargo or target.
        ItemStack batteryStack = items.getStackInSlot(0);
        batteryStack.getCapability(ForgeCapabilities.ENERGY).ifPresent(battery -> {
            int available = energy.receiveEnergy(Integer.MAX_VALUE, true);
            if (available <= 0) return;
            if (batteryStack.getItem() instanceof InfiniteBatteryItem) setPoweredTier(3);
            else if (batteryStack.getItem() instanceof AtomicBatteryItem) setPoweredTier(2);
            else if (batteryStack.getItem() instanceof BatteryItem) setPoweredTier(1);
            energy.receiveEnergy(battery.extractEnergy(available, false), false);
        });
        boolean redstone = level.hasNeighborSignal(worldPosition);
        int operatingCost = GCEnergyConversion.galacticToFe(45);
        boolean powered = LegacyMachineEnergy.tick(energy, ticks, operatingCost, !redstone, !disabled);
        if (disableCooldown > 0) disableCooldown--;
        if (ticks++ % 100 == 0) findTarget();
        boolean transfer = powered && !disabled && ticks % (poweredTier > 1 ? 9 : 15) == 0;
        if (targetPos == null || !level.isLoaded(targetPos)
            || !(level.getBlockEntity(targetPos) instanceof ICargoEntity target)) {
            status = Status.NO_TARGET;
            return;
        }
        Status operation = unloader ? unload(target, transfer) : load(target, transfer);
        status = operation == Status.ACTIVE ? powerStatus(redstone, operatingCost) : operation;
    }

    private Status powerStatus(boolean redstone, int operatingCost) {
        // TileBaseElectricBlock:169-180 displays current energy after the debit, separately from the transfer gate.
        if (redstone) return Status.REDSTONE;
        int stored = energy.getEnergyStored();
        if (stored == 0) return Status.NO_POWER;
        if (disabled) return Status.READY;
        return stored < operatingCost ? Status.LOW_POWER : Status.ACTIVE;
    }

    private void findTarget() {
        targetPos = null;
        for (Direction direction : Direction.values()) {
            BlockPos pos = worldPosition.relative(direction);
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof LandingPadBlockEntity part && part.controller() != null) {
                targetPos = pos;
                return;
            }
        }
    }

    private Status load(ICargoEntity target, boolean transfer) {
        for (int slot = 1; slot < SLOT_COUNT; slot++) {
            ItemStack item = items.extractItem(slot, 1, true);
            if (item.isEmpty()) continue;
            return switch (target.addCargoItem(item, true)) {
                case SUCCESS -> {
                    if (transfer && target.addCargoItem(item, false) == ICargoEntity.Status.SUCCESS)
                        items.extractItem(slot, 1, false);
                    yield Status.ACTIVE;
                }
                case FULL -> Status.FULL;
                case NO_INVENTORY -> Status.NO_INVENTORY;
                default -> Status.NO_TARGET;
            };
        }
        return Status.NO_ITEMS;
    }

    private Status unload(ICargoEntity target, boolean transfer) {
        ICargoEntity.Removal offer = target.removeCargoItem(true);
        if (offer.stack().isEmpty()) {
            return switch (offer.status()) {
                case NO_TARGET -> Status.NO_TARGET;
                case NO_INVENTORY -> Status.NO_INVENTORY;
                default -> Status.EMPTY;
            };
        }
        int emptySlot = -1;
        for (int slot = 1; slot < SLOT_COUNT; slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                if (emptySlot < 0) emptySlot = slot;
            } else if (items.insertItem(slot, offer.stack(), true).isEmpty()) {
                emptySlot = slot;
                break;
            }
        }
        if (emptySlot >= 0 && transfer) items.insertItem(emptySlot, target.removeCargoItem(false).stack(), false);
        return Status.ACTIVE;
    }

    private Direction electricSide() {
        // TileEntityCargoLoader:232-233; TileEntityCargoUnloader:189-190.
        return getBlockState().getValue(CargoMachineBlock.FACING).getClockWise();
    }

    @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) {
            if (side == null) return power.cast();
            if (side != electricSide()) return LazyOptional.empty();
            return sidedPower.computeIfAbsent(side, direction -> LazyOptional.of(() -> new SidedEnergyStorage(direction))).cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER && (side == null || side != electricSide())) return automation.cast();
        return super.getCapability(capability, side);
    }

    @Override public void setBlockState(BlockState state) {
        boolean rotated = state.getValue(CargoMachineBlock.FACING) != getBlockState().getValue(CargoMachineBlock.FACING);
        super.setBlockState(state);
        if (rotated) {
            automation.invalidate();
            power.invalidate();
            sidedPower.values().forEach(LazyOptional::invalidate);
            sidedPower.clear();
            automation = LazyOptional.of(Automation::new);
            power = LazyOptional.of(() -> energy);
        }
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        automation.invalidate();
        power.invalidate();
        sidedPower.values().forEach(LazyOptional::invalidate);
        sidedPower.clear();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        sidedPower.values().forEach(LazyOptional::invalidate);
        sidedPower.clear();
        automation = LazyOptional.of(Automation::new);
        power = LazyOptional.of(() -> energy);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putBoolean("isDisabled", disabled);
        energy.saveToTag(tag);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        disabled = tag.getBoolean("isDisabled");
        energy.loadFromTag(tag);
    }

    // Recheck the world side even when a caller retains the resolved handler across rotation.
    private final class SidedEnergyStorage implements IEnergyStorage {
        private final Direction side;
        private SidedEnergyStorage(Direction side) { this.side = side; }
        @Override public int receiveEnergy(int amount, boolean simulate) {
            return canReceive() ? energy.receiveEnergy(amount, simulate) : 0;
        }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return energy.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return side == electricSide() && energy.canReceive(); }
    }

    private final class Automation implements IItemHandler {
        private int localSlot(int slot) { return unloader ? slot + 1 : slot; }
        @Override public int getSlots() { return unloader ? SLOT_COUNT - 1 : SLOT_COUNT; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(localSlot(slot)); }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(localSlot(slot)); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return !unloader && items.isItemValid(slot, stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return unloader ? stack : items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return unloader ? items.extractItem(localSlot(slot), amount, simulate) : ItemStack.EMPTY;
        }
    }
}
