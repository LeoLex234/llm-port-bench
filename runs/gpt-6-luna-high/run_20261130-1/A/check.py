from inventory import Inventory
fails = []
def ok(cond, msg):
    if not cond: fails.append(msg)
inv = Inventory(10)
ok(inv.add("iron", 4), "add iron 4")
ok(inv.add("iron", 3), "add iron 3 again")
ok(inv.items.get("iron") == 7, "iron should stack to 7, got %r" % inv.items.get("iron"))
ok(inv.add("tin", 3), "fill to exactly capacity 10")
ok(not inv.add("tin", 1), "over capacity must fail")
ok(inv.remove("tin", 5) == 3, "remove more than have returns have")
ok("tin" not in inv.items, "zero count must delete key")
inv.add("copper", 2); inv.add("gold", 1)
ok(inv.most_common(2) == [("iron", 7), ("copper", 2)], "most_common wrong: %r" % inv.most_common(2))
inv2 = Inventory(5); inv2.add("b", 2); inv2.add("a", 2)
ok(inv2.most_common(2) == [("a", 2), ("b", 2)], "tie order wrong: %r" % inv2.most_common(2))
print("ALL PASS" if not fails else "FAILURES:\n" + "\n".join(fails))
