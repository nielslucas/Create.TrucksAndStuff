package net.forshen.createtrucksandstuff.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * Create draws a curve's "tie" model once per segment; for wheel ruts it is the riser of a stepped road slope: a
 * standing face in the ruts texture under one rut, half a block tall, its top at y 0 (the code puts that on the rut), just in front of
 * the block edge (z 0) so a slab a player builds under the step does not flicker through it. The code draws one per
 * rut per step, along the block face.
 */
class RutsRiserModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/track/dirt_wheel_ruts");
    private static final double TOLERANCE = 0.001;

    @Test
    void oneRiserUnderTheRut() throws IOException {
        double[][] rut = TruckFrameModelTest.readBoxes(MODELS.resolve("segment_left.json")).getFirst();

        for (double[][] part : TruckFrameModelTest.readBoxes(MODELS.resolve("tie.json"))) {
            assertEquals(rut[0][0], part[0][0], TOLERANCE, "from x");
            assertEquals(rut[1][0], part[1][0], TOLERANCE, "to x");
        }
    }

    /** The code cuts the rut into block columns itself, so a segment is one block long and wears the whole texture. */
    @Test
    void segmentIsOneBlockLongWithTheWholeTexture() throws IOException {
        for (String name : List.of("segment_left.json", "segment_right.json")) {
            double[][] rut = TruckFrameModelTest.readBoxes(MODELS.resolve(name)).getFirst();
            String json = Files.readString(MODELS.resolve(name)).replaceAll("\\s", "");

            assertEquals(0, rut[0][2], TOLERANCE, name + " from z");
            assertEquals(16, rut[1][2], TOLERANCE, name + " to z");
            assertTrue(json.contains("\"uv\":[0,0,16,16]"), name + " up face uv");
        }
    }

    /**
     * The rut on the higher block ends on the edge (z 0) and the riser stands 0.1 px in front of it: a lip at the
     * rut's height closes that slit, or the top edge of a slab under the step shines through as a light line.
     */
    @Test
    void lipClosesTheSlitBetweenRiserAndRut() throws IOException {
        List<double[][]> lips = TruckFrameModelTest.readBoxes(MODELS.resolve("tie.json"))
            .stream()
            .filter(part -> part[0][1] == part[1][1])
            .toList();

        assertEquals(1, lips.size());
        assertEquals(0, lips.getFirst()[0][1], TOLERANCE, "at the top of the riser");
        assertEquals(-0.1, lips.getFirst()[0][2], TOLERANCE, "from the riser");
        assertEquals(0, lips.getFirst()[1][2], TOLERANCE, "to the edge, where the rut starts");
    }

    @Test
    void riserWearsTheRutsTexture() throws IOException {
        String riser = Files.readString(MODELS.resolve("tie.json")).replaceAll("\\s", "");
        String rut = Files.readString(MODELS.resolve("segment_left.json")).replaceAll("\\s", "");
        String rutsTexture = "\"ruts\":\"create_trucksandstuff:block/dirt_wheel_ruts\"";

        assertTrue(rut.contains(rutsTexture), "the rut's own texture");
        assertTrue(riser.contains(rutsTexture), "the riser names the same texture");
        assertTrue(riser.contains("\"texture\":\"#ruts\""), "and its face uses it");
        assertFalse(riser.contains("minecraft:block/dirt"), "not vanilla dirt");
    }

    @Test
    void risersStandHalfABlockBelowTheRutsInFrontOfTheEdge() throws IOException {
        List<double[][]> risers = TruckFrameModelTest.readBoxes(MODELS.resolve("tie.json"))
            .stream()
            .filter(part -> part[0][2] == part[1][2])
            .toList();

        assertEquals(1, risers.size());

        for (double[][] riser : risers) {
            assertEquals(-8, riser[0][1], TOLERANCE, "bottom");
            assertEquals(0, riser[1][1], TOLERANCE, "top");
            assertEquals(riser[0][2], riser[1][2], TOLERANCE, "a flat face");
            assertEquals(-0.1, riser[0][2], TOLERANCE, "just in front of the edge");
        }
    }
}
