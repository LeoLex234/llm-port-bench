package gcsim;

/** Minimal item stack: an item id, a count and a per-item stack limit. */
public final class ItemStack {
    private final String item;
    private final int maxStack;
    private int count;

    public ItemStack(String item, int count) {
        this(item, count, 64);
    }

    public ItemStack(String item, int count, int maxStack) {
        if (item == null || maxStack <= 0) {
            throw new IllegalArgumentException("bad stack");
        }
        this.item = item;
        this.count = count;
        this.maxStack = maxStack;
    }

    public static ItemStack empty() {
        return new ItemStack("air", 0, 64);
    }

    public boolean isEmpty() {
        return count <= 0 || item.equals("air");
    }

    public String getItem() {
        return item;
    }

    public int getCount() {
        return count;
    }

    public int getMaxStackSize() {
        return maxStack;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void grow(int n) {
        count += n;
    }

    public void shrink(int n) {
        count -= n;
    }

    public ItemStack copy() {
        return new ItemStack(item, count, maxStack);
    }

    /** Removes up to n items and returns them as a new stack. */
    public ItemStack split(int n) {
        int taken = Math.min(n, count);
        ItemStack result = new ItemStack(item, taken, maxStack);
        count -= taken;
        return result;
    }

    public boolean canMergeWith(ItemStack other) {
        return !isEmpty() && !other.isEmpty() && item.equals(other.item) && maxStack == other.maxStack;
    }

    @Override
    public String toString() {
        return isEmpty() ? "empty" : count + "x " + item;
    }
}
