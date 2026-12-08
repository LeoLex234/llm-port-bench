package gcsim;

/** Fixed-size slot container used by machines and rocket cargo. */
public class Inventory {
    private final ItemStack[] slots;
    private boolean changed;

    public Inventory(int size) {
        slots = new ItemStack[size];
        for (int i = 0; i < size; i++) {
            slots[i] = ItemStack.empty();
        }
    }

    public int getContainerSize() {
        return slots.length;
    }

    public ItemStack getItem(int slot) {
        return slots[slot];
    }

    public void setItem(int slot, ItemStack stack) {
        slots[slot] = stack;
        changed = true;
    }

    public boolean isChanged() {
        return changed;
    }

    public void clearChanged() {
        changed = false;
    }

    public boolean isEmpty() {
        for (ItemStack s : slots) {
            if (!s.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int firstEmptySlot() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    public int countItem(String item) {
        int total = 0;
        for (ItemStack s : slots) {
            if (!s.isEmpty() && s.getItem().equals(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    /** Removes up to count items from one slot. */
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = slots[slot];
        if (stack.isEmpty() || count <= 0) {
            return ItemStack.empty();
        }
        ItemStack removed = stack.split(count);
        if (stack.isEmpty()) {
            slots[slot] = ItemStack.empty();
        }
        changed = true;
        return removed;
    }

    /**
     * Adds a stack, merging into existing stacks first and then using empty slots.
     * Returns whatever did not fit.
     */
    public ItemStack addItem(ItemStack incoming) {
        ItemStack rest = incoming.copy();
        for (int i = 0; i < slots.length && !rest.isEmpty(); i++) {
            ItemStack target = slots[i];
            if (!target.canMergeWith(rest)) {
                continue;
            }
            int room = target.getMaxStackSize() - target.getCount();
            int moved = Math.min(room, rest.getCount());
            if (moved > 0) {
                target.grow(moved);
                rest.shrink(moved);
                changed = true;
            }
        }
        for (int i = 0; i < slots.length - 1 && !rest.isEmpty(); i++) {
            if (!slots[i].isEmpty()) {
                continue;
            }
            int moved = Math.min(rest.getMaxStackSize(), rest.getCount());
            slots[i] = new ItemStack(rest.getItem(), moved, rest.getMaxStackSize());
            rest.shrink(moved);
            changed = true;
        }
        return rest.isEmpty() ? ItemStack.empty() : rest;
    }

    /** Shift-click style transfer of one whole slot into another inventory. */
    public void quickMove(int slot, Inventory dest) {
        ItemStack stack = slots[slot];
        if (stack.isEmpty()) {
            return;
        }
        ItemStack leftover = dest.addItem(stack);
        if (leftover.isEmpty()) {
            slots[slot] = ItemStack.empty();
        } else {
            slots[slot] = leftover;
        }
        changed = true;
    }

    public void clear() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = ItemStack.empty();
        }
        changed = true;
    }
}
