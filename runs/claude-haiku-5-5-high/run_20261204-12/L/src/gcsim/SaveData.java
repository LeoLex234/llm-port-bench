package gcsim;

import java.util.Map;
import java.util.TreeMap;

/** Flat key/value snapshot of machine state, standing in for the NBT save format. */
public class SaveData {
    private final Map<String, String> values = new TreeMap<>();

    public Map<String, String> asMap() {
        return values;
    }

    public void putInt(String key, int v) {
        values.put(key, Integer.toString(v));
    }

    public int getInt(String key, int fallback) {
        String s = values.get(key);
        return s == null ? fallback : Integer.parseInt(s);
    }

    public void putString(String key, String v) {
        values.put(key, v);
    }

    public String getString(String key) {
        return values.get(key);
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public void writeEnergy(String key, EnergyStorage s) {
        putInt(key + ".energy", s.getEnergy());
    }

    public void readEnergy(String key, EnergyStorage s) {
        s.setEnergy(getInt(key + ".energy", 0));
    }

    public void writeTank(String key, FluidTank t) {
        putInt(key + ".amount", t.getAmount());
    }

    public void readTank(String key, FluidTank t) {
        t.setAmount(getInt(key + ".amount", 0));
    }

    public void writeInventory(String key, Inventory inv) {
        putInt(key + ".size", inv.getContainerSize());
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) {
                putString(key + ".slot" + i, s.getItem() + ":" + s.getCount() + ":" + s.getMaxStackSize());
            }
        }
    }

    public void readInventory(String key, Inventory inv) {
        inv.clear();
        int size = Math.min(getInt(key + ".size", 0), inv.getContainerSize());
        for (int i = 0; i < size; i++) {
            String raw = getString(key + ".slot" + i);
            if (raw == null) {
                continue;
            }
            String[] parts = raw.split(":");
            inv.setItem(i, new ItemStack(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
        }
    }

    public void writeMachine(String key, PowerMachine m) {
        writeEnergy(key, m.getStorage());
        putInt(key + ".progress", m.getProgress());
        putInt(key + ".completed", m.getCompleted());
    }

    public void writeLaunch(String key, LaunchController c) {
        putString(key + ".state", c.getState().name());
        putInt(key + ".ticks", c.getTicksLeft());
        putInt(key + ".launches", c.getLaunches());
    }

    public void readLaunch(String key, LaunchController c) {
        String state = getString(key + ".state");
        if (state != null) {
            c.restore(LaunchController.State.valueOf(state), getInt(key + ".ticks", LaunchController.COUNTDOWN_TICKS),
                    getInt(key + ".launches", 0));
        }
    }

    /** One line per entry, "key=value", sorted. */
    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : values.entrySet()) {
            sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        }
        return sb.toString();
    }

    public static SaveData parse(String text) {
        SaveData d = new SaveData();
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                d.values.put(line.substring(0, eq), line.substring(eq + 1));
            }
        }
        return d;
    }
}
