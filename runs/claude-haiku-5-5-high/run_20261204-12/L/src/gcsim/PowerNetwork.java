package gcsim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A set of cables and machines; splits a generator's output evenly between the cables. */
public class PowerNetwork {
    private final List<PowerCable> cables = new ArrayList<>();
    private final Map<BlockPos, PowerMachine> machines = new HashMap<>();

    public void addCable(PowerCable cable) {
        cables.add(cable);
    }

    private final List<ForgeCable> forgeCables = new ArrayList<>();

    public void addForgeCable(ForgeCable cable) {
        forgeCables.add(cable);
    }

    /** Splits Forge Energy between the FE cables; returns the FE consumed. */
    public int distributeForge(int fe) {
        if (forgeCables.isEmpty() || fe <= 0) {
            return 0;
        }
        int share = fe / forgeCables.size();
        int extra = fe % forgeCables.size();
        int used = 0;
        for (int i = 0; i < forgeCables.size(); i++) {
            used += forgeCables.get(i).pushForge(machines, share + (i < extra ? 1 : 0));
        }
        return used;
    }

    public void addMachine(PowerMachine machine) {
        machines.put(machine.getPos(), machine);
    }

    public int getCableCount() {
        return cables.size();
    }

    public Map<BlockPos, PowerMachine> getMachines() {
        return machines;
    }

    /**
     * Distributes the energy between all cables. The remainder of the integer split goes
     * to the first cables so nothing is lost. Returns the energy actually consumed.
     */
    public int distribute(int available) {
        if (cables.isEmpty() || available <= 0) {
            return 0;
        }
        int share = available / cables.size();
        int extra = available % cables.size();
        int used = 0;
        for (int i = 0; i < cables.size(); i++) {
            int offer = share + (i < extra ? 1 : 0);
            used += cables.get(i).pushInto(machines, offer);
        }
        return used;
    }

    public void tickMachines() {
        for (PowerMachine m : machines.values()) {
            m.tick();
        }
    }
}
