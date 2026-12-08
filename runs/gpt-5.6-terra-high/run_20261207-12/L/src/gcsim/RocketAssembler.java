package gcsim;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Rocket workbench: the 9-slot grid must hold exactly the parts of one rocket recipe. */
public class RocketAssembler {
    private static final Map<Integer, Map<String, Integer>> RECIPES = new HashMap<>();

    static {
        Map<String, Integer> t1 = new LinkedHashMap<>();
        t1.put("hull_plate", 5);
        t1.put("nose_cone", 1);
        t1.put("fin", 2);
        t1.put("engine", 1);
        RECIPES.put(1, t1);
        Map<String, Integer> t2 = new LinkedHashMap<>();
        t2.put("hull_plate", 8);
        t2.put("nose_cone", 1);
        t2.put("fin", 4);
        t2.put("engine", 2);
        t2.put("cargo_pad", 1);
        RECIPES.put(2, t2);
    }

    private final Inventory grid = new Inventory(9);
    private int built;

    public Inventory getGrid() {
        return grid;
    }

    public int getBuilt() {
        return built;
    }

    private Map<String, Integer> contents() {
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack s = grid.getItem(i);
            if (!s.isEmpty()) {
                counts.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    /** The tier the grid currently matches, or 0. */
    public int matchTier() {
        Map<String, Integer> have = contents();
        for (Map.Entry<Integer, Map<String, Integer>> e : RECIPES.entrySet()) {
            if (e.getValue().equals(have)) {
                return e.getKey();
            }
        }
        return 0;
    }

    /** Consumes the grid and returns the rocket, or null if it does not match a recipe. */
    public Rocket assemble() {
        int tier = matchTier();
        if (tier == 0) {
            return null;
        }
        grid.clear();
        built++;
        return new Rocket(tier);
    }

    public static int partsNeeded(int tier) {
        Map<String, Integer> r = RECIPES.get(tier);
        if (r == null) {
            return 0;
        }
        int sum = 0;
        for (int n : r.values()) {
            sum += n;
        }
        return sum;
    }
}
