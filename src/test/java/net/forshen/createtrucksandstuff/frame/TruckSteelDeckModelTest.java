package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The Truck Steel Deck is the Truck Flatbed with a steel plate on top: the same generated models, only the top texture
 * differs. Its Corner and Step are OBJ meshes in the shared steel_deck folder, drawn for one facing and turned in the
 * blockstate: the corner for facing north (the north-east corner cut off, the triangle with z >= x stays), the step
 * for facing south (downhill toward +z).
 */
class TruckSteelDeckModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block");
    private static final Path BLOCKSTATES = Path.of("src/main/resources/assets/create_trucksandstuff/blockstates");
    private static final Path MESHES = MODELS.resolve("steel_deck");
    private static final List<String> MESH_NAMES = List.of("corner_bottom", "corner_top", "step_body", "step_side_left",
        "step_side_right");
    private static final double TOLERANCE = 0.01;

    @Test
    void deckUsesSteelTop() throws IOException {
        List<Path> models = jsonFiles(MODELS.resolve("truck_steel_deck"));

        assertFalse(models.isEmpty());

        for (Path model : models) {
            String text = Files.readString(model);

            assertTrue(text.contains("\"create_trucksandstuff:block/truck_steel_deck_top\""), model.toString());
            assertFalse(text.contains("truck_flatbed_top"), model.toString());
        }
    }

    @Test
    void meshesStayInsideTheBlock() throws IOException {
        for (String mesh : MESH_NAMES) {
            List<double[]> vertices = vertices(mesh);

            assertFalse(vertices.isEmpty(), mesh);

            for (double[] vertex : vertices) {
                for (double coordinate : vertex) {
                    assertTrue(coordinate >= -TOLERANCE && coordinate <= 16 + TOLERANCE, mesh + " " + coordinate);
                }
            }
        }
    }

    @Test
    void cornerLeavesTheCutCornerEmpty() throws IOException {
        for (String mesh : List.of("corner_bottom", "corner_top")) {
            for (double[] vertex : vertices(mesh)) {
                assertTrue(vertex[2] >= vertex[0] - TOLERANCE, mesh + " vertex in the cut corner");
            }
        }
    }

    @Test
    void cornerPlateIsAtItsHalf() throws IOException {
        assertHeights("corner_bottom", 0, 4);
        assertHeights("corner_top", 12, 16);
    }

    // the top-half plate for the first 4 px, then a 45 degree slope down to the bottom-half plate at the back
    @Test
    void stepDropsFromTopHalfToBottomHalf() throws IOException {
        List<double[]> vertices = vertices("step_body");

        for (double[] vertex : vertices) {
            double top = vertex[2] <= 4 ? 16 : 16 - (vertex[2] - 4);

            assertTrue(vertex[1] <= top + TOLERANCE && vertex[1] >= top - 4 - TOLERANCE,
                "step vertex off the profile at z " + vertex[2] + " y " + vertex[1]);
        }

        assertTrue(hasVertexAt(vertices, 0, 16), "front top");
        assertTrue(hasVertexAt(vertices, 4, 16), "slope start");
        assertTrue(hasVertexAt(vertices, 16, 4), "back top");
        assertTrue(hasVertexAt(vertices, 16, 0), "back bottom");
    }

    // from a bottom-half deck in the block above (y 16-20) in one 45 degree slope down to the bottom-half plate (y 0-4)
    @Test
    void raisedStepDropsFromTheBlockAboveToBottomHalf() throws IOException {
        List<double[]> vertices = vertices("raised_step_body");

        assertFalse(vertices.isEmpty());

        for (double[] vertex : vertices) {
            double top = 20 - vertex[2];

            assertTrue(vertex[0] >= -TOLERANCE && vertex[0] <= 16 + TOLERANCE, "x " + vertex[0]);
            assertTrue(vertex[1] <= top + TOLERANCE && vertex[1] >= top - 4 - TOLERANCE,
                "raised step vertex off the profile at z " + vertex[2] + " y " + vertex[1]);
        }

        assertTrue(hasVertexAt(vertices, 0, 20), "front top");
        assertTrue(hasVertexAt(vertices, 0, 16), "front bottom");
        assertTrue(hasVertexAt(vertices, 16, 4), "back top");
        assertTrue(hasVertexAt(vertices, 16, 0), "back bottom");
    }

    @Test
    void stepSidesAreAtTheBlockSides() throws IOException {
        for (String step : List.of("step", "raised_step")) {
            List<double[]> left = vertices(step + "_side_left");
            List<double[]> right = vertices(step + "_side_right");

            assertFalse(left.isEmpty() || right.isEmpty(), step);

            for (double[] vertex : left) {
                assertEquals(16, vertex[0], TOLERANCE, step + ": left side (looking downhill +z) is at x 16");
            }

            for (double[] vertex : right) {
                assertEquals(0, vertex[0], TOLERANCE, step + ": right side is at x 0");
            }
        }
    }

    @Test
    void cornerBlockstateHasEveryFacingAndHalf() throws IOException {
        for (String corner : List.of("truck_steel_deck_corner", "industrial_truck_steel_deck_corner")) {
            String blockstate = Files.readString(BLOCKSTATES.resolve(corner + ".json"));

            assertEquals(8, count(blockstate, "\"facing=[a-z]+,half=(bottom|top)\""), corner);
        }
    }

    @Test
    void stepBlockstateDrawsSidesOnlyWhereNotJoined() throws IOException {
        for (String step : List.of("truck_steel_deck_step", "industrial_truck_steel_deck_step", "truck_steel_deck_raised_step",
            "industrial_truck_steel_deck_raised_step")) {
            String blockstate = Files.readString(BLOCKSTATES.resolve(step + ".json")).replaceAll("\\s+", "");

            assertEquals(4, count(blockstate, "\"when\":\\{\"facing\":\"[a-z]+\"},\"apply\":\\{\"model\":\"[^\"]+/body\""), step);
            assertEquals(4, count(blockstate, "\"when\":\\{\"facing\":\"[a-z]+\",\"left\":\"false\"},\"apply\":\\{\"model\":\"[^\"]+/side_left\""), step);
            assertEquals(4, count(blockstate, "\"when\":\\{\"facing\":\"[a-z]+\",\"right\":\"false\"},\"apply\":\\{\"model\":\"[^\"]+/side_right\""), step);
        }
    }

    static List<Path> jsonFiles(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }

        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(path -> path.toString().endsWith(".json")).toList();
        }
    }

    // the mesh's vertices in pixels (OBJ counts in blocks)
    private static List<double[]> vertices(String mesh) throws IOException {
        Path file = MESHES.resolve(mesh + ".obj");
        List<double[]> vertices = new ArrayList<>();

        if (!Files.exists(file)) {
            return vertices;
        }

        for (String line : Files.readAllLines(file)) {
            if (!line.startsWith("v ")) {
                continue;
            }

            String[] parts = line.trim().split("\\s+");

            vertices.add(new double[] {
                Double.parseDouble(parts[1]) * 16, Double.parseDouble(parts[2]) * 16, Double.parseDouble(parts[3]) * 16
            });
        }

        return vertices;
    }

    private static void assertHeights(String mesh, double bottom, double top) throws IOException {
        List<double[]> vertices = vertices(mesh);

        assertFalse(vertices.isEmpty(), mesh);

        for (double[] vertex : vertices) {
            assertTrue(Math.abs(vertex[1] - bottom) < TOLERANCE || Math.abs(vertex[1] - top) < TOLERANCE, mesh + " y " + vertex[1]);
        }
    }

    private static boolean hasVertexAt(List<double[]> vertices, double z, double y) {
        return vertices.stream().anyMatch(vertex -> Math.abs(vertex[2] - z) < TOLERANCE && Math.abs(vertex[1] - y) < TOLERANCE);
    }

    private static int count(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        int found = 0;

        while (matcher.find()) {
            found++;
        }

        return found;
    }
}
