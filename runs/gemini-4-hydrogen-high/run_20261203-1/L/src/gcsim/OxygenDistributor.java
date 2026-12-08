package gcsim;

import java.util.ArrayList;
import java.util.List;

/** Moves oxygen from a central tank into every connected sink, in registration order. */
public class OxygenDistributor {
    private final FluidTank source;
    private final List<OxygenSink> sinks = new ArrayList<>();
    private int totalDistributed;

    public OxygenDistributor(FluidTank source) {
        this.source = source;
    }

    public FluidTank getSource() {
        return source;
    }

    public void addSink(OxygenSink sink) {
        sinks.add(sink);
    }

    public List<OxygenSink> getSinks() {
        return sinks;
    }

    public int getTotalDistributed() {
        return totalDistributed;
    }

    /** One tick of distribution. Returns the total mB moved. */
    public int distribute() {
        int moved = 0;
        for (OxygenSink sink : sinks) {
            if (source.isEmpty()) {
                break;
            }
            int want = sink.demand();
            if (want <= 0) {
                return moved;
            }
            int available = source.drain(want, true);
            int accepted = sink.getTank().fill(available, false);
            source.drain(accepted, false);
            moved += accepted;
        }
        totalDistributed += moved;
        return moved;
    }
}
