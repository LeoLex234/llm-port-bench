package gcsim;

import java.util.ArrayList;
import java.util.List;

/** Per-tick driver: runs machines, the sync hub and the launch controllers of one dimension. */
public class MachineManager {
    private final List<PowerMachine> machines = new ArrayList<>();
    private final List<LaunchController> controllers = new ArrayList<>();
    private final SyncHub hub = new SyncHub();
    private final ClientMirror client = new ClientMirror();
    private long ticks;
    private int packets;

    public void add(PowerMachine m) {
        machines.add(m);
        hub.register(m.getStorage());
    }

    public void add(LaunchController c) {
        controllers.add(c);
    }

    public void track(Syncable s) {
        hub.register(s);
    }

    public ClientMirror getClient() {
        return client;
    }

    public long getTicks() {
        return ticks;
    }

    public int getPackets() {
        return packets;
    }

    public void tickAll() {
        ticks++;
        for (PowerMachine m : machines) {
            m.tick();
        }
        for (LaunchController c : controllers) {
            c.tick();
        }
        packets += hub.flush(client);
    }

    /** Emergency stop: aborts every running countdown. Returns how many were aborted. */
    public int abortAll() {
        int n = 0;
        for (LaunchController c : controllers) {
            if (c.getState() == LaunchController.State.COUNTDOWN) {
                c.abort();
                n++;
            }
        }
        return n;
    }

    public int countWorking() {
        int n = 0;
        for (PowerMachine m : machines) {
            if (m.isWorking()) {
                n++;
            }
        }
        return n;
    }
}
