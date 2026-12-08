"""Tiny inventory module used by check.py."""

class Inventory:
    def __init__(self, capacity):
        self.capacity = capacity
        self.items = {}

    def add(self, name, count=1):
        """Add items; total item count may not exceed capacity. Returns True if added."""
        if self.total() + count > self.capacity:
            return False
        self.items[name] = self.items.get(name, 0) + count
        return True

    def remove(self, name, count=1):
        """Remove items; returns number actually removed. Removing to zero deletes the key."""
        have = self.items.get(name, 0)
        taken = min(have, count)
        remaining = have - taken
        if remaining > 0:
            self.items[name] = remaining
        elif name in self.items:
            del self.items[name]
        return taken

    def total(self):
        return sum(self.items.values())

    def most_common(self, n):
        """Return the n (name, count) pairs with the largest counts, ties broken by name ascending."""
        return sorted(self.items.items(), key=lambda kv: (-kv[1], kv[0]))[:n]
