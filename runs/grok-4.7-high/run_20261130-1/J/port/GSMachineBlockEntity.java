package dev.galacticraftlegacy.galaxyspace.common;

import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion;
import dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyStorage;
import dev.galacticraftlegacy.galacticraft.api.fluid.GCFluidTank;
import dev.galacticraftlegacy.galacticraft.config.HardModeSetting;
import dev.galacticraftlegacy.galacticraft.registry.GCItems;
import dev.galacticraftlegacy.galacticraft.survival.OxygenSealManager;
import dev.galacticraftlegacy.galaxyspace.registry.GSBlockEntities;
import dev.galacticraftlegacy.galaxyspace.registry.GSBlocks;
import dev.galacticraftlegacy.galaxyspace.registry.GSItems;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public final class GSMachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int[] NO_SLOTS = {};
    private static final int[] BATTERY = {0};
    private static final int[] COLLECTOR_SLOTS = {0, 1, 2};
    private static final int[] SEPARATOR_SLOTS = {0, 1, 2, 3};
    private static final int[] FARM_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
    private static final int[] SHIELD_SLOTS = {0, 5};
    private final GSMachineKind kind;
    private final NonNullList<ItemStack> inventory;
    private final GCEnergyStorage energy;
    private final FluidTank[] tanks;
    private LazyOptional<IEnergyStorage> energyInput = LazyOptional.of(EnergyInput::new);
    private final Map<Direction, LazyOptional<IFluidHandler>> fluidPorts = new EnumMap<>(Direction.class);
    private final Map<Direction, LazyOptional<SidedInvWrapper>> itemPorts = new EnumMap<>(Direction.class);
    private int progress;
    private int runningRate = -1;
    private long ticks;
    private int disableCooldown;
    private final int[] growth = new int[3];
    private int scanIndex;
    private boolean reverse;
    private boolean disabled;
    private boolean active;
    private boolean showField = true;
    private int gravityRadius = 8;
    private float gravityStrength = 1F;
    private int syncedGravityRange = 8;
    private float bubbleSize;
    /** Client mirror of the hydroponic crops (TileEntityHydroponicFarm.plant/metaplant), one entry per farm module. */
    private final net.minecraft.world.item.Item[] cropItems = new net.minecraft.world.item.Item[3];
    private final int[] cropStages = new int[3];
    private int sentVisual;
    private int clientRange;
    /** Shield and stabiliser bubbles drawn by the client (BubbleRenderer.addBubble). */
    public static final java.util.Set<GSMachineBlockEntity> CLIENT_BUBBLES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Set by the client: TileEntityGasCollector:117-135 oxygen particle burst. */
    public static java.util.function.Consumer<GSMachineBlockEntity> gasCollectorEffect = machine -> { };

    public GSMachineBlockEntity(BlockPos pos, BlockState state) {
        super(GSBlockEntities.MACHINES.get(), pos, state);
        kind = ((GSMachineBlock)state.getBlock()).kind();
        inventory = NonNullList.withSize(kind.slots, ItemStack.EMPTY);
        energy = new GCEnergyStorage(fe(kind.capacity)) {
            @Override protected void onEnergyChanged() { setChanged(); }
        };
        tanks = new FluidTank[kind.tankCount()];
        for (int i = 0; i < tanks.length; i++) {
            tanks[i] = new GCFluidTank(kind.tankCapacity(i), this::validFluid, this::setChanged);
        }
    }

    public GSMachineKind kind() { return kind; }
    public int storedEnergy() { return energy.getEnergyStored(); }
    public int fluidAmount(int index) { return tanks[index].getFluidAmount(); }
    public int progress() { return kind == GSMachineKind.HYDROPONIC_BASE ? growth[0] : progress; }
    public float bubbleSize() { return bubbleSize; }
    public boolean active() { return active; }
    public net.minecraft.world.item.Item cropItem(int module) { return cropItems[module]; }
    public int cropStage(int module) { return cropStages[module]; }
    public boolean disabled() { return disabled; }
    public boolean reverse() { return reverse; }
    public boolean showField() { return showField; }
    public float gravityStrength() { return gravityStrength; }
    public int gravityRadius() { return gravityRadius; }
<<<<<<< m3-logic-2
    public int gravityRange() {
        return level != null && level.isClientSide ? syncedGravityRange : gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get());
    }
