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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The truck tyres must have their shape and stand on the wheel ruts, and the drive shafts must meet the differentials. Reads the block
 * models (one element per line) and the tyre meshes (OBJ, in blocks) as text and compares them in model pixels.
 */
class TruckWheelModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block");
    private static final Path RUTS_MODEL = MODELS.resolve("track/dirt_wheel_ruts/z_ortho.obj");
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
    // the renderer draws each side this far further out than its model
    private static final double OUTSET = TruckBogeyRenderer.WHEEL_OUTSET * 16;
    private static final double WHEEL_CENTRE = 8;
    // heights go from the axle to the middle of a flat side: the tops of the rubber blocks (the tyre radius) and the floor
    private static final double TYRE_RADIUS = 13;
    private static final double FLOOR_HEIGHT = 11.5;
    // the cogwheel rim: its teeth run from the cog's height to the well wall, its face lies just below the sidewall
    private static final double WELL_HEIGHT = 8.5;
    private static final double COG_HEIGHT = 6.2;
    private static final double WELL_DEPTH = 2;
    private static final double COG_DEPTH = 0.5;
    // the hub on the inner side that the axle housing disappears into
    private static final double AXLE_HUB_HEIGHT = 4.6;
    private static final double TEXTURE_SIZE = 32;
    // the sides with a cogwheel: the outer sides and the ones that face the axle, not the sides between two rear tyres
    private static final List<CogSide> COG_SIDES = List.of(
        new CogSide("tyre_left", -12.95, -1), new CogSide("tyre_left", -1.95, 1),
        new CogSide("tyre_right", 28.95, 1), new CogSide("tyre_right", 17.95, -1),
        new CogSide("tyre_left_outer", -13.45, -1), new CogSide("tyre_left_inner", 1.55, 1),
        new CogSide("tyre_right_outer", 29.45, 1), new CogSide("tyre_right_inner", 14.45, -1));
    // AxleAttributes.AXLE_SPACING in pixels: the axles of a tandem, tridem or quad set
    private static final double AXLE_SPACING = 32;

    private static final Pattern FROM = Pattern.compile("\"from\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TO = Pattern.compile("\"to\"\\s*:\\s*\\[([^\\]]*)\\]");

    @Test
    void rutModelHasRutsWhereTheTyresExpectThem() throws IOException {
        Map<String, Box> ruts = readObjects(RUTS_MODEL);

        assertEquals(List.of("rut_left", "rut_right"), List.copyOf(ruts.keySet()));
        assertSpanX("left rut", ruts.get("rut_left"), -13.45 - OUTSET - SPOT_MARGIN, -1.45 - OUTSET + SPOT_MARGIN);
        assertSpanX("right rut", ruts.get("rut_right"), 17.45 + OUTSET - SPOT_MARGIN, 29.45 + OUTSET + SPOT_MARGIN);
    }

    @ParameterizedTest
    @EnumSource
    void tyresStayWithinAThreeBlockWideTruck(Shape shape) throws IOException {
        double left = boundsOf(readTyres(shape.file("rear_tyres_left.obj"))).fromX - OUTSET;
        double right = boundsOf(readTyres(shape.file("rear_tyres_right.obj"))).toX + OUTSET;

        assertEquals(-15.95, left, TOLERANCE, "left");
        assertEquals(31.95, right, TOLERANCE, "right");
    }

    /** The axle housing ends where the renderer puts the inner side of the tyres. */
    @Test
    void axleHousingsReachTheTyres() throws IOException {
        assertSpanX("front housing", readBoxes(FRONT_FRAME_MODEL, "axle_housing").getFirst(), -1.95 - OUTSET, 17.95 + OUTSET);
        assertSpanX("rear housing", readBoxes(REAR_FRAME_MODEL, "axle_housing").getFirst(), 1.55 - OUTSET, 14.45 + OUTSET);
    }

    @ParameterizedTest
    @EnumSource
    void frontTyresAreCentredOnTheRuts(Shape shape) throws IOException {
        Map<String, Box> left = readTyres(shape.file("front_tyre_left.obj"));
        Map<String, Box> right = readTyres(shape.file("front_tyre_right.obj"));

        assertEquals(List.of("tyre_left"), List.copyOf(left.keySet()));
        assertEquals(List.of("tyre_right"), List.copyOf(right.keySet()));
        assertSpanX("tyre_left", left.get("tyre_left"), -12.95, -1.95);
        assertSpanX("tyre_right", right.get("tyre_right"), 17.95, 28.95);
    }

    @ParameterizedTest
    @EnumSource
    void rearTyrePairsAreFifteenPixelsWide(Shape shape) throws IOException {
        Map<String, Box> left = readTyres(shape.file("rear_tyres_left.obj"));
        Map<String, Box> right = readTyres(shape.file("rear_tyres_right.obj"));

        assertSpanX("tyre_left_outer", left.get("tyre_left_outer"), -13.45, -6.45);
        assertSpanX("tyre_left_inner", left.get("tyre_left_inner"), -5.45, 1.55);
        assertSpanX("tyre_right_inner", right.get("tyre_right_inner"), 14.45, 21.45);
        assertSpanX("tyre_right_outer", right.get("tyre_right_outer"), 22.45, 29.45);
    }

    @ParameterizedTest
    @EnumSource
    void tyresAreTwentySixPixelsAcross(Shape shape) throws IOException {
        for (Path mesh : shape.meshes()) {
            for (Map.Entry<String, Box> tyre : readTyres(mesh).entrySet()) {
                Box box = tyre.getValue();

                assertEquals(WHEEL_CENTRE - TYRE_RADIUS, box.fromY, TOLERANCE, tyre.getKey() + " bottom");
                assertEquals(WHEEL_CENTRE + TYRE_RADIUS, box.toY, TOLERANCE, tyre.getKey() + " top");
                assertEquals(WHEEL_CENTRE - TYRE_RADIUS, box.fromZ, TOLERANCE, tyre.getKey() + " back");
                assertEquals(WHEEL_CENTRE + TYRE_RADIUS, box.toZ, TOLERANCE, tyre.getKey() + " front");
            }
        }
    }

    /** A pair of tyres reaches further inward than a single one, but turns around the same point: the middle of the rut. */
    @ParameterizedTest
    @EnumSource
    void pivotsSitInTheMiddleOfTheSingleTyres(Shape shape) throws IOException {
        Box left = boundsOf(readTyres(shape.file("front_tyre_left.obj")));
        Box right = boundsOf(readTyres(shape.file("front_tyre_right.obj")));

        assertEquals(TruckBogeyRenderer.LEFT_PIVOT_X * 16, (left.fromX + left.toX) / 2, TOLERANCE, "left");
        assertEquals(TruckBogeyRenderer.RIGHT_PIVOT_X * 16, (right.fromX + right.toX) / 2, TOLERANCE, "right");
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
    void bogeyBlockContinuesTheFrameRails() throws IOException {
        Path bogeyBlock = MODELS.resolve("truck_bogey/top.json");
        Path frame = MODELS.resolve("truck_frame/frame.json");

        for (String rail : List.of("rail_left", "rail_right")) {
            Box bogeyRail = readBoxes(bogeyBlock, rail).getFirst();
            Box frameRail = readBoxes(frame, rail).getFirst();

            assertEquals(frameRail.fromX, bogeyRail.fromX, TOLERANCE, rail);
            assertEquals(frameRail.toX, bogeyRail.toX, TOLERANCE, rail);
            assertEquals(frameRail.fromY, bogeyRail.fromY, TOLERANCE, rail);
            assertEquals(frameRail.toY, bogeyRail.toY, TOLERANCE, rail);
        }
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

        // the differential stays between the springs (x 0-3 and 13-16)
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

    @ParameterizedTest
    @EnumSource
    void everySideHasAFloorAndTwoStaggeredBlocks(Shape shape) throws IOException {
        for (Map.Entry<String, List<Face>> tyre : readRubber(shape).entrySet()) {
            Box bounds = boundsOf(tyre.getValue().stream().flatMap(face -> face.corners.stream()).toList());
            double middleX = (bounds.fromX + bounds.toX) / 2;

            for (int side = 0; side < shape.sides; side++) {
                double angle = shape.angleOf(side);
                String name = tyre.getKey() + " side " + side;
                List<Face> outward = tyre.getValue().stream().filter(face -> face.looksAlong(angle)).toList();
                List<Face> tops = outward.stream().filter(face -> face.liesAt(TYRE_RADIUS, angle))
                    .sorted(Comparator.comparingDouble(face -> face.along(angle))).toList();

                assertEquals(1, outward.stream().filter(face -> face.liesAt(FLOOR_HEIGHT, angle)).count(), name + " floor");
                assertEquals(2, tops.size(), name + " blocks");
                assertTrue(tops.get(0).middle()[0] < middleX && tops.get(0).along(angle) < 0, name + " left block");
                assertTrue(tops.get(1).middle()[0] > middleX && tops.get(1).along(angle) > 0, name + " right block");
            }
        }
    }

    @ParameterizedTest
    @EnumSource
    void everySideHasATooth(Shape shape) throws IOException {
        for (Map.Entry<CogSide, List<Face>> cog : readCogs(shape).entrySet()) {
            for (int side = 0; side < shape.sides; side++) {
                double angle = shape.angleOf(side);
                String name = cog.getKey() + " side " + side;
                List<Face> teeth = cog.getValue().stream().filter(face -> face.isFlatAtDepth(COG_DEPTH))
                    .filter(face -> face.reaches(COG_HEIGHT, WELL_HEIGHT, angle)).toList();
                List<Face> wellFloors = cog.getValue().stream().filter(face -> face.isFlatAtDepth(WELL_DEPTH))
                    .filter(face -> face.reaches(COG_HEIGHT, WELL_HEIGHT, angle)).toList();
                long walls = cog.getValue().stream().filter(face -> face.liesAt(WELL_HEIGHT, angle)).count();
                long edges = cog.getValue().stream().filter(face -> face.liesAt(COG_HEIGHT, angle)).count();

                assertEquals(1, teeth.size(), name + " teeth");
                assertEquals(cog.getKey().facing, teeth.getFirst().normal[0], TOLERANCE, name + " tooth direction");
                assertEquals(1, wellFloors.size(), name + " well floors");
                assertEquals(1, walls, name + " well walls");
                assertEquals(1, edges, name + " cogwheel edges");
            }

            long toothSides = cog.getValue().stream()
                .filter(face -> Math.abs(face.normal[0]) < TOLERANCE && Math.abs(face.outwardness()) < 0.5).count();
            long discs = cog.getValue().stream().filter(face -> face.touchesAxle() && face.isFlatAtDepth(COG_DEPTH)).count();

            assertEquals(2 * shape.sides, toothSides, cog.getKey() + " tooth sides");
            assertEquals(shape.sides / 2, discs, cog.getKey() + " cogwheel disc");
        }
    }

    @ParameterizedTest
    @EnumSource
    void cogStaysBetweenTheSidewallAndTheWellFloor(Shape shape) throws IOException {
        for (Face face : readCogFaces(shape)) {
            boolean isWellWall = face.outwardness() < -0.5;

            assertTrue(face.minDepth() > (isWellWall ? 0 : COG_DEPTH) - TOLERANCE, face.tyre + ": cogwheel reaches the sidewall");
            assertTrue(face.maxDepth() < WELL_DEPTH + TOLERANCE, face.tyre + ": cogwheel is deeper than the well");
        }
    }

    @ParameterizedTest
    @EnumSource
    void noFaceIsInsideOut(Shape shape) throws IOException {
        for (Path mesh : shape.meshes()) {
            for (Face face : readFaces(mesh)) {
                assertTrue(face.windingAlongNormal() > 0, face.tyre + ": a " + face.material + " face is inside out");
            }
        }
    }

    /** Pixels as large as those of the blocks around it, and no face that shows one plain colour. */
    @ParameterizedTest
    @EnumSource
    void texturesHaveTheBlockScale(Shape shape) throws IOException {
        for (Path mesh : shape.meshes()) {
            for (Face face : readFaces(mesh)) {
                for (int corner = 0; corner < 4; corner++) {
                    int next = (corner + 1) % 4;
                    double length = distance(face.corners.get(corner), face.corners.get(next));
                    double textureLength = distance(face.textureCorners.get(corner), face.textureCorners.get(next)) * TEXTURE_SIZE;

                    assertEquals(length, textureLength, 0.05, mesh.getFileName() + ": stretched texture on " + face.tyre);
                }

                for (double[] textureCorner : face.textureCorners) {
                    boolean isInside = Math.min(textureCorner[0], textureCorner[1]) >= 0
                        && Math.max(textureCorner[0], textureCorner[1]) <= 1;

                    assertTrue(isInside, mesh.getFileName() + ": texture runs off the image on " + face.tyre);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource
    void hubReachesTheCog(Shape shape) throws IOException {
        assertHub(shape, "front_wheel_left", "hub_left", -12.95 - 1, -12.95 + COG_DEPTH);
        assertHub(shape, "front_wheel_right", "hub_right", 28.95 - COG_DEPTH, 28.95 + 1);
        assertHub(shape, "rear_wheel_left", "hub_left", -13.45 - 1, -13.45 + COG_DEPTH);
        assertHub(shape, "rear_wheel_right", "hub_right", 29.45 - COG_DEPTH, 29.45 + 1);
    }

    @ParameterizedTest
    @EnumSource
    void wheelModelsLoadTheMeshOfTheirShape(Shape shape) throws IOException {
        for (Path mesh : shape.meshes()) {
            String meshName = mesh.getFileName().toString();
            Path wheel = mesh.resolveSibling(meshName.replaceAll("tyres?", "wheel").replace(".obj", ".json"));

            assertTrue(Files.readString(wheel).contains("truck_bogey/" + meshName), wheel.getFileName() + " loads another mesh");
        }
    }

    /** The axle housing ends at the tyre: the hub must reach from the cogwheel around its end. */
    @ParameterizedTest
    @EnumSource
    void axleHubsTakeInTheAxleHousing(Shape shape) throws IOException {
        assertAxleHub(shape, "front_tyre_left", "axle_hub_left", -1.95 - COG_DEPTH, -1.95 + 1);
        assertAxleHub(shape, "front_tyre_right", "axle_hub_right", 17.95 - 1, 17.95 + COG_DEPTH);
        assertAxleHub(shape, "rear_tyres_left", "axle_hub_left", 1.55 - COG_DEPTH, 1.55 + 1);
        assertAxleHub(shape, "rear_tyres_right", "axle_hub_right", 14.45 - 1, 14.45 + COG_DEPTH);
    }

    @ParameterizedTest
    @EnumSource
    void spacerHidesBetweenTheRearTyres(Shape shape) throws IOException {
        for (String side : List.of("left", "right")) {
            Box spacer = readBoxes(shape.file("rear_wheel_" + side + ".json"), "rim_" + side).getFirst();
            double cornerRadius = Math.hypot(spacer.toY - WHEEL_CENTRE, spacer.toZ - WHEEL_CENTRE);

            assertEquals(WHEEL_CENTRE, (spacer.fromY + spacer.toY) / 2, TOLERANCE, side + " spacer height");
            assertEquals(WHEEL_CENTRE, (spacer.fromZ + spacer.toZ) / 2, TOLERANCE, side + " spacer length");
            assertTrue(cornerRadius < FLOOR_HEIGHT, side + " spacer sticks out past the flat sidewalls");
        }
    }

    private static void assertHub(Shape shape, String wheel, String hub, double expectedFromX, double expectedToX) throws IOException {
        Box box = readBoxes(shape.file(wheel + ".json"), hub).getFirst();

        assertSpanX(wheel + " " + hub, box, expectedFromX, expectedToX);
    }

    private static void assertAxleHub(Shape shape, String mesh, String name, double expectedFromX, double expectedToX) throws IOException {
        List<Face> hub = readFaces(shape.file(mesh + ".obj")).stream().filter(face -> face.tyre.equals(name)).toList();

        assertFalse(hub.isEmpty(), mesh + " has no " + name);
        Box bounds = boundsOf(hub.stream().flatMap(face -> face.corners.stream()).toList());

        assertSpanX(mesh + " " + name, bounds, expectedFromX, expectedToX);
        assertEquals(WHEEL_CENTRE + AXLE_HUB_HEIGHT, bounds.toY, TOLERANCE, name + " top");
        assertEquals(shape.sides, hub.stream().filter(face -> Math.abs(face.normal[0]) < TOLERANCE).count(), name + " sides");
        assertEquals(shape.sides / 2, hub.stream().filter(Face::touchesAxle).count(), name + " end");
    }

    private static double distance(double[] from, double[] to) {
        double sum = 0;

        for (int axis = 0; axis < from.length; axis++) {
            sum += (to[axis] - from[axis]) * (to[axis] - from[axis]);
        }

        return Math.sqrt(sum);
    }

    /** The rubber faces of every tyre: tread, blocks and sidewalls. */
    private static Map<String, List<Face>> readRubber(Shape shape) throws IOException {
        Map<String, List<Face>> tyres = new LinkedHashMap<>();

        for (Path mesh : shape.meshes()) {
            readFaces(mesh).stream().filter(face -> face.material.equals("rubber"))
                .forEach(face -> tyres.computeIfAbsent(face.tyre, name -> new ArrayList<>()).add(face));
        }

        assertEquals(6, tyres.size(), "tyres with rubber");

        return tyres;
    }

    private static List<Face> readCogFaces(Shape shape) throws IOException {
        List<Face> faces = new ArrayList<>();

        for (Path mesh : shape.meshes()) {
            readFaces(mesh).stream().filter(face -> face.material.equals("cog") && face.tyre.startsWith("tyre"))
                .forEach(faces::add);
        }

        return faces;
    }

    /** The cogwheel faces of each side that should have one, with an empty list where it is missing. */
    private static Map<CogSide, List<Face>> readCogs(Shape shape) throws IOException {
        List<Face> faces = readCogFaces(shape);
        Map<CogSide, List<Face>> cogs = new LinkedHashMap<>();

        COG_SIDES.forEach(side -> cogs.put(side, faces.stream().filter(face -> face.cogSide().equals(side)).toList()));

        return cogs;
    }

    /** The faces of a mesh. The generator writes each face as one normal, its four corners and the face line. */
    private static List<Face> readFaces(Path mesh) throws IOException {
        List<Face> faces = new ArrayList<>();
        List<double[]> corners = new ArrayList<>();
        List<double[]> textureCorners = new ArrayList<>();
        String tyre = "";
        String material = "";
        double[] normal = new double[3];

        for (String line : Files.readAllLines(mesh)) {
            if (line.startsWith("o ")) {
                tyre = line.substring(2).trim();
                continue;
            }

            if (line.startsWith("usemtl ")) {
                material = line.substring(7).trim();
                continue;
            }

            if (line.startsWith("vn ")) {
                normal = parseNumbers(line.substring(3), " ");
                continue;
            }

            if (line.startsWith("v ")) {
                double[] point = parseNumbers(line.substring(2), " ");

                corners.add(new double[] {point[0] * 16, point[1] * 16, point[2] * 16});
                continue;
            }

            if (line.startsWith("vt ")) {
                String[] position = line.substring(3).trim().split(" ");

                textureCorners.add(new double[] {Double.parseDouble(position[0]), Double.parseDouble(position[1])});
                continue;
            }

            if (!line.startsWith("f ")) {
                continue;
            }

            assertEquals(4, corners.size(), mesh.getFileName() + ": corners of " + line);
            faces.add(new Face(tyre, material, List.copyOf(corners), normal, List.copyOf(textureCorners)));
            corners.clear();
            textureCorners.clear();
        }

        return faces;
    }

    private static void assertSpanX(String name, Box box, double expectedFromX, double expectedToX) {
        assertEquals(expectedFromX, box.fromX, TOLERANCE, name + " from x");
        assertEquals(expectedToX, box.toX, TOLERANCE, name + " to x");
    }

    /** The bounding box of each tyre (object "o tyre...", so no axle hub) in an OBJ mesh, in model pixels, in file order. */
    private static Map<String, Box> readTyres(Path mesh) throws IOException {
        Map<String, Box> tyres = readObjects(mesh);

        tyres.keySet().removeIf(name -> !name.startsWith("tyre"));
        assertFalse(tyres.isEmpty(), "no tyres in " + mesh);

        return tyres;
    }

    /** The bounding box of each object in an OBJ mesh, in model pixels, in file order. */
    private static Map<String, Box> readObjects(Path mesh) throws IOException {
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

    /** A side of a tyre with a cogwheel: the x of its sidewall, and the way it looks (-1 or 1). */
    private record CogSide(String tyre, double planeX, int facing) {
    }

    /** The two tyre shapes; the start of their file names, and their number of sides. */
    private enum Shape {
        CHUNKY("chunky", 8), ROUND("round", 12);

        final String prefix;
        final int sides;

        Shape(String prefix, int sides) {
            this.prefix = prefix;
            this.sides = sides;
        }

        Path file(String name) {
            return MODELS.resolve("truck_bogey/" + prefix + "_" + name);
        }

        List<Path> meshes() {
            return List.of(file("front_tyre_left.obj"), file("front_tyre_right.obj"), file("rear_tyres_left.obj"),
                file("rear_tyres_right.obj"));
        }

        double angleOf(int side) {
            return 2 * Math.PI * side / sides;
        }
    }

    /** A face of a tyre mesh, corners in model pixels and in the texture (0 to 1). */
    private record Face(String tyre, String material, List<double[]> corners, double[] normal, List<double[]> textureCorners) {
        /** How far a point lies from the axle in the direction of the side at this angle. */
        private static double height(double[] point, double angle) {
            return (point[1] - WHEEL_CENTRE) * Math.sin(angle) + (point[2] - WHEEL_CENTRE) * Math.cos(angle);
        }

        /** How far the middle of the face lies from the middle of the side at this angle, towards the next side. */
        double along(double angle) {
            return (middle()[1] - WHEEL_CENTRE) * Math.cos(angle) - (middle()[2] - WHEEL_CENTRE) * Math.sin(angle);
        }

        boolean looksAlong(double angle) {
            return normal[1] * Math.sin(angle) + normal[2] * Math.cos(angle) > 1 - TOLERANCE;
        }

        /** The whole face lies at this height of the side. */
        boolean liesAt(double height, double angle) {
            return corners.stream().allMatch(corner -> Math.abs(height(corner, angle) - height) < TOLERANCE);
        }

        /** Two corners lie at the one height of the side and two at the other. */
        boolean reaches(double fromHeight, double toHeight, double angle) {
            long from = corners.stream().filter(corner -> Math.abs(height(corner, angle) - fromHeight) < TOLERANCE).count();
            long to = corners.stream().filter(corner -> Math.abs(height(corner, angle) - toHeight) < TOLERANCE).count();

            return from == 2 && to == 2;
        }

        boolean isFlatAtDepth(double depth) {
            return Math.abs(minDepth() - depth) < TOLERANCE && Math.abs(maxDepth() - depth) < TOLERANCE;
        }

        boolean touchesAxle() {
            return corners.stream()
                .anyMatch(corner -> Math.hypot(corner[1] - WHEEL_CENTRE, corner[2] - WHEEL_CENTRE) < TOLERANCE);
        }

        double minDepth() {
            return corners.stream().mapToDouble(this::depth).min().orElseThrow();
        }

        double maxDepth() {
            return corners.stream().mapToDouble(this::depth).max().orElseThrow();
        }

        /** How far a corner lies inside the tyre, seen from the cogwheel side it belongs to. */
        private double depth(double[] corner) {
            CogSide side = cogSide();

            return (side.planeX - corner[0]) * side.facing;
        }

        /** The side of its tyre with a cogwheel that this face is closest to. */
        CogSide cogSide() {
            return COG_SIDES.stream().filter(side -> side.tyre.equals(tyre))
                .min(Comparator.comparingDouble(side -> Math.abs(side.planeX - middle()[0])))
                .orElseThrow();
        }

        double[] middle() {
            double[] middle = new double[3];

            for (double[] corner : corners) {
                for (int axis = 0; axis < 3; axis++) {
                    middle[axis] += corner[axis] / corners.size();
                }
            }

            return middle;
        }

        /** 1 when the face looks straight away from the axle, -1 towards it, 0 when it looks sideways. */
        double outwardness() {
            double[] middle = middle();
            double offsetY = middle[1] - WHEEL_CENTRE;
            double offsetZ = middle[2] - WHEEL_CENTRE;

            return (normal[1] * offsetY + normal[2] * offsetZ) / Math.hypot(offsetY, offsetZ);
        }

        /** Positive when the corners run counter-clockwise seen from the side the normal points to. */
        double windingAlongNormal() {
            double[] first = subtract(corners.get(2), corners.get(0));
            double[] second = subtract(corners.get(3), corners.get(1));

            return normal[0] * (first[1] * second[2] - first[2] * second[1])
                + normal[1] * (first[2] * second[0] - first[0] * second[2])
                + normal[2] * (first[0] * second[1] - first[1] * second[0]);
        }

        private static double[] subtract(double[] point, double[] origin) {
            return new double[] {point[0] - origin[0], point[1] - origin[1], point[2] - origin[2]};
        }
    }
}
