package mcsim;

import java.util.ArrayList;
import java.util.List;

/** One electrical network: producers feed consumers first, the surplus charges the battery. */
public class PowerGrid {
    public interface Producer {
        int produce();
    }

    public interface Consumer {
        int demand();

        void supply(int amount);
    }

    private final List<Producer> producers = new ArrayList<>();
    private final List<Consumer> consumers = new ArrayList<>();
    private final EnergyStorage battery;
    private int lastProduced;
    private int lastDeficit;

    public PowerGrid(EnergyStorage battery) {
        this.battery = battery;
    }

    public void addProducer(Producer p) {
        producers.add(p);
    }

    public void addConsumer(Consumer c) {
        consumers.add(c);
    }

    public EnergyStorage getBattery() {
        return battery;
    }

    public int getLastProduced() {
        return lastProduced;
    }

    public int getLastDeficit() {
        return lastDeficit;
    }

    public void tick() {
        int available = 0;
        for (Producer p : producers) {
            available += Math.max(0, p.produce());
        }
        lastProduced = available;
        lastDeficit = 0;
        for (Consumer c : consumers) {
            int want = Math.max(0, c.demand());
            int given = Math.min(want, available);
            available -= given;
            if (given < want) {
                given += battery.extract(want - given);
            }
            if (given < want) {
                lastDeficit += want - given;
            }
            c.supply(given);
        }
        if (available > 0) {
            battery.receive(available);
        }
    }
}
