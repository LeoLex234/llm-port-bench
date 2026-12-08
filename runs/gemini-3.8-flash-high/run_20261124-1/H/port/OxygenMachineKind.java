package dev.galacticraftlegacy.galacticraft.common.oxygen;

public enum OxygenMachineKind {
    COLLECTOR("collector", 6_000, 100, 10, 1),
    COMPRESSOR("oxygen_compressor", 1_200, 16, 15, 2),
    DECOMPRESSOR("oxygen_decompressor", 1_200, 100, 10, 2),
    DISTRIBUTOR("distributor", 6_000, 8, 10, 1),
    SEALER("sealer", 10_000, 12, 20, 2);

    private final String id;
    private final int oxygenCapacity;
    private final int oxygenPerTick;
    private final int energyPerTick;
    private final int slots;

    OxygenMachineKind(String id, int oxygenCapacity, int oxygenPerTick, int energyPerTick, int slots) {
        this.id = id;
        this.oxygenCapacity = oxygenCapacity;
        this.oxygenPerTick = oxygenPerTick;
        this.energyPerTick = energyPerTick;
        this.slots = slots;
    }

    public String id() { return id; }
    public int oxygenCapacity() { return oxygenCapacity; }
    public int oxygenPerTick() { return oxygenPerTick; }
    // 1.12.2 EnergyStorageTile.java:16; TileEntityOxygenCompressor.java:23.
    public int energyPerTick() { return dev.galacticraftlegacy.galacticraft.api.energy.GCEnergyConversion.galacticToFe(energyPerTick); }
    public int slots() { return slots; }

    // 1.12.2 ContainerOxygenCompressor.java:23, ContainerOxygenDistributor.java:21 and ContainerOxygenSealer.java:22.
    public boolean hasOxygenSupplySlot() {
        return this == COMPRESSOR || this == DISTRIBUTOR || this == SEALER;
    }
}
