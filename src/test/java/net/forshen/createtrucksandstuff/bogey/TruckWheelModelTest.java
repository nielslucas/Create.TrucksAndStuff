package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The truck tyres must be round and stand on the wheel ruts, and the drive shafts must meet the differentials. Reads the block
 * models (one element per line) and the tyre meshes (OBJ, in blocks) as text and compares them in model pixels.
 */
class TruckWheelModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block");
    private static final Path RUTS_MODEL = MODELS.resolve("track/dirt_wheel_ruts/z_ortho.json");
    private static final Path FRONT_LEFT_MESH = MODELS.resolve("truck_bogey/front_tyre_left.obj");
    private static final Path FRONT_RIGHT_MESH = MODELS.resolve("truck_bogey/front_tyre_right.obj");
    private static final Path REAR_LEFT_MESH = MODELS.resolve("truck_bogey/rear_tyres_left.obj");
    private static final Path REAR_RIGHT_MESH = MODELS.resolve("truck_bogey/rear_tyres_right.obj");
    private static final Path FRONT_FRAME_MODEL = MODELS.resolve("truck_bogey/front_frame.json");
    private static final Path REAR_FRAME_MODEL = MODELS.resolve("truck_bogey/rear_frame.json");
    private static final Path DRIVE_SHAFT_MODEL = MODELS.resolve("truck_bogey/drive_shaft.json");
    private static final Path DIFFERENTIAL_MODEL = MODELS.resolve("truck_bogey/differential.json");
    private static final Path FRAME_DRIVE_SHAFT_MODEL = MODELS.resolve("truck_frame/drive_shaft.json");
    private static final double TOLERANCE = 0.01;
    // the bottom of the truck frame's rails in its block
    private static final double FRAME_BOTTOM_Y = 8;
    // a rut face reaches this far past its solid strip on each side, for the loose dirt spots of the texture
    private static final double SPOT_MARGIN = 2;
    private static final double WHEEL_CENTRE = 8;
    private static final double TYRE_RADIUS = 13;
    // the tyres are 24-sided: their corners stick out this far past the middle of their faces
    private static final double CORNER_RADIUS = TYRE_RADIUS / Math.cos(Math.PI / 24);
    // AxleAttributes.AXLE_SPACING in pixels: the axles of a tandem, tridem or quad set
    private static final double AXLE_SPACING = 32;

    private static final Pattern FROM = Pattern.compile("\"from\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TO = Pattern.compile("\"to\"\\s*:\\s*\\[([^\\]]*)\\]");

    @Test
    void rutModelHasRutsWhereTheTyresExpectThem() throws IOException {
        List<Box> ruts = new ArrayList<>(readBoxes(RUTS_MODEL, ""));

        ruts.sort(Comparator.comparingDouble(box -> box.fromX));
        assertEquals(2, ruts.size());
        assertSpanX("left rut", ruts.get(0), -13.45 - SPOT_MARGIN, -1.45 + SPOT_MARGIN);
        assertSpanX("right rut", ruts.get(1), 17.45 - SPOT_MARGIN, 29.45 + SPOT_MARGIN);
    }

    @Test
    void frontTyresAreCentredOnTheRuts() throws IOException {
        Map<String, Box> left = readTyres(FRONT_LEFT_MESH);
        Map<String, Box> right = readTyres(FRONT_RIGHT_MESH);

        assertEquals(List.of("tyre_left"), List.copyOf(left.keySet()));
        assertEquals(List.of("tyre_right"), List.copyOf(right.keySet()));
        assertSpanX("tyre_left", left.get("tyre_left"), -12.95, -1.95);
        assertSpanX("tyre_right", right.get("tyre_right"), 17.95, 28.95);
    }

    @Test
    void rearTyrePairsAreCentredOnTheRuts() throws IOException {
        Map<String, Box> left = readTyres(REAR_LEFT_MESH);
        Map<String, Box> right = readTyres(REAR_RIGHT_MESH);

        assertSpanX("tyre_left_outer", left.get("tyre_left_outer"), -13.45, -7.95);
        assertSpanX("tyre_left_inner", left.get("tyre_left_inner"), -6.95, -1.45);
        assertSpanX("tyre_right_inner", right.get("tyre_right_inner"), 17.45, 22.95);
        assertSpanX("tyre_right_outer", right.get("tyre_right_outer"), 23.95, 29.45);
    }

    @Test
    void tyresAreRoundAndTwentySixPixelsAcross() throws IOException {
        for (Path mesh : List.of(FRONT_LEFT_MESH, FRONT_RIGHT_MESH, REAR_LEFT_MESH, REAR_RIGHT_MESH)) {
            for (Map.Entry<String, Box> tyre : readTyres(mesh).entrySet()) {
                Box box = tyre.getValue();

                assertEquals(WHEEL_CENTRE - TYRE_RADIUS, box.fromY, TOLERANCE, tyre.getKey() + " bottom");
                assertEquals(WHEEL_CENTRE + TYRE_RADIUS, box.toY, TOLERANCE, tyre.getKey() + " top");
                assertEquals(WHEEL_CENTRE - TYRE_RADIUS, box.fromZ, TOLERANCE, tyre.getKey() + " back");
                assertEquals(WHEEL_CENTRE + TYRE_RADIUS, box.toZ, TOLERANCE, tyre.getKey() + " front");
            }

            assertVerticesOnAxleOrRim(mesh);
        }
    }

    @Test
    void pivotsSitInTheMiddleOfEachSide() throws IOException {
        for (Path mesh : List.of(FRONT_LEFT_MESH, REAR_LEFT_MESH)) {
            Box side = boundsOf(readTyres(mesh));

            assertEquals(TruckBogeyRenderer.LEFT_PIVOT_X * 16, (side.fromX + side.toX) / 2, TOLERANCE, mesh.getFileName().toString());
        }

        for (Path mesh : List.of(FRONT_RIGHT_MESH, REAR_RIGHT_MESH)) {
            Box side = boundsOf(readTyres(mesh));

            assertEquals(TruckBogeyRenderer.RIGHT_PIVOT_X * 16, (side.fromX + side.toX) / 2, TOLERANCE, mesh.getFileName().toString());
        }
    }

    @Test
    void driveShaftsMeetTheDifferentialsAtTheAxleSpacing() throws IOException {
        List<Box> shafts = readBoxes(DRIVE_SHAFT_MODEL, "drive_shaft");

        // the shaft runs from the nose of one differential to the nose of the next
        List<Box> differentialParts = readBoxes(DIFFERENTIAL_MODEL, "differential");
        double differentialLength = differentialParts.stream().mapToDouble(box -> box.toZ).max().orElseThrow()
            - differentialParts.stream().mapToDouble(box -> box.fromZ).min().orElseThrow();

        assertEquals(1, shafts.size());
        assertEquals(AXLE_SPACING - differentialLength, shafts.getFirst().toZ - shafts.getFirst().fromZ, TOLERANCE);
    }

    @Test
    void driveShaftsRunJustUnderTheFrame() throws IOException {
        Box bogeyShaft = readBoxes(DRIVE_SHAFT_MODEL, "drive_shaft").getFirst();
        Box frameShaft = readBoxes(FRAME_DRIVE_SHAFT_MODEL, "drive_shaft").getFirst();
        Box nose = readBoxes(DIFFERENTIAL_MODEL, "differential_nose").getFirst();
        double noseCentreY = (nose.fromY + nose.toY) / 2;

        // one line through the differential noses; the frame's shaft sits in the frame's row, a block above the bogey's
        assertEquals(noseCentreY, (bogeyShaft.fromY + bogeyShaft.toY) / 2, TOLERANCE, "bogey shaft");
        assertEquals(noseCentreY, (frameShaft.fromY + frameShaft.toY) / 2 + 16, TOLERANCE, "frame shaft");
        assertEquals(noseCentreY, TruckBogeyRenderer.DRIVE_SHAFT_CENTRE_Y * 16, TOLERANCE, "bogey shaft pivot");
        // under the frame's rails, above the leaf springs (their top is 3 px into the frame's row)
        assertTrue(frameShaft.toY <= FRAME_BOTTOM_Y + TOLERANCE, "frame shaft runs into the frame");
        assertTrue(frameShaft.fromY >= 3 - TOLERANCE, "frame shaft runs below the springs' top");
    }

    @Test
    void springsReachFromTheHousingToTheFrame() throws IOException {
        for (Path frameModel : List.of(FRONT_FRAME_MODEL, REAR_FRAME_MODEL)) {
            List<Box> springs = readBoxes(frameModel, "\"spring");

            // the housing's top is at 15 px; the springs reach 3 px into the frame block's row
            assertFalse(springs.isEmpty(), frameModel.getFileName() + " has no springs");
            assertEquals(15, springs.stream().mapToDouble(box -> box.fromY).min().orElseThrow(), TOLERANCE);
            assertEquals(19, springs.stream().mapToDouble(box -> box.toY).max().orElseThrow(), TOLERANCE);
            assertTrue(readBoxes(frameModel, "\"beam\"").isEmpty(), frameModel.getFileName() + " still has a beam");
            // fenders are no part of the bogey
            assertTrue(readBoxes(frameModel, "\"mudguard").isEmpty(), frameModel.getFileName() + " still has mudguards");
        }

        // a truck frame's drive shaft ends at its block's edge: on a single axle (offset 0) the nose must reach it
        Box nose = readBoxes(DIFFERENTIAL_MODEL, "differential_nose").getFirst();

        assertEquals(0, nose.fromZ, TOLERANCE, "nose back");
        assertEquals(16, nose.toZ, TOLERANCE, "nose front");

        // the differential stays between the spring clamps (x 1-4 and 12-15)
        Box body = readBoxes(DIFFERENTIAL_MODEL, "differential_body").getFirst();

        assertEquals(4, body.fromX, TOLERANCE);
        assertEquals(12, body.toX, TOLERANCE);
    }

    @Test
    void wheelCentreLetsTheTyreTouchTheRut() {
        // the rut surface lies 0.2 px above the bottom of the track block; Create lowers the bogey by 1/128 block
        double tyreBottom = TruckBogeyRenderer.WHEEL_CENTRE_Y * 16 - 16 / 128d - TYRE_RADIUS;

        assertEquals(0.2, tyreBottom, TOLERANCE);
    }

    /** Every vertex of a tyre is either its axle centre (on a sidewall) or a corner on its 24-sided rim. */
    private static void assertVerticesOnAxleOrRim(Path mesh) throws IOException {
        for (String line : Files.readAllLines(mesh)) {
            if (!line.startsWith("v ")) {
                continue;
            }

            double[] point = parseNumbers(line.substring(2), " ");
            double distance = Math.hypot(point[1] * 16 - WHEEL_CENTRE, point[2] * 16 - WHEEL_CENTRE);
            boolean onAxle = distance < TOLERANCE;
            boolean onRim = Math.abs(distance - CORNER_RADIUS) < TOLERANCE;

            assertTrue(onAxle || onRim, mesh.getFileName() + ": vertex at distance " + distance + " in " + line);
        }
    }

    private static void assertSpanX(String name, Box box, double expectedFromX, double expectedToX) {
        assertEquals(expectedFromX, box.fromX, TOLERANCE, name + " from x");
        assertEquals(expectedToX, box.toX, TOLERANCE, name + " to x");
    }

    /** The bounding box of each object ("o name") in an OBJ mesh, in model pixels, in file order. */
    private static Map<String, Box> readTyres(Path mesh) throws IOException {
        Map<String, List<double[]>> pointsPerObject = new LinkedHashMap<>();
        List<double[]> currentPoints = null;

        for (String line : Files.readAllLines(mesh)) {
            if (line.startsWith("o ")) {
                currentPoints = new ArrayList<>();
                pointsPerObject.put(line.substring(2).trim(), currentPoints);
                continue;
            }

            if (!line.startsWith("v ") || currentPoints == null) {
                continue;
            }

            double[] point = parseNumbers(line.substring(2), " ");

            currentPoints.add(new double[] {point[0] * 16, point[1] * 16, point[2] * 16});
        }

        assertFalse(pointsPerObject.isEmpty(), "no objects in " + mesh);

        Map<String, Box> boxes = new LinkedHashMap<>();

        pointsPerObject.forEach((name, points) -> boxes.put(name, boundsOf(points)));

        return boxes;
    }

    private static Box boundsOf(Map<String, Box> tyres) {
        return new Box(
            tyres.values().stream().mapToDouble(box -> box.fromX).min().orElseThrow(),
            tyres.values().stream().mapToDouble(box -> box.fromY).min().orElseThrow(),
            tyres.values().stream().mapToDouble(box -> box.fromZ).min().orElseThrow(),
            tyres.values().stream().mapToDouble(box -> box.toX).max().orElseThrow(),
            tyres.values().stream().mapToDouble(box -> box.toY).max().orElseThrow(),
            tyres.values().stream().mapToDouble(box -> box.toZ).max().orElseThrow());
    }

    private static Box boundsOf(List<double[]> points) {
        return new Box(
            points.stream().mapToDouble(point -> point[0]).min().orElseThrow(),
            points.stream().mapToDouble(point -> point[1]).min().orElseThrow(),
            points.stream().mapToDouble(point -> point[2]).min().orElseThrow(),
            points.stream().mapToDouble(point -> point[0]).max().orElseThrow(),
            points.stream().mapToDouble(point -> point[1]).max().orElseThrow(),
            points.stream().mapToDouble(point -> point[2]).max().orElseThrow());
    }

    /** The boxes of the elements whose line contains the text (one element per line). */
    private static List<Box> readBoxes(Path model, String lineContains) throws IOException {
        List<Box> boxes = new ArrayList<>();

        for (String line : Files.readAllLines(model)) {
            if (!line.contains(lineContains)) {
                continue;
            }

            Matcher from = FROM.matcher(line);
            Matcher to = TO.matcher(line);

            if (!from.find() || !to.find()) {
                continue;
            }

            double[] fromPoint = parseNumbers(from.group(1), ",");
            double[] toPoint = parseNumbers(to.group(1), ",");

            boxes.add(new Box(
                Math.min(fromPoint[0], toPoint[0]), Math.min(fromPoint[1], toPoint[1]), Math.min(fromPoint[2], toPoint[2]),
                Math.max(fromPoint[0], toPoint[0]), Math.max(fromPoint[1], toPoint[1]), Math.max(fromPoint[2], toPoint[2])));
        }

        return boxes;
    }

    private static double[] parseNumbers(String numbers, String separator) {
        String[] parts = numbers.trim().split(separator);

        return new double[] {
            Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())
        };
    }

    private record Box(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
    }
}
