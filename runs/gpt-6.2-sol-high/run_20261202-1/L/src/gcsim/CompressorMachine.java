package gcsim;

import java.util.HashMap;
import java.util.Map;

/** Single-input compressor: slot 0 is the input, slot 1 the output. */
public class CompressorMachine extends PowerMachine {
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;

    private static final Map<String, ItemStack> RECIPES = new HashMap<>();

    static {
        RECIPES.put("iron_ingot", new ItemStack("compressed_iron", 1));
        RECIPES.put("copper_ingot", new ItemStack("compressed_copper", 1));
        RECIPES.put("tin_ingot", new ItemStack("compressed_tin", 1));
        RECIPES.put("bronze_ingot", new ItemStack("compressed_bronze", 2));
    }

    private final Inventory inventory = new Inventory(2);

    public CompressorMachine(BlockPos pos, Direction facing) {
        super(pos, facing, 3000, 10, 40);
    }

    public Inventory getInventory() {
        return inventory;
    }

    public static boolean hasRecipe(String item) {
        return RECIPES.containsKey(item);
    }

    private ItemStack resultFor(ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }
        ItemStack out = RECIPES.get(input.getItem());
        return out == null ? null : out.copy();
    }

    @Override
    protected boolean canWork() {
        ItemStack result = resultFor(inventory.getItem(INPUT));
        if (result == null) {
            return false;
        }
        ItemStack output = inventory.getItem(OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        if (!output.canMergeWith(result)) {
            return false;
        }
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    @Override
    protected void onCycleComplete() {
        ItemStack input = inventory.getItem(INPUT);
        ItemStack result = resultFor(input);
        if (result == null) {
            return;
        }
        input.shrink(1);
        if (input.isEmpty()) {
            inventory.setItem(INPUT, ItemStack.empty());
        }
        ItemStack output = inventory.getItem(OUTPUT);
        if (output.isEmpty()) {
            inventory.setItem(OUTPUT, result);
        } else {
            output.grow(result.getCount());
        }
    }
}
