package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The settings of one truck axle: how many axles, single or twin tyres, driven or not, steering or fixed. */
class AxleAttributesTest {
    @Test
    void defaultSteers() {
        assertEquals(new AxleAttributes(1, false, false, true), AxleAttributes.DEFAULT);
    }

    @Test
    void storedValuesOutOfRangeFallBackToDefaults() {
        assertEquals(new AxleAttributes(1, true, true, true), AxleAttributes.fromStored(0, true, true, true));
        assertEquals(1, AxleAttributes.fromStored(5, false, false, true).axles());
        assertEquals(3, AxleAttributes.fromStored(3, true, false, true).axles());
    }

    @Test
    void stepAxlesClamps() {
        assertEquals(1, new AxleAttributes(1, false, false, true).stepAxles(-1).axles());
        assertEquals(4, new AxleAttributes(4, false, false, true).stepAxles(1).axles());
        assertEquals(3, new AxleAttributes(2, false, false, true).stepAxles(1).axles());
    }

    @Test
    void oldStylesMapOntoAttributes() {
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, false, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, true, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(2, true, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(3, true, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(4, true, true, true).axles()));
    }

    @Test
    void axleOffsetsAreCentred() {
        assertArrayEquals(new float[] {-0.75f, 0.75f}, new AxleAttributes(2, true, true, true).axleOffsets());
        assertArrayEquals(new float[] {0f}, new AxleAttributes(1, false, false, true).axleOffsets());
    }

    @Test
    void withersChangeOnlyTheirOwnField() {
        AxleAttributes plain = new AxleAttributes(2, false, false, true);
        AxleAttributes fixed = new AxleAttributes(2, false, false, false);

        assertEquals(new AxleAttributes(2, true, false, true), plain.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, true, true), plain.withDriven(true));
        assertEquals(new AxleAttributes(2, true, false, false), fixed.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, true, false), fixed.withDriven(true));
        assertFalse(fixed.withTwinTyres(true).steering());
        assertFalse(fixed.withDriven(true).steering());
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(0, false, false, true));
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(5, true, true, true));
        assertEquals(Optional.of(new AxleAttributes(4, true, false, true)),
            AxleAttributes.fromRequest(4, true, false, true));
    }

    @Test
    void withSteeringChangesOnlySteering() {
        assertEquals(new AxleAttributes(2, true, true, false),
            new AxleAttributes(2, true, true, true).withSteering(false));
        assertEquals(new AxleAttributes(3, true, true, false),
            new AxleAttributes(2, true, true, false).stepAxles(1));
    }

    @Test
    void storedAndRequestedSteeringIsKept() {
        assertFalse(AxleAttributes.fromStored(5, true, false, false).steering());
        assertEquals(Optional.of(new AxleAttributes(2, false, false, false)),
            AxleAttributes.fromRequest(2, false, false, false));
    }
}