||||||| 共同祖先
    public int gravityRange() { return gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get()); }
=======
    public int gravityRange() { return level != null && level.isClientSide ? clientRange : gravityRadius + 2 * upgrades(GSItems.MODULE_EXPANDER.get()); }
>>>>>>> GS 視覺
    public void toggleDisabled() {
        if (disableCooldown == 0) {
            disabled = !disabled;
            disableCooldown = 10;
            setChanged();
        }
    }
    public void toggleReverse() { reverse = !reverse; progress = 0; setChanged(); }
    public void toggleField() { showField = !showField; setChanged(); }
    public void setGravityRadius(int radius) { gravityRadius = net.minecraft.util.Mth.clamp(radius, 0, 16); setChanged(); }
    public void setGravityStrength(float strength) { gravityStrength = net.minecraft.util.Mth.clamp(strength, 0F, 2F); setChanged(); }

    private static int fe(int gj) { return GCEnergyConversion.galacticToFe(gj); }

    @Override public void onLoad() {
        super.onLoad();
        GSMachineFields.track(this);
        if (level != null && level.isClientSide && (kind == GSMachineKind.PLANET_SHIELD || kind == GSMachineKind.RADIATION_STABILISER))
            CLIENT_BUBBLES.add(this);
    }

    @Override public void setRemoved() {
        GSMachineFields.untrack(this);
        CLIENT_BUBBLES.remove(this);
        super.setRemoved();
    }

    @Override public void onChunkUnloaded() {
        GSMachineFields.untrack(this);
        CLIENT_BUBBLES.remove(this);
        super.onChunkUnloaded();
    }

<<<<<<< m3-logic-2
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        if (kind == GSMachineKind.GRAVITATION_MODULE) tag.putInt("GravityRange", gravityRange());
        return tag;
    }

    @Override public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return kind == GSMachineKind.GRAVITATION_MODULE ? ClientboundBlockEntityDataPacket.create(this) : null;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        if (kind == GSMachineKind.GRAVITATION_MODULE && tag.contains("GravityRange")) {
            syncedGravityRange = tag.getInt("GravityRange");
        }
    }

    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

