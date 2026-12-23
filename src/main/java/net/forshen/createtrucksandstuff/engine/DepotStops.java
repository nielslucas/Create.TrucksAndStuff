package net.forshen.createtrucksandstuff.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/** Which trucks stand at a depot right now, and what that depot says about their engine. Depots report it every tick. */
public final class DepotStops {
    /** Of the world the player is in; only used on the client thread. */
    public static final DepotStops CLIENT = new DepotStops();

    // a truck may tick before its depot does, so a report counts a little longer than one tick
    private static final int VALID_TICKS = 3;

    private final Map<UUID, Stop> stops = new HashMap<>();

    public void report(UUID truck, DepotEngineMode mode, long gameTime) {
        stops.put(truck, new Stop(mode, gameTime));
    }

    /** Null when the truck stands at no depot. */
    @Nullable
    public DepotEngineMode modeFor(UUID truck, long gameTime) {
        Stop stop = stops.get(truck);

        if (stop == null) {
            return null;
        }

        if (Math.abs(gameTime - stop.gameTime) > VALID_TICKS) {
            stops.remove(truck);

            return null;
        }

        return stop.mode;
    }

    private record Stop(DepotEngineMode mode, long gameTime) {
    }
}
