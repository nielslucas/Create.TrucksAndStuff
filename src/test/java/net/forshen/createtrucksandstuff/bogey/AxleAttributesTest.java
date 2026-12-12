package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The settings of one truck axle: how many axles, single or twin tyres, driven or not. */
class AxleAttributesTest {
    @Test
    void defaultIsTodaysFrontAxle() {
        assertEquals(new AxleAttributes(1, false, false), AxleAttributes.DEFAULT);
    }

    @Test
    void storedValuesOutOfRangeFallBackToDefaults() {
        assertEquals(new AxleAttributes(1, true, true), AxleAttributes.fromStored(0, true, true));
        assertEquals(1, AxleAttributes.fromStored(5, false, false).axles());
        assertEquals(3, AxleAttributes.fromStored(3, true, false).axles());
    }

    @Test
    void stepAxlesClamps() {
        assertEquals(1, new AxleAttributes(1, false, false).stepAxles(-1).axles());
        assertEquals(4, new AxleAttributes(4, false, false).stepAxles(1).axles());
        assertEquals(3, new AxleAttributes(2, false, false).stepAxles(1).axles());
    }

    @Test
    void oldStylesMapOntoAttributes() {
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(2, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(3, true, true).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(4, true, true).axles()));
    }

    @Test
    void axleOffsetsAreCentred() {
        assertArrayEquals(new float[] {-0.75f, 0.75f}, new AxleAttributes(2, true, true).axleOffsets());
        assertArrayEquals(new float[] {0f}, new AxleAttributes(1, false, false).axleOffsets());
    }

    @Test
    void withersChangeOnlyTheirOwnField() {
        assertEquals(new AxleAttributes(2, true, false), new AxleAttributes(2, false, false).withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, true), new AxleAttributes(2, false, false).withDriven(true));
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(0, false, false));
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(5, true, true));
        assertEquals(Optional.of(new AxleAttributes(4, true, false)), AxleAttributes.fromRequest(4, true, false));
    }
}
