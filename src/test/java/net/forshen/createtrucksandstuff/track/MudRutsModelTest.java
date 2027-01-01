package net.forshen.createtrucksandstuff.track;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The mud ruts lie where the dirt ruts lie, with a raised edge that the mesh of a bend can draw. */
class MudRutsModelTest {
    private static final Path TRACKS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/track");
    private static final Path MUD = TRACKS.resolve("mud_wheel_ruts");
    private static final Path DIRT = TRACKS.resolve("dirt_wheel_ruts");
    private static final Path DATA = Path.of("src/main/resources/data");
    private static final double EDGE_HEIGHT = 1.5 / 16;
    private static final double INNER_SIDE = 9.95 / 16;
    private static final double OUTER_SIDE = 25.95 / 16;
    private static final double TOLERANCE = 0.0001;

    /** GridClip drops upright faces, so an upright side would be missing in bends. */
    @ParameterizedTest
    @ValueSource(strings = {"z_ortho", "x_ortho", "diag", "diag_2", "segment_left", "segment_right", "ascending_ruts"})
    void everyFaceLooksUp(String model) throws IOException {
        List<double[][]> faces = faces(model);

        assertFalse(faces.isEmpty());

        for (double[][] face : faces) {
            assertTrue(upwards(face) > 0.1, model + " has an upright or upside-down face");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"z_ortho", "x_ortho", "diag", "diag_2", "segment_left", "segment_right"})
    void edgesAreRaised(String model) throws IOException {
        List<Double> heights = faces(model).stream().flatMap(Stream::of).map(corner -> corner[1]).toList();
        double lowest = heights.stream().min(Double::compare).orElseThrow();
        double highest = heights.stream().max(Double::compare).orElseThrow();

        assertEquals(EDGE_HEIGHT, highest - lowest, TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource({"z_ortho, 1, 0", "x_ortho, 0, 1", "diag, 1, -1", "diag_2, 1, 1"})
    void liesWhereTheDirtRutsLie(String model, double sidewaysX, double sidewaysZ) throws IOException {
        double length = Math.hypot(sidewaysX, sidewaysZ);
        List<Double> distances = faces(model).stream()
            .flatMap(Stream::of)
            .map(corner -> Math.abs((corner[0] - 0.5) * sidewaysX + (corner[2] - 0.5) * sidewaysZ) / length)
            .toList();

        assertEquals(INNER_SIDE, distances.stream().min(Double::compare).orElseThrow(), TOLERANCE);
        assertEquals(OUTER_SIDE, distances.stream().max(Double::compare).orElseThrow(), TOLERANCE);
    }

    @Test
    void hasEveryShapeInItsOwnTexture() throws IOException {
        try (Stream<Path> files = Files.list(DIRT)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                if (file.getFileName().toString().startsWith("ascending_fill")) {
                    continue;
                }

                String model = Files.readString(MUD.resolve(file.getFileName()));

                assertTrue(model.contains("create_trucksandstuff:block/mud_wheel_ruts"), file + " without mud");
                assertFalse(model.contains("block/dirt_wheel_ruts"), file + " with the dirt texture");
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"create/tags/block/tracks", "create/tags/item/tracks", "create/tags/block/girdable_tracks",
        "c/tags/block/relocation_not_supported", "minecraft/tags/block/mineable/shovel"})
    void isInEveryTagOfTheDirtRuts(String tag) throws IOException {
        String json = Files.readString(DATA.resolve(tag + ".json"));

        assertTrue(json.contains("\"create_trucksandstuff:dirt_wheel_ruts\""));
        assertTrue(json.contains("\"create_trucksandstuff:mud_wheel_ruts\""));
    }

    /** The corners of every face of an OBJ model, in blocks. */
    private static List<double[][]> faces(String model) throws IOException {
        List<double[]> vertices = new ArrayList<>();
        List<double[][]> faces = new ArrayList<>();

        for (String line : Files.readAllLines(MUD.resolve(model + ".obj"))) {
            String[] parts = line.split(" ");

            if (parts[0].equals("v")) {
                vertices.add(new double[] {Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3])});
            }

            if (parts[0].equals("f")) {
                faces.add(Stream.of(parts)
                    .skip(1)
                    .map(corner -> vertices.get(Integer.parseInt(corner.split("/")[0]) - 1))
                    .toArray(double[][]::new));
            }
        }

        return faces;
    }

    /** How far the face looks up: 1 is flat on the ground, 0 upright. */
    private static double upwards(double[][] face) {
        double[] first = subtract(face[1], face[0]);
        double[] second = subtract(face[2], face[0]);
        double normalX = first[1] * second[2] - first[2] * second[1];
        double normalY = first[2] * second[0] - first[0] * second[2];
        double normalZ = first[0] * second[1] - first[1] * second[0];

        return normalY / Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
    }

    private static double[] subtract(double[] from, double[] other) {
        return new double[] {from[0] - other[0], from[1] - other[1], from[2] - other[2]};
    }
}
