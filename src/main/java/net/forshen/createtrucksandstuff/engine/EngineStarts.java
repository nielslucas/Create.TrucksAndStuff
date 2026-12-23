package net.forshen.createtrucksandstuff.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Trucks of which the server just started the engine, until their sound picks it up. */
public final class EngineStarts {
    /** Of the world the player is in; only used on the client thread. */
    public static final EngineStarts CLIENT = new EngineStarts();

    private static final int VALID_TICKS = 20;

    private final Map<UUID, Long> startTimes = new HashMap<>();

    public void report(UUID truck, long gameTime) {
        startTimes.put(truck, gameTime);
    }

    /** True once for each start. */
    public boolean take(UUID truck, long gameTime) {
        Long startTime = startTimes.remove(truck);

        return startTime != null && Math.abs(gameTime - startTime) <= VALID_TICKS;
    }
}
