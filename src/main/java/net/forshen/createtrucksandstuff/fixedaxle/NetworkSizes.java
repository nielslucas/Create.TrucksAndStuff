package net.forshen.createtrucksandstuff.fixedaxle;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Which track sizes each road network has lines for: those of all trucks that stand on it. Worked out anew from the
 * trucks every time, so nothing is counted that could get out of step. Pure Java so it can be unit tested.
 */
public final class NetworkSizes {
    /** The last network of each truck: Create takes a truck off its network for a moment while the road changes. */
    private Map<UUID, UUID> lastNetworks = Map.of();

    /** What counts of a truck. {@code network} is null while it stands on none. */
    public record Truck(UUID id, @Nullable UUID network, boolean derailed, Set<Double> sizes) {
    }

    /** The sizes by network; a network without any is left out. */
    public Map<UUID, SortedSet<Double>> update(Collection<Truck> trucks) {
        Map<UUID, SortedSet<Double>> sizes = new HashMap<>();
        Map<UUID, UUID> networks = new HashMap<>();

        for (Truck truck : trucks) {
            UUID network = truck.network == null ? lastNetworks.get(truck.id) : truck.network;

            if (network == null || truck.derailed || truck.sizes.isEmpty()) {
                continue;
            }

            networks.put(truck.id, network);
            sizes.computeIfAbsent(network, missing -> new TreeSet<>()).addAll(truck.sizes);
        }

        lastNetworks = networks;

        return sizes;
    }
}
