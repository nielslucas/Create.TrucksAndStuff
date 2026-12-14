package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A truck bull bar is drawn facing north: 2 px chrome tubes at the back of the block (z 12..14), right in front of the
 * grille behind it. Tall, a crossbar and an upright with a tube on every side that does not join another bull bar; low,
 * the same over only the lower half with a tube always on top. Along the bottom row either a bottom tube or the thick
 * bumper bar. Seen from the front, the model's left is east and its right is west.
 */
class TruckBullBarModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block/truck_bull_bar");
    private static final double TOLERANCE = 0.01;
    private static final Map<String, Integer> FACING_ROTATIONS = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
    /** Each part's boxes as {from x, y, z, to x, y, z}. */
    private static final Map<String, double[][]> PART_BOXES = new LinkedHashMap<>();
    /** When each part shows, besides its facing. */
    private static final Map<String, String> PART_CONDITIONS = new LinkedHashMap<>();

    static {
        part("frame", "\"low\": \"false\"", new double[] {0, 7, 12, 16, 9, 14}, new double[] {7, 0, 12, 9, 16, 14});
        part("tube_up", "\"low\": \"false\", \"up\": \"false\"", new double[] {0, 14, 12, 16, 16, 14});
        part("tube_left", "\"low\": \"false\", \"left\": \"false\"", new double[] {14, 0, 12, 16, 16, 14});
        part("tube_right", "\"low\": \"false\", \"right\": \"false\"", new double[] {0, 0, 12, 2, 16, 14});
        part("low_frame", "\"low\": \"true\"", new double[] {7, 0, 12, 9, 8, 14});
        part("low_tube_up", "\"low\": \"true\"", new double[] {0, 6, 12, 16, 8, 14});
        part("low_tube_left", "\"low\": \"true\", \"left\": \"false\"", new double[] {14, 0, 12, 16, 8, 14});
        part("low_tube_right", "\"low\": \"true\", \"right\": \"false\"", new double[] {0, 0, 12, 2, 8, 14});
        part("tube_down", "\"down\": \"false\", \"bumper\": \"false\"", new double[] {0, 0, 12, 16, 2, 14});
        part("bumper", "\"down\": \"false\", \"bumper\": \"true\"", new double[] {0, 0, 9, 16, 4, 15});
    }

    private static void part(String name, String conditions, double[]... boxes) {
        PART_BOXES.put(name, boxes);
        PART_CONDITIONS.put(name, conditions);
    }

    @Test
    void eachPartHasItsBoxes() throws IOException {
        for (Map.Entry<String, double[][]> part : PART_BOXES.entrySet()) {
            assertBoxes(part.getKey(), part.getValue());
        }
    }

    @Test
    void singleIsTheTallFrameWithAllFourTubes() throws IOException {
        List<double[]> expected = new ArrayList<>();

        for (String part : List.of("frame", "tube_up", "tube_down", "tube_left", "tube_right")) {
            expected.addAll(List.of(PART_BOXES.get(part)));
        }

        assertBoxes("single", expected.toArray(double[][]::new));
    }

    @Test
    void blockstateShowsEachPartForEveryFacing() throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/truck_bull_bar.json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(40, parts.size());

        for (Map.Entry<String, Integer> facing : FACING_ROTATIONS.entrySet()) {
            for (Map.Entry<String, String> part : PART_CONDITIONS.entrySet()) {
                String when = "{\"when\": {\"facing\": \"" + facing.getKey() + "\", " + part.getValue() + "}";
                String apply = "\"apply\": {\"model\": \"create_trucksandstuff:block/truck_bull_bar/" + part.getKey()
                    + "\", \"y\": " + facing.getValue() + "}";

                assertTrue(parts.stream().anyMatch(line -> line.contains(when) && line.contains(apply)),
                    part.getKey() + " " + facing.getKey());
            }
        }
    }

    /**
     * Tubes overlap where they meet, in one plane. Every face takes its UV from its position (no "uv") and the tubes all
     * use one texture, so faces in one plane show the same texels and cannot flicker. Only the bumper's front has the
     * hazard stripes.
     */
    @Test
    void facesInOnePlaneShowTheSameTexels() throws IOException {
        for (String model : PART_BOXES.keySet()) {
            String json = Files.readString(MODELS.resolve(model + ".json"));

            assertFalse(json.contains("\"uv\""), model + " has a fixed uv");
        }

        for (String model : PART_BOXES.keySet()) {
            if (model.equals("bumper")) {
                continue;
            }

            String json = Files.readString(MODELS.resolve(model + ".json"));

            assertFalse(json.contains("#stripes") || json.contains("#steel"), model + " is not all #tube");
        }

        String bumper = Files.readString(MODELS.resolve("bumper.json"));

        assertTrue(bumper.contains("\"north\": {\"texture\": \"#stripes\"}"), "bumper front");
        assertFalse(bumper.contains("#tube"), "bumper has a tube face");
    }

    private static void assertBoxes(String model, double[][] expected) throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

        assertEquals(expected.length, boxes.size(), model + " box count");

        for (int index = 0; index < expected.length; index++) {
            double[] box = expected[index];

            assertArrayEquals(new double[] {box[0], box[1], box[2]}, boxes.get(index)[0], TOLERANCE, model + " from " + index);
            assertArrayEquals(new double[] {box[3], box[4], box[5]}, boxes.get(index)[1], TOLERANCE, model + " to " + index);
        }
    }
}
