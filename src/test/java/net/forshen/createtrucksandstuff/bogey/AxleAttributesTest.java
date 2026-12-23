package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The settings of one truck axle: how many axles, single or twin tyres and their shape, driven or not, steering or fixed. */
class AxleAttributesTest {
    @Test
    void defaultSteers() {
        assertEquals(new AxleAttributes(1, false, false, false, true, false), AxleAttributes.DEFAULT);
    }

    @Test
    void storedValuesOutOfRangeFallBackToDefaults() {
        assertEquals(new AxleAttributes(1, true, false, true, true, false), AxleAttributes.fromStored(0, true, false, true, true, false));
        assertEquals(1, AxleAttributes.fromStored(5, false, false, false, true, false).axles());
        assertEquals(3, AxleAttributes.fromStored(3, true, false, false, true, false).axles());
    }

    @Test
    void stepAxlesClamps() {
        assertEquals(1, new AxleAttributes(1, false, false, false, true, false).stepAxles(-1).axles());
        assertEquals(4, new AxleAttributes(4, false, false, false, true, false).stepAxles(1).axles());
        assertEquals(3, new AxleAttributes(2, false, false, false, true, false).stepAxles(1).axles());
    }

    @Test
    void oldStylesMapOntoAttributes() {
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, false, false, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, false, false, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(1, true, false, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(2, true, false, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(3, true, false, true, true, false).axles()));
        assertTrue(AxleAttributes.isValid(new AxleAttributes(4, true, false, true, true, false).axles()));
    }

    @Test
    void axleOffsetsAreCentred() {
        assertArrayEquals(new float[] {-1f, 1f}, new AxleAttributes(2, true, false, true, true, false).axleOffsets());
        assertArrayEquals(new float[] {0f}, new AxleAttributes(1, false, false, false, true, false).axleOffsets());
    }

    @Test
    void withersChangeOnlyTheirOwnField() {
        AxleAttributes plain = new AxleAttributes(2, false, false, false, true, false);
        AxleAttributes fixed = new AxleAttributes(2, false, false, false, false, false);

        assertEquals(new AxleAttributes(2, true, false, false, true, false), plain.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, false, true, true, false), plain.withDriven(true));
        assertEquals(new AxleAttributes(2, true, false, false, false, false), fixed.withTwinTyres(true));
        assertEquals(new AxleAttributes(2, false, false, true, false, false), fixed.withDriven(true));
        assertFalse(fixed.withTwinTyres(true).steering());
        assertFalse(fixed.withDriven(true).steering());
    }

    @Test
    void onlyOneToFourAxlesAreValid() {
        assertFalse(AxleAttributes.isValid(0));
        assertTrue(AxleAttributes.isValid(1));
        assertTrue(AxleAttributes.isValid(4));
        assertFalse(AxleAttributes.isValid(5));
    }

    @Test
    void withSteeringChangesOnlySteering() {
        assertEquals(new AxleAttributes(2, true, false, true, false, false),
            new AxleAttributes(2, true, false, true, true, false).withSteering(false));
        assertEquals(new AxleAttributes(3, true, false, true, false, false),
            new AxleAttributes(2, true, false, true, false, false).stepAxles(1));
    }

    @Test
    void storedSteeringIsKept() {
        assertFalse(AxleAttributes.fromStored(5, true, false, false, false, false).steering());
    }

    @Test
    void defaultIsRigid() {
        assertFalse(AxleAttributes.DEFAULT.independent());
    }

    @Test
    void independentIsKeptByEveryOtherChange() {
        AxleAttributes independent = new AxleAttributes(2, false, false, false, true, false).withIndependent(true);

        assertEquals(new AxleAttributes(2, false, false, false, true, true), independent);
        assertTrue(independent.stepAxles(1).independent());
        assertTrue(independent.withTwinTyres(true).independent());
        assertTrue(independent.withDriven(true).independent());
        assertTrue(independent.withSteering(false).independent());
        assertTrue(AxleAttributes.fromStored(9, false, false, false, true, true).independent());
    }

    @Test
    void defaultIsChunky() {
        assertFalse(AxleAttributes.DEFAULT.roundTyres());
    }

    @Test
    void roundTyresAreKeptByEveryOtherChange() {
        AxleAttributes round = new AxleAttributes(2, false, false, false, true, false).withRoundTyres(true);

        assertEquals(new AxleAttributes(2, false, true, false, true, false), round);
        assertTrue(round.stepAxles(1).roundTyres());
        assertTrue(round.withTwinTyres(true).roundTyres());
        assertTrue(round.withDriven(true).roundTyres());
        assertTrue(round.withSteering(false).roundTyres());
        assertTrue(round.withIndependent(true).roundTyres());
        assertTrue(AxleAttributes.fromStored(9, false, true, false, true, false).roundTyres());
    }
}
