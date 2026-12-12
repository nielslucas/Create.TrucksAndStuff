package net.forshen.createtrucksandstuff.track.slope;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Create moves the ends of an existing curve in place when it smooths the joint of two slopes, by putting new vectors
 * into the same connection. A cached slope profile must notice that and be rebuilt.
 */
class BuiltFromTest {
    @Test
    void sameSourcesKeepTheValue() {
        Object start = new Object();
        Object end = new Object();
        BuiltFrom<String> cached = new BuiltFrom<>("profile", start, end);

        assertTrue(cached.isBuiltFrom(start, end));
    }

    @Test
    void aReplacedSourceMakesItStaleEvenWhenEqual() {
        String start = new String("start");
        Object end = new Object();
        BuiltFrom<String> cached = new BuiltFrom<>("profile", start, end);

        assertFalse(cached.isBuiltFrom(new String("start"), end));
    }

    @Test
    void anotherNumberOfSourcesIsStale() {
        Object start = new Object();
        BuiltFrom<String> cached = new BuiltFrom<>("profile", start);

        assertFalse(cached.isBuiltFrom(start, new Object()));
    }
}
