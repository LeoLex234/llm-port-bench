package gcsim;

import java.util.HashMap;
import java.util.Map;

/** Client-side copy of the values the server sends; stands in for the screen/menu data slots. */
public class ClientMirror {
    private final Map<String, Integer> values = new HashMap<>();
    private int packetsReceived;

    public void apply(String key, int value) {
        values.put(key, value);
        packetsReceived++;
    }

    public int get(String key) {
        return values.getOrDefault(key, 0);
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }

    public int getPacketsReceived() {
        return packetsReceived;
    }
}
