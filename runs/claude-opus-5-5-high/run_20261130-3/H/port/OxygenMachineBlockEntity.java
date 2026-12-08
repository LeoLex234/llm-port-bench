package dev.galacticraftlegacy.galacticraft.common.blockentity;

import dev.galacticraftlegacy.galacticraft.api.energy.EnergyCapabilityHelper;
import dev.galacticraftlegacy.galacticraft.api.energy.EnergyConnection;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyStorage;
import dev.galacticraftlegacy.galacticraft.api.fluid.GCFluidTank;
import dev.galacticraftlegacy.galacticraft.common.block.OxygenMachineBlock;
import dev.galacticraftlegacy.galacticraft.common.inventory.FixedInventoryNbt;
import dev.galacticraftlegacy.galacticraft.common.item.OxygenTankItem;
import dev.galacticraftlegacy.galacticraft.common.menu.OxygenMachineMenu;
import dev.galacticraftlegacy.galacticraft.common.oxygen.OxygenMachineKind;
import dev.galacticraftlegacy.galacticraft.common.oxygen.OxygenSealerSchedule;
import dev.galacticraftlegacy.galacticraft.migration.LegacyNbtMigration;
import dev.galacticraftlegacy.galacticraft.registry.GCBlockEntities;
import dev.galacticraftlegacy.galacticraft.registry.GCFluids;
import dev.galacticraftlegacy.galacticraft.registry.GCItems;
import dev.galacticraftlegacy.galacticraft.survival.OxygenSealManager;
import dev.galacticraftlegacy.galacticraft.survival.SpaceEnvironmentRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public final class OxygenMachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ENERGY_CAPACITY = 32_000;
    public static final int MAX_ENERGY_RECEIVE = 200;
    public static final double MAX_BUBBLE_RADIUS = 10.0D;
    private final OxygenMachineKind kind;
    private final GCEnergyStorage energy;
    private final GCFluidTank oxygen;
    private final ItemStackHandler inventory;
    private final ItemStackHandler oxygenSupplyInventory;
    private ListTag overflowInventory = new ListTag();
    private LazyOptional<IEnergyStorage> unsidedEnergy;
    private LazyOptional<IFluidHandler> unsidedFluid;
    private LazyOptional<net.minecraftforge.items.IItemHandler> itemCapability;
    private final Map<Direction, LazyOptional<IEnergyStorage>> sidedEnergy = new EnumMap<>(Direction.class);
    private final Map<Direction, LazyOptional<IFluidHandler>> sidedFluid = new EnumMap<>(Direction.class);
    private int tickCounter;
    private boolean tankUsedEnergyLastTick;
    private int cachedLeaves;
    private boolean collectorProducedLastTick;
    private boolean active;
    private boolean sealed;
    private boolean scanBounded = true;
    private int scanVisited;
    private int stopSealThreadCooldown = 126;
    private int threadCooldownTotal;
    private double bubbleRadius;
    /** TileEntityOxygenDistributor.shouldRenderBubble ("bubbleVisible"), toggled from the distributor panel. */
    private boolean bubbleVisible = true;
    /** Loaded client distributors drawn by the BubbleRenderer port (TickHandlerClient collected these in 4.0.7). */
    public static final java.util.Set<OxygenMachineBlockEntity> CLIENT_DISTRIBUTORS =
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> oxygen.getFluidAmount();
                case 1 -> oxygen.getCapacity();
                case 2 -> energy.getEnergyStored();
                case 3 -> energy.getMaxEnergyStored();
                case 4 -> active ? 1 : 0;
                case 5 -> sealed ? 1 : 0;
                case 6 -> (int)Math.round(bubbleRadius * 10.0D);
                case 7 -> thermalControlEnabled() ? 1 : 0;
                case 8 -> stopSealThreadCooldown & 0xFFFF;
                case 9 -> stopSealThreadCooldown >>> 16;
                case 10 -> threadCooldownTotal & 0xFFFF;
                case 11 -> threadCooldownTotal >>> 16;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return OxygenMachineMenu.DATA_COUNT; }
    };

    private OxygenMachineBlockEntity(BlockEntityType<?> type, OxygenMachineKind kind, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.kind = kind;
        // 1.12.2 EnergyStorageTile.java:16, TileEntityOxygenSealer.java:56-58,133-137.
        this.energy = new GCEnergyStorage(dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion.galacticToFe(kind == OxygenMachineKind.SEALER ? 32000 : 16000),
            (int)Math.floor(2.5D * (kind == OxygenMachineKind.SEALER ? 20 : kind == OxygenMachineKind.COMPRESSOR ? 15 : 10)
                / dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion.configuredGjPerFe()), 0, 0) {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                if (kind == OxygenMachineKind.SEALER) {
                    boolean controller = inventory != null && inventory.getStackInSlot(1).is(GCItems.AMBIENT_THERMAL_CONTROLLER.get());
                    int limit = (int)Math.floor(2.5D * (controller ? 20 : 5)
                        / dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion.configuredGjPerFe());
                    amount = Math.min(amount, limit);
                }
                return super.receiveEnergy(amount, simulate);
            }
            @Override protected void onEnergyChanged() { changed(false); }
        };
        this.oxygen = new GCFluidTank(kind.oxygenCapacity(), this::isOxygen, () -> changed(false));
        this.inventory = new ItemStackHandler(kind.slots()) {
            @Override protected void onContentsChanged(int slot) {
                changed(false);
                if (kind == OxygenMachineKind.SEALER && slot == 1 && level instanceof ServerLevel server)
                    OxygenSealManager.get(server).setThermalControl(worldPosition, false);
            }
            @Override public boolean isItemValid(int slot, ItemStack stack) {
                if (kind == OxygenMachineKind.SEALER && slot == 1)
                    return stack.is(GCItems.AMBIENT_THERMAL_CONTROLLER.get());
                return slot == 0 && (kind == OxygenMachineKind.COMPRESSOR || kind == OxygenMachineKind.DECOMPRESSOR)
                    ? stack.getItem() instanceof OxygenTankItem
                    : stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
            }
        };
        // ContainerOxygen{Compressor,Distributor,Sealer} have a distinct supply slot. Keep the existing saved slot range.
        this.oxygenSupplyInventory = new ItemStackHandler(kind.hasOxygenSupplySlot() ? 1 : 0) {
            @Override protected void onContentsChanged(int slot) { changed(false); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return stack.is(GCItems.INFINITE_OXYGEN.get()); }
        };
        createCapabilities();
    }

    private void createCapabilities() {
        unsidedEnergy = LazyOptional.of(() -> energy);
        unsidedFluid = LazyOptional.of(() -> oxygen);
        itemCapability = LazyOptional.of(() -> kind.hasOxygenSupplySlot() ? new CombinedInvWrapper(inventory, oxygenSupplyInventory) : inventory);
        createSidedCapabilities();
    }

    private void createSidedCapabilities() {
        sidedEnergy.clear();
        sidedFluid.clear();
        IEnergyStorage input = EnergyCapabilityHelper.forConnection(energy, EnergyConnection.INPUT);
        IEnergyStorage closed = EnergyCapabilityHelper.forConnection(energy, EnergyConnection.NONE);
        for (Direction direction : Direction.values()) {
            sidedEnergy.put(direction, LazyOptional.of(() -> new SidedEnergyHandler(direction, input, closed)));
            sidedFluid.put(direction, LazyOptional.of(() -> new SidedOxygenHandler(direction)));
        }
    }

    @Override public void setBlockState(BlockState state) {
        boolean rotated = state.getValue(OxygenMachineBlock.FACING) != getBlockState().getValue(OxygenMachineBlock.FACING);
        super.setBlockState(state);
        if (rotated) {
            // Neighbours that cached a side must re-query it after the input/output faces move.
            sidedEnergy.values().forEach(LazyOptional::invalidate);
            sidedFluid.values().forEach(LazyOptional::invalidate);
            createSidedCapabilities();
        }
    }

    public static OxygenMachineBlockEntity create(OxygenMachineKind kind, BlockPos pos, BlockState state) {
        return new OxygenMachineBlockEntity(type(kind), kind, pos, state);
    }

    public static BlockEntityType<OxygenMachineBlockEntity> type(OxygenMachineKind kind) {
        return GCBlockEntities.oxygenMachineType(kind).get();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OxygenMachineBlockEntity machine) {
        machine.tickServer((ServerLevel) level);
    }

    public OxygenMachineKind kind() { return kind; }
    public GCEnergyStorage energyStorage() { return energy; }
    public GCFluidTank oxygenTank() { return oxygen; }
    public ItemStackHandler inventory() { return inventory; }
    public ItemStackHandler oxygenSupplyInventory() { return oxygenSupplyInventory; }
    public boolean active() { return active; }
    public boolean sealed() { return sealed; }
    public boolean scanBounded() { return scanBounded; }
    public int scanVisited() { return scanVisited; }
    public int sealCheckCooldown() { return stopSealThreadCooldown; }
    public int sealCheckCooldownTotal() { return threadCooldownTotal; }
    public double bubbleRadius() { return bubbleRadius; }
    public boolean bubbleVisible() { return bubbleVisible; }

    public void setBubbleVisible(net.minecraft.server.level.ServerPlayer player, boolean visible) {
        if (kind != OxygenMachineKind.DISTRIBUTOR || !(player.containerMenu instanceof OxygenMachineMenu menu)
            || menu.machine() != this || player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D,
                worldPosition.getZ() + 0.5D) > 64.0D) return;
        bubbleVisible = visible;
        changed(true);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (kind == OxygenMachineKind.SEALER && level instanceof ServerLevel server) {
            stopSealThreadCooldown = 126 + OxygenSealerSchedule.countEntities(server);
            threadCooldownTotal = 0;
        }
        if (level != null && level.isClientSide && kind == OxygenMachineKind.DISTRIBUTOR) CLIENT_DISTRIBUTORS.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        CLIENT_DISTRIBUTORS.remove(this);
        if (kind == OxygenMachineKind.SEALER && level instanceof ServerLevel server)
            OxygenSealManager.get(server).setSealerPowered(worldPosition, false);
    }
    public boolean thermalControlEnabled() {
        return kind == OxygenMachineKind.SEALER && active && sealed
            && inventory.getStackInSlot(1).is(GCItems.AMBIENT_THERMAL_CONTROLLER.get());
    }

    private void tickServer(ServerLevel level) {
        tickCounter++;
        dischargeBattery();
        fillFromOxygenSupply();
        boolean wasActive = active;
        double radiusBefore = bubbleRadius;
        active = switch (kind) {
            case COLLECTOR -> tickCollector(level);
            case COMPRESSOR -> tickCompressor(tickTankMachineEnergy());
            case DECOMPRESSOR -> tickDecompressor(tickTankMachineEnergy());
            case DISTRIBUTOR -> tickDistributor(level);
            case SEALER -> tickSealer(level);
        };
        tankUsedEnergyLastTick = active;
        if (kind != OxygenMachineKind.DISTRIBUTOR) OxygenSealManager.get(level).removeBubble(worldPosition);
        if(kind==OxygenMachineKind.COLLECTOR || kind==OxygenMachineKind.DECOMPRESSOR)exportOxygen();
        if (wasActive != active) updateLit();
        // The shrinking bubble must reach clients too, not only while the distributor runs.
        if (active || wasActive != active || radiusBefore != bubbleRadius) changed(true);
    }

    // 1.12.2 TileEntityOxygenCompressor.java:30-37, TileEntityOxygenDistributor.java:170-177 and TileEntityOxygenSealer.java:121-128.
    private void fillFromOxygenSupply() {
        if (!kind.hasOxygenSupplySlot() || !oxygenSupplyInventory.getStackInSlot(0).is(GCItems.INFINITE_OXYGEN.get())) return;
        int offered = kind == OxygenMachineKind.SEALER ? 30 : kind.oxygenPerTick() * 5 / 2;
        oxygen.fill(new FluidStack(oxygenFluid(), offered), IFluidHandler.FluidAction.EXECUTE);
    }

    private void exportOxygen() {
        if(oxygen.isEmpty())return;var next=worldPosition.relative(oxygenSide());if(!level.hasChunkAt(next))return;
        var entity=level.getBlockEntity(next);if(!(entity instanceof FluidPipeBlockEntity))return;
        entity.getCapability(ForgeCapabilities.FLUID_HANDLER,oxygenSide().getOpposite()).ifPresent(handler->{
            var offered=oxygen.drain(kind.oxygenPerTick(),IFluidHandler.FluidAction.SIMULATE);int accepted=handler.fill(offered,IFluidHandler.FluidAction.SIMULATE);
            if(accepted>0){offered.setAmount(accepted);int inserted=handler.fill(offered,IFluidHandler.FluidAction.EXECUTE);oxygen.drain(inserted,IFluidHandler.FluidAction.EXECUTE);}
        });
    }
    /** 1.12.2 TileEntityOxygenCollector.OXYGEN_PER_PLANT:27 (0.75, floored after summing). */
    public static final float OXYGEN_PER_PLANT = 0.75F;
    /** 1.12.2 TileEntityOxygenCollector.java:68-71: with atmospheric oxygen present each hit adds 93. */
    public static final int ATMOSPHERE_YIELD = 93;
    private RandomSource collectorRandom;

    /** Test hook: makes the collector's one-in-ten production roll reproducible. */
    public void setCollectorRandom(RandomSource random) { collectorRandom = random; }

    /** Oxygen added by one tick: 1.12.2 TileEntityOxygenCollector.java:60-112 rolls nextInt(10)==0 first. */
    public static int collectorYield(RandomSource random, boolean atmosphericOxygen, int plants) {
        if (random.nextInt(10) != 0) return 0;
        return collectorHitYield(atmosphericOxygen, plants);
    }

    /** Amount produced on a successful roll: 93, or floor(0.75 x plants) without atmospheric oxygen. */
    public static int collectorHitYield(boolean atmosphericOxygen, int plants) {
        return atmosphericOxygen ? ATMOSPHERE_YIELD : (int) Math.floor(plants * OXYGEN_PER_PLANT);
    }

    private boolean tickCollector(ServerLevel level) {
        if (tickCounter % 20 == 1) cachedLeaves = countPlants(level);
        // 1.12.2 uses isGasPresent(OXYGEN) (any oxygen), not breathability.
        boolean atmosphere = SpaceEnvironmentRegistry.get(level).atmosphericOxygen();
        // 1.12.2 TileEntityOxygenCollector.java:48-51,132-133 and TileBaseElectricBlock.java:65-75:
        // the base charges for the previous tick before the collector updates its flag.
        boolean useEnergy = oxygen.getFluidAmount() > 0 && collectorProducedLastTick;
        boolean powered = LegacyMachineEnergy.tick(energy, tickCounter - 1, kind.energyPerTick(), true, useEnergy);
        collectorProducedLastTick = oxygen.getFluidAmount() < oxygen.getCapacity();
        // TileEntityOxygenCollector.java:60-71: the one-in-ten roll happens every tick; only a powered hit fills.
        if (collectorRandom == null) collectorRandom = level.getRandom();
        int produced = collectorYield(collectorRandom, atmosphere, cachedLeaves);
        if (!powered) return false;
        if (produced > 0) oxygen.fill(new FluidStack(oxygenFluid(), produced), IFluidHandler.FluidAction.EXECUTE);
        return collectorHitYield(atmosphere, cachedLeaves) > 0 && collectorProducedLastTick;
    }

    // 1.12.2 TileEntityOxygenCompressor.java:40-49,111-112 and
    // TileEntityOxygenDecompressor.java:28-40,102-103 use the previous transfer for the base debit.
    private boolean tickTankMachineEnergy() {
        return LegacyMachineEnergy.tick(energy, tickCounter - 1, kind.energyPerTick(),
            !level.hasNeighborSignal(worldPosition), tankUsedEnergyLastTick);
    }

    private boolean tickCompressor(boolean powered) {
        if (!powered) return false;
        ItemStack tankStack = inventory.getStackInSlot(0);
        if (!(tankStack.getItem() instanceof OxygenTankItem tank) || oxygen.getFluidAmount() < kind.oxygenPerTick()) return false;
        int fillable = Math.min(kind.oxygenPerTick(), tank.capacity() - tank.oxygen(tankStack));
        if (fillable <= 0) return false;
        int accepted = tank.fill(tankStack, fillable);
        oxygen.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        inventory.setStackInSlot(0, tankStack);
        return true;
    }

    private boolean tickDecompressor(boolean powered) {
        if (!powered) return false;
        ItemStack tankStack = inventory.getStackInSlot(0);
        if (!(tankStack.getItem() instanceof OxygenTankItem tank)) return false;
        int offered = Math.min(kind.oxygenPerTick(), tank.oxygen(tankStack));
        if (offered <= 0 || oxygen.fill(new FluidStack(oxygenFluid(), offered), IFluidHandler.FluidAction.SIMULATE) != offered) return false;
        int drained = tank.drain(tankStack, offered);
        oxygen.fill(new FluidStack(oxygenFluid(), drained), IFluidHandler.FluidAction.EXECUTE);
        inventory.setStackInSlot(0, tankStack);
        return drained > 0;
    }

    private boolean tickDistributor(ServerLevel level) {
        // 4.0.7 TileEntityOxygenDistributor.update: resources are used by the base tile before growth/active checks.
        // TileBaseElectricBlock.hasEnoughEnergyToRun uses energy > maxExtract, independently of shouldUseEnergy.
        boolean powered = LegacyMachineEnergy.tick(energy, tickCounter - 1, kind.energyPerTick(),
            !level.hasNeighborSignal(worldPosition), oxygen.getFluidAmount() > kind.oxygenPerTick());
        if (powered) {
            oxygen.drain(kind.oxygenPerTick(), IFluidHandler.FluidAction.EXECUTE);
        }
        boolean hasOxygen = oxygen.getFluidAmount() > kind.oxygenPerTick();
        boolean growing = powered && energy.getEnergyStored() > 0 && hasOxygen;
        // Keep the original float steps, including the first >= 1 threshold on tick 101.
        bubbleRadius = Math.min(MAX_BUBBLE_RADIUS, Math.max(0.0F,
            (float)bubbleRadius + (growing ? 0.01F : -0.1F)));
        boolean bubbleActive = bubbleRadius >= 1.0D && powered && hasOxygen;
        OxygenSealManager.get(level).updateBubble(worldPosition, bubbleActive, bubbleRadius);
        return bubbleActive;
    }

    private boolean tickSealer(ServerLevel level) {
        OxygenSealerSchedule.countTick(level);
        boolean cooling = stopSealThreadCooldown > 0;
        if (cooling) stopSealThreadCooldown--;
        boolean controller = inventory.getStackInSlot(1).is(GCItems.AMBIENT_THERMAL_CONTROLLER.get());
        int energyCost = dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion.galacticToFe(controller ? 20 : 5);
        int requested = sealed ? 2 : kind.oxygenPerTick();
        // 1.12.2 TileEntityOxygenSealer.java:55,141-145,237-238.
        boolean hasEnergy = LegacyMachineEnergy.tick(energy, tickCounter - 1, energyCost, true,
            oxygen.getFluidAmount() > requested);
        boolean powered = hasEnergy && oxygen.getFluidAmount() >= requested;
        OxygenSealManager manager = OxygenSealManager.get(level);
        // 1.12.2 getFindSealChecks:96-107: only a sealer with oxygen and power lends its checks to the room.
        manager.setSealerPowered(worldPosition, powered);
        // Only one sealer starts a room check per server tick, as in the original global gate.
        if (!cooling && (!(powered || sealed) || OxygenSealerSchedule.tryCheck(level))) {
            threadCooldownTotal = stopSealThreadCooldown = 75 + OxygenSealerSchedule.countEntities(level);
            OxygenSealManager.RoomResult room = manager.updateSealer(level, worldPosition, powered);
            sealed = room.sealed();
            scanBounded = room.bounded();
            scanVisited = room.visitedNodes();
        }
        if (!powered) {
            manager.removeSealer(worldPosition);
            sealed = false;
            return false;
        }
        requested = sealed ? 2 : kind.oxygenPerTick();
        if (oxygen.getFluidAmount() < requested) {
            manager.removeSealer(worldPosition);
            sealed = false;
            return false;
        }
        oxygen.drain(requested, IFluidHandler.FluidAction.EXECUTE);
        manager.setThermalControl(worldPosition, controller);
        return true;
    }

    /** Plants (leaves and crops) within the collector's 11x11x11 scan, for tests and diagnostics. */
    public int nearbyPlantCount() { return level instanceof ServerLevel server ? countPlants(server) : 0; }

    /** 1.12.2 TileEntityOxygenCollector.java:76-100: leaves and crop plants within 5 blocks count. */
    private int countPlants(ServerLevel level) {
        int count = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = Math.max(level.getMinBuildHeight(), worldPosition.getY() - 5);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, worldPosition.getY() + 5);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = minY; y <= maxY; y++) {
            cursor.set(worldPosition.getX() + x, y, worldPosition.getZ() + z);
            if (!level.hasChunkAt(cursor)) continue;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof LeavesBlock
                || state.getBlock() instanceof net.minecraft.world.level.block.CropBlock
                || (state.getBlock() instanceof net.minecraftforge.common.IPlantable plantable
                    && plantable.getPlantType(level, cursor) == net.minecraftforge.common.PlantType.CROP)) count++;
        }
        return count;
    }

    private void dischargeBattery() {
        // Preserve slot zero from existing one-slot sealer saves; slot one is the new controller.
        int slot = kind == OxygenMachineKind.SEALER ? 0 : kind.slots() - 1;
        if ((kind == OxygenMachineKind.COMPRESSOR || kind == OxygenMachineKind.DECOMPRESSOR) && slot == 0) return;
        ItemStack stack = inventory.getStackInSlot(slot);
        stack.getCapability(ForgeCapabilities.ENERGY).ifPresent(itemEnergy -> {
            int request = energy.receiveEnergy(MAX_ENERGY_RECEIVE, true);
            int extracted = itemEnergy.extractEnergy(request, false);
            energy.receiveEnergy(extracted, false);
        });
    }

    // TileEntityOxygenCollector:143-145, TileEntityOxygenDistributor:301-303 and TileEntityOxygenSealer:248-250
    // return FACING.rotateY(); TileEntityOxygenCompressor:118-125 and TileEntityOxygenDecompressor:109-116
    // return byIndex(), whose byIndex() is already FACING.rotateY().
    private Direction energyInputSide() {
        return getBlockState().getValue(OxygenMachineBlock.FACING).getClockWise();
    }

    private Direction oxygenSide() {
        return energyInputSide().getOpposite();
    }

    private boolean canFill(Direction side) {
        return side == oxygenSide() && switch (kind) {
            case COMPRESSOR, DISTRIBUTOR, SEALER -> true;
            default -> false;
        };
    }

    private boolean canDrain(Direction side) {
        return side == oxygenSide() && switch (kind) {
            case COLLECTOR, DECOMPRESSOR -> true;
            default -> false;
        };
    }

    private boolean isOxygen(FluidStack stack) { return stack.getFluid() == oxygenFluid(); }
    private Fluid oxygenFluid() { return GCFluids.CORE.get("oxygen").source().get(); }

    private void updateLit() {
        if (level == null) return;
        BlockState state = getBlockState();
        if (state.hasProperty(OxygenMachineBlock.LIT) && state.getValue(OxygenMachineBlock.LIT) != active) {
            level.setBlock(worldPosition, state.setValue(OxygenMachineBlock.LIT, active), 3);
        }
    }

    private void changed(boolean sync) {
        setChanged();
        if (sync && level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public void dropInventory() {
        if (level == null) return;
        for (int slot = 0; slot < inventory.getSlots(); slot++) dropStack(inventory.getStackInSlot(slot));
        if (kind.hasOxygenSupplySlot()) dropStack(oxygenSupplyInventory.getStackInSlot(0));
    }

    private void dropStack(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D, stack);
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY) return (side == null ? unsidedEnergy : sidedEnergy.get(side)).cast();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return (side == null ? unsidedFluid : sidedFluid.get(side)).cast();
        if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        unsidedEnergy.invalidate(); unsidedFluid.invalidate(); itemCapability.invalidate();
        sidedEnergy.values().forEach(LazyOptional::invalidate);
        sidedFluid.values().forEach(LazyOptional::invalidate);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        createCapabilities();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        energy.saveToTag(tag);
        CompoundTag oxygenTag = new CompoundTag(); oxygen.saveToTag(oxygenTag); tag.put("Oxygen", oxygenTag);
        tag.put("Inventory", FixedInventoryNbt.save(inventory, overflowInventory));
        if (kind.hasOxygenSupplySlot() && !oxygenSupplyInventory.getStackInSlot(0).isEmpty()) {
            tag.put("OxygenSupply", oxygenSupplyInventory.getStackInSlot(0).save(new CompoundTag()));
        }
        tag.putBoolean("Active", active); tag.putBoolean("Sealed", sealed);
        tag.putBoolean("ScanBounded", scanBounded); tag.putInt("ScanVisited", scanVisited);
        tag.putDouble("BubbleRadius", bubbleRadius);
        tag.putBoolean("bubbleVisible", bubbleVisible);
    }

    @Override public void load(CompoundTag tag) {
        tickCounter = 0;
        tankUsedEnergyLastTick = false;
        collectorProducedLastTick = false;
        LegacyNbtMigration.migrateOxygenMachine(tag, energy.getMaxEnergyStored(), kind.oxygenCapacity());
        super.load(tag);
        energy.loadFromTag(tag);
        oxygen.loadFromTag(tag.getCompound("Oxygen"));
        overflowInventory = FixedInventoryNbt.load(inventory, tag.getCompound("Inventory"));
        if (kind.hasOxygenSupplySlot()) {
            ItemStack supply = ItemStack.of(tag.getCompound("OxygenSupply"));
            oxygenSupplyInventory.setStackInSlot(0, supply.is(GCItems.INFINITE_OXYGEN.get()) ? supply.copyWithCount(1) : ItemStack.EMPTY);
        }
        active = tag.getBoolean("Active"); sealed = tag.getBoolean("Sealed");
        if (kind == OxygenMachineKind.SEALER && (level == null || !level.isClientSide)) {
            // Room ownership and the original thread countdown are runtime state, rebuilt after load.
            active = false;
            sealed = false;
            stopSealThreadCooldown = 126;
            threadCooldownTotal = 0;
        }
        scanBounded = !tag.contains("ScanBounded") || tag.getBoolean("ScanBounded");
        scanVisited = Math.max(0, tag.getInt("ScanVisited"));
        bubbleRadius = Math.max(0.0D, Math.min(MAX_BUBBLE_RADIUS, tag.getDouble("BubbleRadius")));
        bubbleVisible = !tag.contains("bubbleVisible") || tag.getBoolean("bubbleVisible");
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) load(packet.getTag());
    }

    @Override public Component getDisplayName() {
        return Component.translatable("block.galacticraftcore." + kind.id());
    }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OxygenMachineMenu(id, inventory, this, data);
    }

    /** Resolves the side against the current facing on every call, like SidedOxygenHandler. */
    private final class SidedEnergyHandler implements IEnergyStorage {
        private final Direction side;
        private final IEnergyStorage input;
        private final IEnergyStorage closed;
        private SidedEnergyHandler(Direction side, IEnergyStorage input, IEnergyStorage closed) {
            this.side = side; this.input = input; this.closed = closed;
        }
        private IEnergyStorage view() { return side == energyInputSide() ? input : closed; }
        @Override public int receiveEnergy(int maxReceive, boolean simulate) { return view().receiveEnergy(maxReceive, simulate); }
        @Override public int extractEnergy(int maxExtract, boolean simulate) { return view().extractEnergy(maxExtract, simulate); }
        @Override public int getEnergyStored() { return view().getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return view().getMaxEnergyStored(); }
        @Override public boolean canExtract() { return view().canExtract(); }
        @Override public boolean canReceive() { return view().canReceive(); }
    }

    private final class SidedOxygenHandler implements IFluidHandler {
        private final Direction side;
        private SidedOxygenHandler(Direction side) { this.side = side; }
        @Override public int getTanks() { return 1; }
        @Override public @NotNull FluidStack getFluidInTank(int tank) { return oxygen.getFluid(); }
        @Override public int getTankCapacity(int tank) { return oxygen.getCapacity(); }
        @Override public boolean isFluidValid(int tank, @NotNull FluidStack stack) { return canFill(side) && isOxygen(stack); }
        @Override public int fill(FluidStack resource, FluidAction action) {
            return canFill(side) && isOxygen(resource) ? oxygen.fill(resource, action) : 0;
        }
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            return canDrain(side) && isOxygen(resource) ? oxygen.drain(resource, action) : FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return canDrain(side) ? oxygen.drain(maxDrain, action) : FluidStack.EMPTY;
        }
    }
}