||||||| 共同祖先
=======
    public static void clientTick(Level level, BlockPos pos, BlockState state, GSMachineBlockEntity machine) {
        machine.clientTick();
    }

    private void clientTick() {
        if (kind == GSMachineKind.GRAVITATION_MODULE && showField && active) gravityField();
        else if (kind == GSMachineKind.GAS_COLLECTOR && active && level.getGameTime() % 10 == 0) gasCollectorEffect.accept(this);
    }

    /** TileEntityGravitationModule:188-241: CRIT_MAGIC along the edges of the affected box, every client tick. */
    private void gravityField() {
        int r = gravityRange();
        var random = level.random;
        for (int yy = -4; yy < 16; yy++) {
            for (int i = -r; i <= r + 1; i++) {
                boolean edge = i == -r || i == r + 1 || yy == 15 || yy == -4;
                if (!edge) continue;
                for (int side = 0; side < 2; side++) {
                    double z = worldPosition.getZ() + (side == 0 ? -r : r + 1) + random.nextFloat() - 0.5F;
                    level.addParticle(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT,
                        worldPosition.getX() + i + random.nextFloat() - 0.5F, worldPosition.getY() + yy + random.nextFloat() - 0.5F, z, 0, 0, 0);
                    double x = worldPosition.getX() + (side == 0 ? -r : r + 1) + random.nextFloat() - 0.5F;
                    level.addParticle(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT,
                        x, worldPosition.getY() + yy + random.nextFloat() - 0.5F, worldPosition.getZ() + i + random.nextFloat() - 0.5F, 0, 0, 0);
                }
            }
        }
    }

    private int stage(int module) {
        var seed = getItem(2 + module * 2);
        if (GSHydroponicCrops.crop(seed) == null) return -1;
        int stages = GSHydroponicCrops.stages(seed.getItem());
        // TileEntityHydroponicBase.checkBlock:303-312: grown crops show the last stage while the timer is idle.
        return growth[module] > 0 ? (int)((double)growth[module] / kind.duration * stages) : stages;
    }

    /** Pushes the renderers' inputs to watching clients every five ticks, without re-meshing the chunk. */
    private void syncVisual(ServerLevel server) {
        if (ticks % 5 != 0) return;
        int hash = java.util.Objects.hash(Float.floatToIntBits(bubbleSize), showField, active, disabled, gravityRange());
        if (kind == GSMachineKind.HYDROPONIC_BASE) {
            for (int i = 0; i < 3; i++) hash = hash * 31 + java.util.Objects.hash(getItem(2 + i * 2).getItem(), stage(i));
        }
        if (hash == sentVisual) return;
        sentVisual = hash;
        server.getChunkSource().blockChanged(worldPosition);
    }

    @Override public CompoundTag getUpdateTag() {
        var tag = new CompoundTag();
        tag.putFloat("BubbleSize", bubbleSize);
        tag.putBoolean("ShowField", showField);
        tag.putBoolean("Active", active);
        tag.putInt("Range", kind == GSMachineKind.GRAVITATION_MODULE ? gravityRange() : 0);
        if (kind == GSMachineKind.HYDROPONIC_BASE) {
            for (int i = 0; i < 3; i++) {
                int stage = stage(i);
                tag.putInt("Stage" + i, stage);
                if (stage >= 0) tag.putString("Seed" + i,
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(getItem(2 + i * 2).getItem()).toString());
            }
        }
        return tag;
    }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        bubbleSize = tag.getFloat("BubbleSize");
        showField = !tag.contains("ShowField") || tag.getBoolean("ShowField");
        active = tag.getBoolean("Active");
        clientRange = tag.getInt("Range");
        for (int i = 0; i < 3; i++) {
            cropStages[i] = tag.contains("Stage" + i) ? tag.getInt("Stage" + i) : -1;
            cropItems[i] = cropStages[i] < 0 ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                net.minecraft.resources.ResourceLocation.tryParse(tag.getString("Seed" + i)));
        }
    }

    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return kind == GSMachineKind.HYDROPONIC_BASE
            ? new net.minecraft.world.phys.AABB(worldPosition, worldPosition.offset(1, 4, 1)) : super.getRenderBoundingBox();
    }

>>>>>>> GS 視覺
    public static void tick(Level level, BlockPos pos, BlockState state, GSMachineBlockEntity machine) {
        machine.tickServer((ServerLevel) level, pos);
    }

    private void tickServer(ServerLevel server, BlockPos pos) {
        if (disableCooldown > 0) disableCooldown--;
        if (kind == GSMachineKind.ENERGY_PAD) {
            boolean charging = false;
            if (!disabled && !server.hasNeighborSignal(pos)) {
                for (Player player : server.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos))) {
                    if (player.onGround() && player.blockPosition().equals(pos)) {
                        charging |= energy.getEnergyStored() > fe(200);
                        chargePlayer(player);
                    }
                }
            }
            setLit(charging);
            return;
        }

        int modules = kind == GSMachineKind.HYDROPONIC_BASE ? farmModules() : 0;
        if (energy.getEnergyStored() < energy.getMaxEnergyStored()) {
            getItem(0).getCapability(ForgeCapabilities.ENERGY).ifPresent(battery -> {
                int missing = energy.getMaxEnergyStored() - energy.getEnergyStored();
                int extracted = battery.extractEnergy(Math.min(maxReceiveFe(), missing), false);
                if (extracted > 0) {
                    energy.receiveEnergy(extracted, false);
                    setChanged();
                }
            });
        }

        // TileBaseElectricBlock:55-87 checks and spends power before the machine's processing tick.
        int cost = fe(currentRateGj());
        boolean powered = !server.hasNeighborSignal(pos) && energy.getEnergyStored() > cost;
        boolean useEnergy = switch (kind) {
            case GAS_COLLECTOR -> collectorReady(server, pos);
            case LIQUID_EXTRACTOR, LIQUID_SEPARATOR -> progress > 0;
            case GAS_BURNER -> !tanks[0].isEmpty();
            case HYDROPONIC_BASE -> farmReady(modules);
            default -> true;
        };
        if (powered && useEnergy) energy.extractEnergy(cost, false);
        else if (ticks % 10 == 0) energy.extractEnergy(fe(5), false);
        ticks++;

        switch (kind) {
            case GAS_COLLECTOR, LIQUID_EXTRACTOR -> transferContainer(1, 0, false);
            case LIQUID_SEPARATOR -> {
                transferContainer(1, 2, reverse);
                transferContainer(2, 0, !reverse);
                transferContainer(3, 1, reverse);
            }
            case HYDROPONIC_BASE -> transferContainer(1, 0, true);
            default -> { }
        }

        GSMachineFluids.Separation recipe = kind == GSMachineKind.LIQUID_SEPARATOR ? GSMachineFluids.separation(tanks, reverse) : null;
        boolean ready = switch (kind) {
            case GAS_COLLECTOR -> collectorReady(server, pos);
            case LIQUID_EXTRACTOR -> tanks[0].getSpace() > 0;
            case GAS_BURNER -> !tanks[0].isEmpty();
            case LIQUID_SEPARATOR -> recipe != null;
            case HYDROPONIC_BASE -> farmReady(modules);
            case PLANET_SHIELD, RADIATION_STABILISER, GRAVITATION_MODULE -> true;
            default -> false;
        };
        active = ready && !disabled && powered;
