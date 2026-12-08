package gcsim;

/** Moves one item per tick from the source inventory into the target. */
public class Hopper {
    private final Inventory source;
    private final Inventory target;
    private int moved;

    public Hopper(Inventory source, Inventory target) {
        this.source = source;
        this.target = target;
    }

    public int getMoved() {
        return moved;
    }

    public boolean tick() {
        for (int i = 0; i < source.getContainerSize(); i++) {
            ItemStack s = source.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            ItemStack one = new ItemStack(s.getItem(), 1, s.getMaxStackSize());
            ItemStack rest = target.addItem(one);
            if (rest.isEmpty()) {
                source.removeItem(i, 1);
                moved++;
                return true;
            }
            return false;
        }
        return false;
    }
}
