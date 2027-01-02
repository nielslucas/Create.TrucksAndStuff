package net.forshen.createtrucksandstuff.track.client;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Work that does not fit in one tick: each tick does as much as its time allows and the rest waits, first come, first
 * served. Pure Java so it can be unit tested.
 */
public final class SpreadWork<T> {
    private final Set<T> waiting = new LinkedHashSet<>();
    private final long nanosPerTick;
    private final LongSupplier clock;

    public SpreadWork(long nanosPerTick, LongSupplier clock) {
        this.nanosPerTick = nanosPerTick;
        this.clock = clock;
    }

    /** Keeps its place when it is waiting already. */
    public void add(T item) {
        waiting.add(item);
    }

    /** Does at least one item, so slow work gets done too. */
    public void tick(Consumer<T> work) {
        long start = clock.getAsLong();

        while (!waiting.isEmpty()) {
            Iterator<T> items = waiting.iterator();
            T item = items.next();

            items.remove();
            work.accept(item);

            if (clock.getAsLong() - start >= nanosPerTick) {
                return;
            }
        }
    }
}
