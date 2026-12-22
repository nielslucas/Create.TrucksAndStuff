package net.forshen.createtrucksandstuff.track;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import org.junit.jupiter.api.Test;

/** Every piece of road must have its ruts at the same distance from the middle, or they jump sideways at a join. */
class RutsWidthTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/track/dirt_wheel_ruts");
    private static final double MIDDLE = 0.5;
    /** The sides of a rut in blocks from the middle of the road, for a rut 16 px wide. */
    private static final double INNER_SIDE = 9.95 / 16;
    private static final double OUTER_SIDE = 25.95 / 16;
    private static final double TOLERANCE = 0.0001;

    @Test
    void straightAndDiagonalRutsAreEquallyWide() throws IOException {
        double diagonal = Math.sqrt(0.5);

        assertSides("z_ortho", 1, 0);
        assertSides("x_ortho", 0, 1);
        assertSides("diag", diagonal, -diagonal);
        assertSides("diag_2", diagonal, diagonal);
    }

    @Test
    void bendsMeetTheStraightRuts() {
        // 0.01 px apart, as in Create's own rails
        assertEquals((INNER_SIDE + OUTER_SIDE) / 2, RoadSlopes.RAIL_OFFSET, 0.02 / 16);
    }

    /** The earth under a straight slope is 3 blocks wide: a rut reaching past it would hang in the air. */
    @Test
    void slopeRutsEndAtTheSideOfTheEarth() throws IOException {
        List<double[][]> ruts = TruckFrameModelTest.readBoxes(MODELS.resolve("ascending.json"));

        assertEquals(2, ruts.size());
        assertEquals(-16, ruts.get(0)[0][0], TOLERANCE, "left outer side");
        assertEquals(8 - INNER_SIDE * 16, ruts.get(0)[1][0], TOLERANCE, "left inner side");
        assertEquals(8 + INNER_SIDE * 16, ruts.get(1)[0][0], TOLERANCE, "right inner side");
        assertEquals(32, ruts.get(1)[1][0], TOLERANCE, "right outer side");
    }

    /** Every corner lies on the inner or outer side of a rut, measured along the given sideways direction. */
    private static void assertSides(String model, double sidewaysX, double sidewaysZ) throws IOException {
        List<String> corners = Files.readAllLines(MODELS.resolve(model + ".obj"))
            .stream()
            .filter(line -> line.startsWith("v "))
            .toList();

        assertEquals(8, corners.size(), model);

        for (int index = 0; index < corners.size(); index++) {
            String[] parts = corners.get(index).split(" ");
            double offsetX = Double.parseDouble(parts[1]) - MIDDLE;
            double offsetZ = Double.parseDouble(parts[3]) - MIDDLE;
            double distance = Math.abs(offsetX * sidewaysX + offsetZ * sidewaysZ);
            double expected = Math.abs(distance - INNER_SIDE) < Math.abs(distance - OUTER_SIDE) ? INNER_SIDE : OUTER_SIDE;

            assertEquals(expected, distance, TOLERANCE, model + " corner " + index);
        }
    }
}
