package port;

/** Heat rules for the ported plasma tools. Every value must match the original 1.12.2 classes in this folder. */
public final class PlasmaHeatRules {
    private PlasmaHeatRules() { }

    // Heat at which each tool counts as overheated.
    public static final float SWORD_MAX_HEAT = 25.0F;
    public static final float PICKAXE_MAX_HEAT = 20.0F;
    public static final float AXE_MAX_HEAT = 50.0F;

    // Heat added when the tool hits an entity.
    public static final float SWORD_HIT_HEAT = 0.5F;
    public static final float PICKAXE_HIT_HEAT = 0.5F;
    public static final float AXE_HIT_HEAT = 0.5F;

    // Heat added when the tool breaks a block with non-zero hardness.
    public static final float SWORD_BLOCK_HEAT = 1.5F;
    public static final float PICKAXE_BLOCK_HEAT = 1.5F;
    public static final float AXE_BLOCK_HEAT = 0.5F;

    // Heat removed every COOL_INTERVAL_TICKS while the item is in an inventory.
    public static final float COOL_PER_STEP = 0.5F;
    public static final int COOL_INTERVAL_TICKS = 40;
}
