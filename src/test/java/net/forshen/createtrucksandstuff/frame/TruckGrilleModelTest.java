package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * A truck grille is drawn facing north: a slat panel against the block behind it (south) and, on every side that does
 * not join another grille, a chrome rim strip that stands 1 px out of the slats. Seen from the front, the model's left
 * is east and its right is west.
 */
class TruckGrilleModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block/truck_grille");
    private static final double TOLERANCE = 0.01;
    private static final Map<String, Integer> FACING_ROTATIONS = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
    private static final List<String> SIDES = List.of("up", "down", "left", "right");

    @Test
    void panelFillsTheBackOfTheBlock() throws IOException {
        assertOneBox("panel", new double[] {0, 0, 13}, new double[] {16, 16, 16});
    }

    @Test
    void eachRimIsAStripOnItsSide() throws IOException {
        assertOneBox("rim_up", new double[] {0, 14, 12}, new double[] {16, 16, 16});
        assertOneBox("rim_down", new double[] {0, 0, 12}, new double[] {16, 2, 16});
        assertOneBox("rim_left", new double[] {14, 0, 12}, new double[] {16, 16, 16});
        assertOneBox("rim_right", new double[] {0, 0, 12}, new double[] {2, 16, 16});
    }

    /**
     * The panel's sides lie in the same planes as the rims' outer faces, and its back in the same plane as theirs: with
     * two faces in one plane they flicker. The panel's sides are always hidden (under a rim or against the next grille),
     * and its back covers the rims' backs, so each plane has one face.
     */
    @Test
    void noTwoFacesShareAPlane() throws IOException {
        String panel = Files.readString(MODELS.resolve("panel.json"));

        for (String side : List.of("east", "west", "up", "down")) {
            assertFalse(panel.contains("\"" + side + "\":"), "panel " + side);
        }

        for (String rim : List.of("rim_up", "rim_down", "rim_left", "rim_right")) {
            assertFalse(Files.readString(MODELS.resolve(rim + ".json")).contains("\"south\":"), rim + " back");
        }
    }

    @Test
    void blockstateShowsThePanelAndEveryOpenRim() throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/truck_grille.json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(20, parts.size());

        for (Map.Entry<String, Integer> facing : FACING_ROTATIONS.entrySet()) {
            String when = "\"facing\": \"" + facing.getKey() + "\"";
            String rotation = "\"y\": " + facing.getValue();

            assertTrue(parts.stream().anyMatch(part -> part.contains("{\"when\": {" + when + "}")
                && part.contains("truck_grille/panel\"") && part.contains(rotation)), "panel " + facing.getKey());

            for (String side : SIDES) {
                assertTrue(parts.stream().anyMatch(part -> part.contains(when) && part.contains("\"" + side + "\": \"false\"")
                    && part.contains("truck_grille/rim_" + side + "\"") && part.contains(rotation)),
                    "rim " + side + " " + facing.getKey());
            }
        }
    }

    private static void assertOneBox(String model, double[] from, double[] to) throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

        assertEquals(1, boxes.size(), model);
        assertArrayEquals(from, boxes.getFirst()[0], TOLERANCE, model + " from");
        assertArrayEquals(to, boxes.getFirst()[1], TOLERANCE, model + " to");
    }
}
