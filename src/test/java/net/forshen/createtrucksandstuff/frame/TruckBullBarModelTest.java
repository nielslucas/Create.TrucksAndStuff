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
 * A truck bull bar is drawn facing north: 2 px chrome tubes at the back of the block, in front of the grille behind it.
 * The outer tubes and the bumper run back to the block behind (z 16), so the bar is fixed to it; the crossbar and the
 * upright stand 2 px off it (z 12..14). Tall, a crossbar and an upright with a tube on every side that does not join
 * another bull bar; low,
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
    /** When each part shows, besides its facing: one condition, or several of which one must hold. */
    private static final Map<String, List<String>> PART_CONDITIONS = new LinkedHashMap<>();
    private static final String NO_BUMPER_HERE_DOWN = "\"down\": \"true\"";
    private static final String NO_BUMPER_HERE_OFF = "\"bumper\": \"false\"";

    static {
        part("frame", List.of("\"low\": \"false\""),
            new double[] {0, 7, 12, 16, 9, 14}, new double[] {7, 4, 12, 9, 16, 14});
        part("tube_up", List.of("\"low\": \"false\", \"up\": \"false\""), new double[] {0, 14, 12, 16, 16, 16});
        part("tube_left", List.of("\"low\": \"false\", \"left\": \"false\""), new double[] {14, 4, 12, 16, 16, 16});
        part("tube_right", List.of("\"low\": \"false\", \"right\": \"false\""), new double[] {0, 4, 12, 2, 16, 16});
        part("low_frame", List.of("\"low\": \"true\""), new double[] {7, 4, 12, 9, 8, 14});
        part("low_tube_up", List.of("\"low\": \"true\""), new double[] {0, 6, 12, 16, 8, 16});
        part("low_tube_left", List.of("\"low\": \"true\", \"left\": \"false\""), new double[] {14, 4, 12, 16, 8, 16});
        part("low_tube_right", List.of("\"low\": \"true\", \"right\": \"false\""), new double[] {0, 4, 12, 2, 8, 16});
        part("foot_upright", List.of(NO_BUMPER_HERE_DOWN, NO_BUMPER_HERE_OFF), new double[] {7, 0, 12, 9, 4, 14});
        part("foot_left", List.of("\"left\": \"false\", " + NO_BUMPER_HERE_DOWN, "\"left\": \"false\", " + NO_BUMPER_HERE_OFF),
            new double[] {14, 0, 12, 16, 4, 16});
        part("foot_right",
            List.of("\"right\": \"false\", " + NO_BUMPER_HERE_DOWN, "\"right\": \"false\", " + NO_BUMPER_HERE_OFF),
            new double[] {0, 0, 12, 2, 4, 16});
        part("tube_down", List.of("\"down\": \"false\", \"bumper\": \"false\""), new double[] {0, 0, 12, 16, 2, 16});
        part("bumper", List.of("\"down\": \"false\", \"bumper\": \"true\""), new double[] {0, 0, 9, 16, 4, 16});
    }

    private static void part(String name, List<String> conditions, double[]... boxes) {
        PART_BOXES.put(name, boxes);
        PART_CONDITIONS.put(name, conditions);
    }

    /** The blockstate's "when" for a part: its facing plus its condition, or an OR over its conditions. */
    private static String when(String facing, List<String> conditions) {
        if (conditions.size() == 1) {
            return "{\"when\": {\"facing\": \"" + facing + "\", " + conditions.getFirst() + "}";
        }

        List<String> alternatives = conditions.stream()
            .map(condition -> "{\"facing\": \"" + facing + "\", " + condition + "}")
            .toList();

        return "{\"when\": {\"OR\": [" + String.join(", ", alternatives) + "]}";
    }

    /** Whether a part can show on a bottom-row block with the bumper on. */
    private static boolean showsWithBumper(List<String> conditions) {
        return conditions.stream()
            .anyMatch(condition -> !condition.contains(NO_BUMPER_HERE_DOWN) && !condition.contains(NO_BUMPER_HERE_OFF));
    }

    @Test
    void eachPartHasItsBoxes() throws IOException {
        for (Map.Entry<String, double[][]> part : PART_BOXES.entrySet()) {
            assertBoxes(part.getKey(), part.getValue());
        }
    }

    /** The user saw an air gap between the bar and the grille: the outer tubes and the bumper close it. */
    @Test
    void outerTubesAndBumperReachTheBlockBehind() {
        for (String part : List.of("tube_up", "tube_left", "tube_right", "low_tube_up", "low_tube_left", "low_tube_right",
            "foot_left", "foot_right", "tube_down", "bumper")) {
            for (double[] box : PART_BOXES.get(part)) {
                assertEquals(16, box[5], TOLERANCE, part + " back");
            }
        }

        for (String part : List.of("frame", "low_frame", "foot_upright")) {
            for (double[] box : PART_BOXES.get(part)) {
                assertEquals(14, box[5], TOLERANCE, part + " back");
            }
        }
    }

    @Test
    void singleIsTheTallFrameWithAllFourTubes() throws IOException {
        List<double[]> expected = new ArrayList<>();

        for (String part : List.of("frame", "tube_up", "tube_down", "tube_left", "tube_right", "foot_upright", "foot_left",
            "foot_right")) {
            expected.addAll(List.of(PART_BOXES.get(part)));
        }

        assertBoxes("single", expected.toArray(double[][]::new));
    }

    @Test
    void blockstateShowsEachPartForEveryFacing() throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/truck_bull_bar.json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(52, parts.size());

        for (Map.Entry<String, Integer> facing : FACING_ROTATIONS.entrySet()) {
            for (Map.Entry<String, List<String>> part : PART_CONDITIONS.entrySet()) {
                String when = when(facing.getKey(), part.getValue());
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

    /**
     * The bumper's ends and bottom are steel, the tubes chrome: a tube face in the plane of a bumper face would flicker.
     * So on a bottom row with the bumper, no tube reaches into the bumper's 4 px; there the tubes start on top of it, and
     * the 4 px feet below show only where there is no bumper.
     */
    @Test
    void noTubeReachesIntoTheBumper() {
        for (Map.Entry<String, List<String>> part : PART_CONDITIONS.entrySet()) {
            if (part.getKey().equals("bumper") || !showsWithBumper(part.getValue())) {
                continue;
            }

            for (double[] box : PART_BOXES.get(part.getKey())) {
                assertTrue(box[1] >= 4, part.getKey() + " reaches into the bumper");
            }
        }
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
