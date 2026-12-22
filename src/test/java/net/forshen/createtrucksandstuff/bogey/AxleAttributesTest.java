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
        assertEquals(new AxleAttributes(1, false, false, true, false), AxleAttributes.DEFAULT);
    }

    @Test
    void storedValuesOutOfRangeFallBackToDefaults() {
        assertEquals(new AxleAttributes(1, true, true, true, false), AxleAttributes.fromStored(0, true, true, true, false));
        assertEquals(1, AxleAttributes.fromStored(5, false, false, true, false).axles());
        assertEquals(3, AxleAttributes.fromStored(3, true, false, true, false).axles());
    }

    @Test
    void stepAxlesClamps() {
        assertEquals(1, new AxleAttributes(1, false, false, true, false).stepAxles(-1).axles());
        assertEquals(4, new AxleAttributes(4, false, false, true, false).stepAxles(1).axles());
        assertEquals(3, new AxleAttributes(2, false, false, true, false).stepAxles(1).axles());
    }

    @Test
    void oldStylesMapOntoAttributes() {
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, false, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, true, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(2, true, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(3, true, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(4, true, true, true, false).axles()));
    }

    @Test
    void axleOffsetsAreCentred() {
        assertArrayEquals(new float[] {-1f, 1f}, new AxleAttributes(2, true, true, true, false).axleOffsets());
        assertArrayEquals(new float[] {0f}, new AxleAttributes(1, false, false, true, false).axleOffsets());
    }

    @Test
    void withersChangeOnlyTheirOwnField() {
        AxleAttributes plain = new AxleAttributes(2, false, false, true, false);
        AxleAttributes fixed = new AxleAttributes(2, false, false, false, false);

        assertEquals(new AxleAttributes(2, true, false, true, false), plain.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, true, true, false), plain.withDriven(true));
        assertEquals(new AxleAttributes(2, true, false, false, false), fixed.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, true, false, false), fixed.withDriven(true));
        assertFalse(fixed.withTwinTyres(true).steering());
        assertFalse(fixed.withDriven(true).steering());
    }

    @Test
    void rejectsOutOfRangeValues() {
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(0, false, false, true, false));
        assertEquals(Optional.empty(), AxleAttributes.fromRequest(5, true, true, true, false));
        assertEquals(Optional.of(new AxleAttributes(4, true, false, true, false)),
            AxleAttributes.fromRequest(4, true, false, true, false));
    }

    @Test
    void withSteeringChangesOnlySteering() {
        assertEquals(new AxleAttributes(2, true, true, false, false),
            new AxleAttributes(2, true, true, true, false).withSteering(false));
        assertEquals(new AxleAttributes(3, true, true, false, false),
            new AxleAttributes(2, true, true, false, false).stepAxles(1));
    }

    @Test
    void storedAndRequestedSteeringIsKept() {
        assertFalse(AxleAttributes.fromStored(5, true, false, false, false).steering());
        assertEquals(Optional.of(new AxleAttributes(2, false, false, false, false)),
            AxleAttributes.fromRequest(2, false, false, false, false));
    }

    @Test
    void defaultIsRigid() {
        assertFalse(AxleAttributes.DEFAULT.independent());
    }

    @Test
    void independentIsKeptByEveryOtherChange() {
        AxleAttributes independent = new AxleAttributes(2, false, false, true, false).withIndependent(true);

        assertEquals(new AxleAttributes(2, false, false, true, true), independent);
        assertTrue(independent.stepAxles(1).independent());
        assertTrue(independent.withTwinTyres(true).independent());
        assertTrue(independent.withDriven(true).independent());
        assertTrue(independent.withSteering(false).independent());
        assertTrue(AxleAttributes.fromStored(9, false, false, true, true).independent());
    }
}
