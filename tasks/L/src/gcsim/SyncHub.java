package gcsim;

import java.util.ArrayList;
import java.util.List;

/** Collects dirty server values once per tick and pushes them to the client mirror. */
public class SyncHub {
    private final List<Syncable> tracked = new ArrayList<>();

    public void register(Syncable s) {
        if (!tracked.contains(s)) {
            tracked.add(s);
        }
    }

    public void unregister(Syncable s) {
        tracked.remove(s);
    }

    public int size() {
        return tracked.size();
    }

    /** Sends every dirty value to the client. Returns the number of values sent. */
    public int flush(ClientMirror client) {
        int sent = 0;
        for (Syncable s : tracked) {
            if (!s.isDirty()) {
                continue;
            }
            client.apply(s.syncKey(), s.syncValue());
            s.clearDirty();
            sent++;
        }
        return sent;
    }

    public boolean anyDirty() {
        for (Syncable s : tracked) {
            if (s.isDirty()) {
                return true;
            }
        }
        return false;
    }
}
