package net.forshen.createtrucksandstuff;

import com.simibubi.create.infrastructure.config.AllConfigs;

/** The speed a truck counts as driving flat out, for parts that show how fast it goes. */
public final class TruckTopSpeed {
    private TruckTopSpeed() {
    }

    /**
     * Create's powered top speed, in blocks per tick. Not the train's own maxSpeed, which depends on fuel that Create
     * only syncs to the driver, so every player sees the same.
     */
    public static float blocksPerTick() {
        return AllConfigs.server().trains.poweredTrainTopSpeed.getF() / 20;
    }
}
