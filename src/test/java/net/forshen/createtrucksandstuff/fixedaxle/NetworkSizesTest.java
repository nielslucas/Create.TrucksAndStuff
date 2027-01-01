package net.forshen.createtrucksandstuff.fixedaxle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.forshen.createtrucksandstuff.fixedaxle.NetworkSizes.Truck;
import org.junit.jupiter.api.Test;

/** Lines belong to a road network and a size, never to a truck. */
class NetworkSizesTest {
    private static final UUID FIRST = new UUID(0, 1);
    private static final UUID SECOND = new UUID(0, 2);
    private static final UUID HERE = new UUID(1, 1);
    private static final UUID THERE = new UUID(1, 2);

    private final NetworkSizes networks = new NetworkSizes();

    private static Truck truck(UUID id, UUID network, Double... sizes) {
        return new Truck(id, network, false, Set.of(sizes));
    }

    private static TreeSet<Double> sizes(Double... sizes) {
        return new TreeSet<>(List.of(sizes));
    }

    @Test
    void equalTrucksShareOneLine() {
        assertEquals(Map.of(HERE, sizes(5.0, 9.5)),
            networks.update(List.of(truck(FIRST, HERE, 5.0, 9.5), truck(SECOND, HERE, 9.5, 5.0))));
    }

    @Test
    void differentTrucksAddUp() {
        assertEquals(Map.of(HERE, sizes(5.0, 9.5, 12.0)),
            networks.update(List.of(truck(FIRST, HERE, 5.0, 9.5), truck(SECOND, HERE, 5.0, 12.0))));
    }

    @Test
    void removingOneOfTwoKeepsIt() {
        networks.update(List.of(truck(FIRST, HERE, 5.0), truck(SECOND, HERE, 5.0)));

        assertEquals(Map.of(HERE, sizes(5.0)), networks.update(List.of(truck(SECOND, HERE, 5.0))));
    }

    @Test
    void removingTheLastDropsIt() {
        networks.update(List.of(truck(FIRST, HERE, 5.0)));

        assertEquals(Map.of(), networks.update(List.of()));
    }

    @Test
    void movingChangesBothNetworks() {
        networks.update(List.of(truck(FIRST, HERE, 5.0), truck(SECOND, HERE, 7.0)));

        assertEquals(Map.of(HERE, sizes(7.0), THERE, sizes(5.0)),
            networks.update(List.of(truck(FIRST, THERE, 5.0), truck(SECOND, HERE, 7.0))));
    }

    @Test
    void truckWithoutSizesLeavesItsNetworkOut() {
        assertEquals(Map.of(), networks.update(List.of(truck(FIRST, HERE))));
    }

    @Test
    void keepsItsNetworkWhileRoadChanges() {
        networks.update(List.of(truck(FIRST, HERE, 5.0)));

        assertEquals(Map.of(HERE, sizes(5.0)), networks.update(List.of(truck(FIRST, null, 5.0))));
    }

    @Test
    void derailedHasNone() {
        networks.update(List.of(truck(FIRST, HERE, 5.0)));

        Truck derailed = new Truck(FIRST, null, true, Set.of(5.0));

        assertEquals(Map.of(), networks.update(List.of(derailed)));
        assertEquals(Map.of(), networks.update(List.of(truck(FIRST, null, 5.0))));
    }
}
