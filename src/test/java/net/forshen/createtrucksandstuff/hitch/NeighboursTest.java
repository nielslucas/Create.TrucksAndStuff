package net.forshen.createtrucksandstuff.hitch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class NeighboursTest {
    private final Object tractor = new Object();
    private final Object trailer = new Object();
    private final Object otherTractor = new Object();

    @Test
    void staysTheSameWhileNothingIsUncoupled() {
        Neighbours<Object> neighbours = Neighbours.of(List.of(tractor, trailer), 1);

        assertTrue(neighbours.stillAround(List.of(tractor, trailer), 1));
    }

    @Test
    void carriagesFurtherAwayDoNotMatter() {
        Neighbours<Object> neighbours = Neighbours.of(List.of(tractor, trailer), 1);

        assertTrue(neighbours.stillAround(List.of(otherTractor, tractor, trailer), 2));
    }

    @Test
    void changesWhenTheTrailerIsUncoupled() {
        Neighbours<Object> neighbours = Neighbours.of(List.of(tractor, trailer), 1);

        assertFalse(neighbours.stillAround(List.of(trailer), 0));
    }

    @Test
    void changesWhenAnotherTractorIsCoupled() {
        Neighbours<Object> neighbours = Neighbours.of(List.of(tractor, trailer), 1);

        assertFalse(neighbours.stillAround(List.of(otherTractor, trailer), 1));
    }

    @Test
    void changesWhenALooseTrailerIsCoupled() {
        Neighbours<Object> neighbours = Neighbours.of(List.of(trailer), 0);

        assertFalse(neighbours.stillAround(List.of(tractor, trailer), 1));
        assertFalse(neighbours.stillAround(List.of(trailer, tractor), 0));
    }
}
