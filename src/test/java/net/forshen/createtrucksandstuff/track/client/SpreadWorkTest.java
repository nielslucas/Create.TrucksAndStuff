package net.forshen.createtrucksandstuff.track.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SpreadWorkTest {
    private final List<String> done = new ArrayList<>();
    private long now;
    private SpreadWork<String> work;

    @BeforeEach
    void setUp() {
        work = new SpreadWork<>(10, () -> now);
        List.of("a", "b", "c", "d").forEach(work::add);
    }

    private void tick(long nanosPerItem) {
        work.tick(item -> {
            done.add(item);
            now += nanosPerItem;
        });
    }

    @Test
    void stopsWhenTheTimeOfATickIsUp() {
        tick(6);
        assertEquals(List.of("a", "b"), done);

        tick(6);
        assertEquals(List.of("a", "b", "c", "d"), done);
    }

    @Test
    void doesOneSlowItemPerTick() {
        tick(50);
        assertEquals(List.of("a"), done);

        tick(50);
        assertEquals(List.of("a", "b"), done);
    }

    @Test
    void anItemThatComesAgainWaitsForItsTurn() {
        tick(50);
        work.add("b");
        work.add("a");

        for (int index = 0; index < 5; index++) {
            tick(50);
        }

        assertEquals(List.of("a", "b", "c", "d", "a"), done);
    }
}
