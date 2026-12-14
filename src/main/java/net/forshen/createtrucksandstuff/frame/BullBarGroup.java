package net.forshen.createtrucksandstuff.frame;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;

/** The bull bars joined into one bar: the wrench switches all of them at once. */
public final class BullBarGroup {
    private BullBarGroup() {
    }

    /**
     * Every position reachable from the start over joined neighbours, the start included, nearest first and at most
     * {@code limit} of them, so a huge wall of bull bars cannot stall the server.
     */
    public static <T> Set<T> connected(T start, Function<T, Collection<T>> joinedNeighbours, int limit) {
        Set<T> found = new LinkedHashSet<>();
        Deque<T> queue = new ArrayDeque<>();

        found.add(start);
        queue.add(start);

        while (!queue.isEmpty() && found.size() < limit) {
            for (T neighbour : joinedNeighbours.apply(queue.poll())) {
                if (found.size() >= limit) {
                    break;
                }

                if (found.add(neighbour)) {
                    queue.add(neighbour);
                }
            }
        }

        return found;
    }
}
