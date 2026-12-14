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
 * A truck bull bar is drawn facing north: 2 px chrome tubes at the back of the block, 2 px in front of the block behind
 * it (z 12..14). Tall, a crossbar and an upright with a tube on every side that does not join another bull bar; low,
 * the same over only the lower half with a tube always on top. Along the bottom row either a bottom tube or the thick
 * bumper bar, which runs back to the block behind. Short struts hold the frame to what is behind it, 2 px to a block,
 * through to a Truck Grille panel at the back of the block behind: on both edges of every block, joined or not, where
 * a tube runs along that edge at its top or its bottom. Seen from the front, the model's left is east and its right
 * is west.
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
    /** A Truck Grille panel sits at the back of its own block: its front lies 11 px into the block behind. */
    private static final double PANEL_BACK = 16 + 11;

    static {
        part("frame", List.of("\"low\": \"false\""),
            new double[] {0, 7, 12, 16, 9, 14}, new double[] {7, 4, 12, 9, 16, 14});
        part("tube_up", List.of("\"low\": \"false\", \"up\": \"false\""), new double[] {0, 14, 12, 16, 16, 14});
        part("tube_left", List.of("\"low\": \"false\", \"left\": \"false\""), new double[] {14, 4, 12, 16, 16, 14});
        part("tube_right", List.of("\"low\": \"false\", \"right\": \"false\""), new double[] {0, 4, 12, 2, 16, 14});
        part("low_frame", List.of("\"low\": \"true\""), new double[] {7, 4, 12, 9, 8, 14});
        part("low_tube_up", List.of("\"low\": \"true\""), new double[] {0, 6, 12, 16, 8, 14});
        part("low_tube_left", List.of("\"low\": \"true\", \"left\": \"false\""), new double[] {14, 4, 12, 16, 8, 14});
        part("low_tube_right", List.of("\"low\": \"true\", \"right\": \"false\""), new double[] {0, 4, 12, 2, 8, 14});
        part("foot_upright", List.of(NO_BUMPER_HERE_DOWN, NO_BUMPER_HERE_OFF), new double[] {7, 0, 12, 9, 4, 14});
        part("foot_left", List.of("\"left\": \"false\", " + NO_BUMPER_HERE_DOWN, "\"left\": \"false\", " + NO_BUMPER_HERE_OFF),
            new double[] {14, 0, 12, 16, 4, 14});
        part("foot_right",
            List.of("\"right\": \"false\", " + NO_BUMPER_HERE_DOWN, "\"right\": \"false\", " + NO_BUMPER_HERE_OFF),
            new double[] {0, 0, 12, 2, 4, 14});
        part("tube_down", List.of("\"down\": \"false\", \"bumper\": \"false\""), new double[] {0, 0, 12, 16, 2, 14});
        part("bumper", List.of("\"down\": \"false\", \"bumper\": \"true\""), new double[] {0, 0, 9, 16, 4, 16});
        // the user: an inner corner, where a narrower part of the bar meets a wider one, missed its 2 by 2 corner
        part("inner_up_left", List.of("\"low\": \"false\", \"inner_up_left\": \"true\""),
            new double[] {14, 14, 12, 16, 16, 14});
        part("inner_up_right", List.of("\"low\": \"false\", \"inner_up_right\": \"true\""),
            new double[] {0, 14, 12, 2, 16, 14});
        part("inner_down_left", List.of(NO_BUMPER_HERE_DOWN + ", \"inner_down_left\": \"true\""),
            new double[] {14, 0, 12, 16, 2, 14});
        part("inner_down_right", List.of(NO_BUMPER_HERE_DOWN + ", \"inner_down_right\": \"true\""),
            new double[] {0, 0, 12, 2, 2, 14});

        // the user: struts on both edges of every block with something behind it, also where it joins another bull bar,
        // wherever a tube runs along that edge: the top tube, a side tube, or the bottom tube
        for (String mount : List.of("block", "panel")) {
            String suffix = mount.equals("panel") ? "_panel" : "";
            String mountCondition = ", \"mount\": \"" + mount + "\"";
            double back = mount.equals("panel") ? PANEL_BACK : 16;

            part("strut_top_left" + suffix, List.of("\"low\": \"false\", \"up\": \"false\"" + mountCondition),
                new double[] {14, 14, 14, 16, 16, back});
            part("strut_top_right" + suffix, List.of("\"low\": \"false\", \"up\": \"false\"" + mountCondition),
                new double[] {0, 14, 14, 2, 16, back});
            part("strut_low_top_left" + suffix, List.of("\"low\": \"true\"" + mountCondition),
                new double[] {14, 6, 14, 16, 8, back});
            part("strut_low_top_right" + suffix, List.of("\"low\": \"true\"" + mountCondition),
                new double[] {0, 6, 14, 2, 8, back});
            part("strut_bottom_left" + suffix,
                List.of("\"left\": \"false\", " + NO_BUMPER_HERE_DOWN + mountCondition,
                    "\"down\": \"false\", " + NO_BUMPER_HERE_OFF + mountCondition),
                new double[] {14, 0, 14, 16, 2, back});
            part("strut_bottom_right" + suffix,
                List.of("\"right\": \"false\", " + NO_BUMPER_HERE_DOWN + mountCondition,
                    "\"down\": \"false\", " + NO_BUMPER_HERE_OFF + mountCondition),
                new double[] {0, 0, 14, 2, 2, back});
        }

        part("strut_bumper_left_panel", List.of("\"down\": \"false\", \"bumper\": \"true\", \"mount\": \"panel\""),
            new double[] {14, 0, 16, 16, 2, PANEL_BACK});
        part("strut_bumper_right_panel", List.of("\"down\": \"false\", \"bumper\": \"true\", \"mount\": \"panel\""),
            new double[] {0, 0, 16, 2, 2, PANEL_BACK});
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

    /** The user wants the frame to stand off the block behind it, held by struts only. */
    @Test
    void tubesStandOffAndOnlyTheStrutsAndBumperReachBack() {
        for (Map.Entry<String, double[][]> part : PART_BOXES.entrySet()) {
            String name = part.getKey();
            double expectedBack = 14;

            if (name.equals("bumper") || name.startsWith("strut_") && !name.endsWith("_panel")) {
                expectedBack = 16;
            }

            if (name.startsWith("strut_") && name.endsWith("_panel")) {
                expectedBack = PANEL_BACK;
            }

            for (double[] box : part.getValue()) {
                assertEquals(expectedBack, box[5], TOLERANCE, name + " back");
            }
        }
    }

    /** A strut is a 2 by 2 tube on the left or right edge of the block, at its top or its bottom. */
    @Test
    void eachStrutSitsOnAnEdgeOfTheBlock() {
        for (Map.Entry<String, double[][]> part : PART_BOXES.entrySet()) {
            if (!part.getKey().startsWith("strut_")) {
                continue;
            }

            double[] box = part.getValue()[0];
            double side = part.getKey().contains("_left") ? 14 : 0;
            double height = 0;

            if (part.getKey().contains("_top_")) {
                height = 14;
            }

            if (part.getKey().contains("low_top")) {
                height = 6;
            }

            assertEquals(side, box[0], TOLERANCE, part.getKey() + " x");
            assertEquals(height, box[1], TOLERANCE, part.getKey() + " y");
            assertEquals(2, box[3] - box[0], TOLERANCE, part.getKey() + " width");
            assertEquals(2, box[4] - box[1], TOLERANCE, part.getKey() + " height");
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

        assertEquals(FACING_ROTATIONS.size() * PART_CONDITIONS.size(), parts.size());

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

    /** The tubes have a texture of their own (the Blast Furnace's dark stone), not the grille's rim. */
    @Test
    void tubesUseTheBullBarsOwnTexture() throws IOException {
        for (String model : PART_BOXES.keySet()) {
            if (model.equals("bumper")) {
                continue;
            }

            String json = Files.readString(MODELS.resolve(model + ".json"));

            assertTrue(json.contains("\"tube\": \"create_trucksandstuff:block/truck_bull_bar_tube\""), model + " tube texture");
            assertFalse(json.contains("block/truck_grille"), model + " uses a grille texture");
        }
    }

    /**
     * The bumper's ends and bottom are steel, the tubes stone: a tube face in the plane of a bumper face would flicker.
     * So on a bottom row with the bumper, no tube reaches into the bumper's 4 px; there the tubes start on top of it, and
     * the 4 px feet below show only where there is no bumper. The struts to a panel run on behind the bumper (z 16 on).
     */
    @Test
    void noTubeReachesIntoTheBumper() {
        for (Map.Entry<String, List<String>> part : PART_CONDITIONS.entrySet()) {
            if (part.getKey().equals("bumper") || !showsWithBumper(part.getValue())) {
                continue;
            }

            for (double[] box : PART_BOXES.get(part.getKey())) {
                assertTrue(box[1] >= 4 || box[2] >= 16, part.getKey() + " reaches into the bumper");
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
