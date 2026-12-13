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
 * A truck grille is drawn facing north: against the block behind it (south) a dark back plate with eight chrome slats
 * of 1 px standing in front of it, and, on every side that does not join another grille, a chrome rim strip that stands
 * 2 px out of the slats. Seen from the front, the model's left is east and its right is west.
 */
class TruckGrilleModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block/truck_grille");
    private static final double TOLERANCE = 0.01;
    private static final Map<String, Integer> FACING_ROTATIONS = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
    private static final List<String> SIDES = List.of("up", "down", "left", "right");
    private static final List<String> RIMS = List.of("rim_up", "rim_down", "rim_left", "rim_right");

    @Test
    void slatsStandInFrontOfABackPlate() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve("panel.json"));

        assertEquals(9, boxes.size());
        assertArrayEquals(new double[] {0, 0, 15}, boxes.getFirst()[0], TOLERANCE, "back plate from");
        assertArrayEquals(new double[] {16, 16, 16}, boxes.getFirst()[1], TOLERANCE, "back plate to");

        for (int slat = 0; slat < 8; slat++) {
            double[][] box = boxes.get(slat + 1);

            assertArrayEquals(new double[] {2 * slat + 1, 0, 13}, box[0], TOLERANCE, "slat " + slat + " from");
            assertArrayEquals(new double[] {2 * slat + 2, 16, 15}, box[1], TOLERANCE, "slat " + slat + " to");
        }
    }

    @Test
    void eachRimIsAStripOnItsSide() throws IOException {
        assertOneBox("rim_up", new double[] {0, 14, 11}, new double[] {16, 16, 16});
        assertOneBox("rim_down", new double[] {0, 0, 11}, new double[] {16, 2, 16});
        assertOneBox("rim_left", new double[] {14, 0, 11}, new double[] {16, 16, 16});
        assertOneBox("rim_right", new double[] {0, 0, 11}, new double[] {2, 16, 16});
    }

    /**
     * Faces in one plane flicker unless they show the same texels. The rims overlap in the corners and the outer slat's
     * side lies in the plane of the left rim's side, so every face takes its UV from its position (no "uv"): faces in
     * one plane with the same texture then show the same texels. Chrome faces that can share a plane use #rim; the back
     * plate's sides and the slats' ends are always hidden and left out, and so are the rims' backs, behind the plate.
     */
    @Test
    void facesInOnePlaneShowTheSameTexels() throws IOException {
        List<String> panel = elementLines("panel");

        for (String model : List.of("panel", "rim_up", "rim_down", "rim_left", "rim_right", "single")) {
            assertFalse(Files.readString(MODELS.resolve(model + ".json")).contains("\"uv\""), model + " has a fixed uv");
        }

        for (String side : List.of("east", "west", "up", "down")) {
            assertFalse(panel.getFirst().contains("\"" + side + "\":"), "back plate " + side);
        }

        for (String slat : panel.subList(1, panel.size())) {
            assertFalse(slat.contains("\"up\":") || slat.contains("\"down\":"), "slat end");
            assertTrue(slat.contains("\"east\": {\"texture\": \"#rim\"}"), "slat side");
        }

        for (String rim : RIMS) {
            String line = elementLines(rim).getFirst();

            assertFalse(line.contains("\"south\":"), rim + " back");
            assertFalse(line.contains("#slat") || line.contains("#back"), rim + " not all #rim");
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

    private static List<String> elementLines(String model) throws IOException {
        return Files.readAllLines(MODELS.resolve(model + ".json")).stream()
            .filter(line -> line.contains("\"from\""))
            .toList();
    }

    private static void assertOneBox(String model, double[] from, double[] to) throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

        assertEquals(1, boxes.size(), model);
        assertArrayEquals(from, boxes.getFirst()[0], TOLERANCE, model + " from");
        assertArrayEquals(to, boxes.getFirst()[1], TOLERANCE, model + " to");
    }
}
