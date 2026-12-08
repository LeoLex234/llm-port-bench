package gcsim;

/** Moves items from a ground chest into a rocket's cargo bay. */
public final class CargoLoader {
    private CargoLoader() {
    }

    /** Loads every stack of the chest that fits. Returns the number of items left in the chest. */
    public static int loadAll(Inventory chest, Rocket rocket) {
        Inventory bay = rocket.getCargo();
        int left = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack rest = bay.addItem(stack);
            chest.setItem(i, rest);
            left += rest.getCount();
        }
        return left;
    }

    /** Total weight of the cargo; each item weighs 1, fuel-bucket stacks weigh 2 per item. */
    public static int weight(Rocket rocket) {
        Inventory bay = rocket.getCargo();
        int total = 0;
        for (int i = 0; i < bay.getContainerSize(); i++) {
            ItemStack s = bay.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            total += s.getItem().equals(FuelLoader.FUEL_BUCKET) ? s.getCount() * 2 : s.getCount();
        }
        return total;
    }

    public static boolean isOverweight(Rocket rocket) {
        return weight(rocket) > 400 * rocket.getTier();
    }
}