<<<<<<< m3-logic-2
        if (kind == GSMachineKind.GRAVITATION_MODULE) {
            setLit(active);
            int range = gravityRange();
            if (range != syncedGravityRange) {
                syncedGravityRange = range;
                server.sendBlockUpdated(pos, getBlockState(), getBlockState(), 2);
            }
            if (active) GSMachineFields.adjustFallDistances(server, this);
        }
||||||| 共同祖先
        if (kind == GSMachineKind.GRAVITATION_MODULE) setLit(active);
=======
        syncVisual(server);
        if (kind == GSMachineKind.GRAVITATION_MODULE) setLit(active);
>>>>>>> GS 視覺
        boolean updateRate = switch (kind) {
            case GAS_COLLECTOR, LIQUID_SEPARATOR, GRAVITATION_MODULE -> active;
            case LIQUID_EXTRACTOR -> ready;
            case PLANET_SHIELD, RADIATION_STABILISER -> true;
            default -> false;
        };
        if (updateRate) runningRate = operatingRateGj();

        switch (kind) {
            case GAS_COLLECTOR -> {
                if (advance(ready, 1 + upgrades(GSItems.MODULE_SPEED.get()))) collectSource(true);
            }
            case LIQUID_EXTRACTOR -> {
                if (countDown(server, ready)) collectSource(false);
            }
            case GAS_BURNER -> {
                if (countDown(server, ready)) {
                    BlockPos above = pos.above();
                    if (OxygenSealManager.get(server).isBreathable(above) && !server.getBlockState(above).isSolidRender(server, above)) {
                        server.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                    }
                    tanks[0].drain(100, IFluidHandler.FluidAction.EXECUTE);
                }
            }
            case LIQUID_SEPARATOR -> {
                if (advance(ready, 2 + upgrades(GSItems.MODULE_SPEED.get()))) recipe.process(tanks, reverse);
            }
            case HYDROPONIC_BASE -> tickFarm(server, ready, modules);
            case PLANET_SHIELD, RADIATION_STABILISER -> {
                float previous = bubbleSize;
                boolean shield = kind == GSMachineKind.PLANET_SHIELD;
                int range = upgrades(GSItems.MODULE_EXPANDER.get());
                float limit = shield ? 30 + 10 * range : 10 + 5 * range;
                float delta = shield ? (active ? 0.1F : -0.5F) : (active ? 0.01F : -0.05F);
                bubbleSize = net.minecraft.util.Mth.clamp(bubbleSize + delta, 0F, limit);
                if (bubbleSize != previous) setChanged();
                if (shield && bubbleSize > 0) GSMachineFields.interceptMeteors(server, this);
            }
            default -> { }
        }
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (state.getValue(GSMachineBlock.ACTIVE) != lit) level.setBlock(worldPosition, state.setValue(GSMachineBlock.ACTIVE, lit), 2);
    }

    private boolean collectorReady(ServerLevel server, BlockPos pos) {
        BlockPos above = pos.above();
        return !server.getBlockState(above).isSolidRender(server, above)
            && getItem(2).is(GCItems.ATMOSPHERIC_VALVE.get()) && tanks[0].getSpace() > 0;
    }

    private int currentRateGj() {
        if (runningRate >= 0) return runningRate;
        boolean hard = HardModeSetting.enabled();
        return switch (kind) {
            case GAS_BURNER -> hard ? 45 : 25;
            case PLANET_SHIELD -> hard ? 250 : 205;
            case RADIATION_STABILISER -> hard ? 90 : 45;
            default -> hard ? 60 : 45;
        };
    }

    private int maxReceiveFe() {
        double receive = kind == GSMachineKind.ENERGY_PAD ? 500D : currentRateGj() * 2.5D;
        return (int) Math.floor(receive / GCEnergyConversion.configuredGjPerFe());
    }

    private int operatingRateGj() {
        boolean hard = HardModeSetting.enabled();
        int range = upgrades(GSItems.MODULE_EXPANDER.get());
        int speed = upgrades(GSItems.MODULE_SPEED.get());
        int saved = upgrades(GSItems.MODULE_ENERGY.get()) * (hard ? 20 : 15);
        int rate = switch (kind) {
            case GAS_COLLECTOR -> hard ? 90 + 60 * speed : 75 + 55 * speed;
            case LIQUID_EXTRACTOR -> hard ? 60 : 45;
            case LIQUID_SEPARATOR -> hard ? 90 + 40 * speed : 75 + 35 * speed;
            case GAS_BURNER -> hard ? 45 : 25;
            case HYDROPONIC_BASE -> hard ? 60 : 45;
            case PLANET_SHIELD -> hard ? 250 + 60 * range : 205 + 45 * range;
            case RADIATION_STABILISER -> hard ? 90 + 60 * range : 45 + 45 * range;
            case GRAVITATION_MODULE -> hard ? 150 : 130;
            default -> 0;
        };
        return Math.max(0, rate - saved);
    }

    private int upgrades(Item item) {
        if (kind.upgradeStart < 0) return 0;
        int count = 0;
        for (int i = kind.upgradeStart; i < kind.upgradeStart + 4; i++) {
            if (getItem(i).is(item)) count++;
        }
        return count;
    }

    private boolean advance(boolean ready, int amount) {
        int next = ready && active ? progress + amount : 0;
        boolean finished = next >= kind.duration;
        setProgress(finished ? 0 : next);
        return finished;
    }

    private boolean countDown(ServerLevel server, boolean ready) {
        if (!ready) {
            setProgress(0);
            return false;
        }
        if (!active) {
            if (progress > 0 && progress < kind.duration && server.random.nextInt(4) == 0) setProgress(progress + 1);
            return false;
        }
        if (progress == 1) {
            setProgress(kind.duration);
            return true;
        }
        setProgress(progress == 0 ? kind.duration : progress - 1);
        return false;
    }

    private void setProgress(int next) {
        if (progress != next) {
            progress = next;
            setChanged();
        }
    }

    private void collectSource(boolean gas) {
        int radius = (gas ? 2 : 1) + 2 * upgrades(GSItems.MODULE_EXPANDER.get());
        int width = 2 * radius + 1;
        int volume = width * width * (gas ? radius + 1 : 1);
        int index = Math.floorMod(scanIndex++, volume);
        if (scanIndex >= volume) scanIndex = 0;
        BlockPos target = worldPosition.offset(index % width - radius, index / (width * width), index / width % width - radius);
        GSMachineFluids.collect(level, target, tanks[0], gas);
        setChanged();
    }

    private void transferContainer(int slot, int tank, boolean input) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) return;
        // The complete returned stack must fit in the same slot. A stack of empty buckets can stay until separated.
        if (stack.getCount() != 1) return;
        var result = input ? FluidUtil.tryEmptyContainer(stack, tanks[tank], tanks[tank].getCapacity(), null, true)
            : FluidUtil.tryFillContainer(stack, tanks[tank], tanks[tank].getCapacity(), null, true);
        if (result.isSuccess()) setItem(slot, result.getResult());
    }

    public int farmModules() {
        if (level == null || kind != GSMachineKind.HYDROPONIC_BASE) return 0;
        int height = 0;
        while (height < 3 && level.getBlockState(worldPosition.above(height + 1))
            .is(GSBlocks.MACHINES.get(GSMachineKind.HYDROPONIC_FARM).get())) height++;
        return height;
    }

    private boolean farmReady(int modules) {
        if (modules == 0 || tanks[0].getFluidAmount() < 10 * modules) return false;
        for (int i = 0; i < modules; i++) {
            var crop = GSHydroponicCrops.crop(getItem(2 + i * 2));
            if (crop == null || !fits(3 + i * 2, new ItemStack(crop.product(), crop.count() + crop.randomCount()))) return false;
        }
        return true;
    }

    private void tickFarm(ServerLevel server, boolean ready, int modules) {
        // TileEntityHydroponicBase:135-203 has no ambient light check. Fertilizer advances individual timers.
        boolean changed = false;
        for (int i = 0; i < growth.length; i++) {
            int previous = growth[i];
            if (!ready) growth[i] = 0;
            else if (active) {
                if (++growth[i] >= kind.duration) {
                    harvest(server, modules);
                    growth[i] = 0;
                }
                if (i < modules && growth[i] % 100 == 0 && !getItem(8).isEmpty()) {
                    growth[i] += 2000;
                    removeItem(8, 1);
                }
            } else if (growth[i] > 0 && growth[i] < kind.duration && server.random.nextInt(4) == 0) {
                growth[i]++;
                changed = true;
                break;
            }
            changed |= previous != growth[i];
        }
        if (active) tanks[0].drain(1, IFluidHandler.FluidAction.EXECUTE);
        if (changed) setChanged();
    }

    private void harvest(ServerLevel server, int modules) {
        for (int i = 0; i < modules; i++) {
            int seed = 2 + i * 2;
            var crop = GSHydroponicCrops.crop(getItem(seed));
            if (crop == null) continue;
            ItemStack product = crop.harvest(server.random);
            if (!fits(seed + 1, product)) continue;
            addOutput(seed + 1, product);
            ItemStack extra = crop.byproduct(server.random);
            if (!extra.isEmpty() && fits(9 + i, extra)) addOutput(9 + i, extra);
            removeItem(seed, 1);
        }
    }

    boolean fits(int slot, ItemStack adding) {
        ItemStack current = getItem(slot);
        return current.isEmpty() || ItemStack.isSameItemSameTags(current, adding)
            && current.getCount() + adding.getCount() <= current.getMaxStackSize();
    }

    void addOutput(int slot, ItemStack adding) {
        if (getItem(slot).isEmpty()) setItem(slot, adding);
        else {
            getItem(slot).grow(adding.getCount());
            setChanged();
        }
    }

    public void chargePlayer(Player player) {
        if (kind != GSMachineKind.ENERGY_PAD || disabled || !player.onGround() || !player.blockPosition().equals(worldPosition)
            || energy.getEnergyStored() <= fe(200)) return;
        chargeFirst(player.getInventory().armor);
        chargeFirst(player.getInventory().items);
    }

    private void chargeFirst(Iterable<ItemStack> stacks) {
        for (ItemStack stack : stacks) {
            var item = stack.getCapability(ForgeCapabilities.ENERGY).resolve();
            if (item.isPresent() && item.get().receiveEnergy(fe(350), false) > 0) {
                energy.extractEnergy(fe(200), false);
                return;
            }
        }
    }

    boolean hasStabiliser() { return upgrades(GSItems.MODULE_STABILISER.get()) > 0; }
    void spendOnMeteor() { energy.extractEnergy(fe(Math.min(500, currentRateGj())), false); }

    private boolean validFluid(FluidStack stack) {
        return switch (kind) {
            case GAS_COLLECTOR, GAS_BURNER -> GSMachineFluids.gas(stack.getFluid());
            case LIQUID_EXTRACTOR -> !GSMachineFluids.gas(stack.getFluid());
            case HYDROPONIC_BASE -> stack.getFluid() == Fluids.WATER;
            default -> true;
        };
    }

    private Direction front() { return getBlockState().getValue(GSMachineBlock.FACING); }
    public Direction powerSide() {
        return switch (kind) {
            case LIQUID_EXTRACTOR -> front().getClockWise();
            case PLANET_SHIELD -> Direction.UP;
            case RADIATION_STABILISER -> front();
            default -> Direction.DOWN;
        };
    }

    private int fluidPort(Direction direction) {
        if (direction == null) return -1;
        return switch (kind) {
            case LIQUID_EXTRACTOR, GAS_COLLECTOR, GAS_BURNER -> direction == front().getCounterClockWise() ? 0 : -1;
            case HYDROPONIC_BASE -> direction == front().getOpposite() ? 0 : -1;
            case LIQUID_SEPARATOR -> direction == Direction.UP ? 0 : direction == front().getCounterClockWise() ? 1
                : direction == front().getClockWise() ? 2 : -1;
            default -> -1;
        };
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (!isRemoved()) {
            if (cap == ForgeCapabilities.ENERGY && (side == null || side == powerSide())) return energyInput.cast();
            int tank = fluidPort(side);
            if (cap == ForgeCapabilities.FLUID_HANDLER && tank >= 0) {
                return fluidPorts.computeIfAbsent(side, key -> LazyOptional.of(() -> new FluidPort(tanks[tank], tank))).cast();
            }
            if (cap == ForgeCapabilities.ITEM_HANDLER && side != null && getSlotsForFace(side).length > 0) {
                return itemPorts.computeIfAbsent(side, key -> LazyOptional.of(() -> new SidedInvWrapper(this, key))).cast();
            }
        }
        return super.getCapability(cap, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        energyInput.invalidate();
        fluidPorts.values().forEach(LazyOptional::invalidate);
        fluidPorts.clear();
        itemPorts.values().forEach(LazyOptional::invalidate);
        itemPorts.clear();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        energyInput = LazyOptional.of(EnergyInput::new);
    }

    private final class EnergyInput implements IEnergyStorage {
        @Override public int receiveEnergy(int amount, boolean simulate) { return energy.receiveEnergy(Math.min(amount, maxReceiveFe()), simulate); }
        @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
        @Override public int getEnergyStored() { return energy.getEnergyStored(); }
        @Override public int getMaxEnergyStored() { return energy.getMaxEnergyStored(); }
        @Override public boolean canExtract() { return false; }
        @Override public boolean canReceive() { return true; }
    }

    private final class FluidPort implements IFluidHandler {
        private final FluidTank tank;
        private final int index;

        FluidPort(FluidTank tank, int index) { this.tank = tank; this.index = index; }

        private boolean input() {
            return switch (kind) {
                case GAS_BURNER, HYDROPONIC_BASE -> true;
                case LIQUID_SEPARATOR -> (index == 0) != reverse;
                default -> false;
            };
        }

        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int slot) { return tank.getFluid(); }
        @Override public int getTankCapacity(int slot) { return tank.getCapacity(); }
        @Override public boolean isFluidValid(int slot, FluidStack fluid) { return input() && tank.isFluidValid(fluid); }
        @Override public int fill(FluidStack fluid, FluidAction action) { return input() ? tank.fill(fluid, action) : 0; }
        @Override public FluidStack drain(FluidStack fluid, FluidAction action) { return input() ? FluidStack.EMPTY : tank.drain(fluid, action); }
        @Override public FluidStack drain(int amount, FluidAction action) { return input() ? FluidStack.EMPTY : tank.drain(amount, action); }
    }

    @Override public int getContainerSize() { return inventory.size(); }
    @Override public boolean isEmpty() { return inventory.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return inventory.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(inventory, slot, count);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(inventory, slot); }
    @Override public void setItem(int slot, ItemStack stack) { inventory.set(slot, stack); setChanged(); }
    @Override public void clearContent() { inventory.clear(); setChanged(); }
    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this && player.distanceToSqr(
            worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == 0) return stack.getCapability(ForgeCapabilities.ENERGY).isPresent();
        if (kind.upgradeSlot(slot)) return stack.is(GSItems.MODULE_EXPANDER.get()) || stack.is(GSItems.MODULE_ENERGY.get())
            || stack.is(GSItems.MODULE_SPEED.get()) || stack.is(GSItems.MODULE_STABILISER.get());
        return switch (kind) {
            case GAS_COLLECTOR -> slot == 2 ? stack.is(GCItems.ATMOSPHERIC_VALVE.get()) : slot == 1 && fluidContainer(stack);
            case LIQUID_EXTRACTOR -> slot == 1 && fluidContainer(stack);
            case LIQUID_SEPARATOR -> slot >= 1 && slot <= 3 && fluidContainer(stack);
            case HYDROPONIC_BASE -> switch (slot) {
                case 1 -> FluidUtil.getFluidContained(stack).filter(fluid -> fluid.getFluid() == Fluids.WATER).isPresent();
                case 2, 4, 6 -> GSHydroponicCrops.crop(stack) != null;
                case 8 -> stack.is(Items.BONE_MEAL) || stack.is(GSItems.DOLOMITE_MEAL.get());
                default -> false;
            };
            default -> false;
        };
    }

    private static boolean fluidContainer(ItemStack stack) { return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent(); }

    @Override public int[] getSlotsForFace(Direction side) {
        return switch (kind) {
            case GAS_COLLECTOR, LIQUID_EXTRACTOR -> COLLECTOR_SLOTS;
            case LIQUID_SEPARATOR -> SEPARATOR_SLOTS;
            case HYDROPONIC_BASE -> FARM_SLOTS;
            case PLANET_SHIELD -> SHIELD_SLOTS;
            case ENERGY_PAD, GAS_BURNER -> NO_SLOTS;
            default -> BATTERY;
        };
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return !kind.upgradeSlot(slot) && canPlaceItem(slot, stack);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return switch (kind) {
            case GAS_COLLECTOR -> slot == 0;
            case LIQUID_EXTRACTOR -> slot == 0;
            case LIQUID_SEPARATOR -> slot == 0 || (reverse ? slot == 2 : slot == 1 || slot == 3);
            case HYDROPONIC_BASE -> slot == 1 || slot == 3 || slot == 5 || slot == 7 || slot >= 9;
            case PLANET_SHIELD -> slot == 0 || slot == 5;
            default -> slot == 0;
        };
    }

    @Override protected Component getDefaultName() { return Component.translatable(getBlockState().getBlock().getDescriptionId()); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) { return new GSMachineMenu(id, player, this); }

    ContainerData menuData() {
        return new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> (int) (1000L * storedEnergy() / Math.max(1, energy.getMaxEnergyStored()));
                    case 1 -> progress();
                    case 2, 3, 4 -> index - 2 < tanks.length ? fluidAmount(index - 2) : 0;
                    case 5 -> (active ? 1 : 0) | (disabled ? 2 : 0) | (reverse ? 4 : 0) | (showField ? 8 : 0);
                    case 6 -> farmModules();
                    case 7 -> gravityRadius;
                    case 8 -> Math.round(gravityStrength * 100);
                    case 9 -> Math.round(bubbleSize * 100);
                    case 10, 11, 12 -> growth[index - 10];
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { }
            @Override public int getCount() { return GSMachineMenu.DATA_SIZE; }
        };
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, inventory);
        energy.saveToTag(tag);
        for (int i = 0; i < tanks.length; i++) tag.put("Tank" + i, tanks[i].writeToNBT(new CompoundTag()));
        tag.putInt("Progress", progress);
        tag.putIntArray("Growth", growth);
        tag.putInt("ScanIndex", scanIndex);
        tag.putBoolean("Reverse", reverse);
        tag.putBoolean("Disabled", disabled);
        tag.putBoolean("ShowField", showField);
        tag.putInt("GravityRadius", gravityRadius);
        tag.putFloat("GravityStrength", gravityStrength);
        tag.putFloat("BubbleSize", bubbleSize);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        inventory.clear();
        ContainerHelper.loadAllItems(tag, inventory);
        energy.loadFromTag(tag);
        for (int i = 0; i < tanks.length; i++) tanks[i].readFromNBT(tag.getCompound("Tank" + i));
        progress = tag.getInt("Progress");
        java.util.Arrays.fill(growth, 0);
        int[] storedGrowth = tag.getIntArray("Growth");
        System.arraycopy(storedGrowth, 0, growth, 0, Math.min(growth.length, storedGrowth.length));
        scanIndex = tag.getInt("ScanIndex");
        reverse = tag.getBoolean("Reverse");
        disabled = tag.getBoolean("Disabled");
        showField = !tag.contains("ShowField") || tag.getBoolean("ShowField");
        gravityRadius = tag.contains("GravityRadius") ? tag.getInt("GravityRadius") : 8;
        gravityStrength = tag.contains("GravityStrength") ? tag.getFloat("GravityStrength") : 1F;
        bubbleSize = tag.getFloat("BubbleSize");
    }
}
