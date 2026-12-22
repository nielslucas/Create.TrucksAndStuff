package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The truck tyres must be round and stand on the wheel ruts, and the drive shafts must meet the differentials. Reads the block
 * models (one element per line) and the tyre meshes (OBJ, in blocks) as text and compares them in model pixels.
 */
class TruckWheelModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block");
    private static final Path RUTS_MODEL = MODELS.resolve("track/dirt_wheel_ruts/z_ortho.obj");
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
    // the renderer draws each side this far further out than its model
    private static final double OUTSET = TruckBogeyRenderer.WHEEL_OUTSET * 16;
    private static final double WHEEL_CENTRE = 8;
    private static final double TYRE_RADIUS = 13;
    // the tyres are 24-sided: their corners stick out this far past the middle of their faces
    private static final double CORNER_RADIUS = TYRE_RADIUS / Math.cos(Math.PI / 24);
    // the tread: rubber blocks up to the tyre radius on a groove floor, with a sloping shoulder down to the sidewall lip
    private static final double GROOVE_CORNER_RADIUS = 12 / Math.cos(Math.PI / 24);
    private static final double LIP_RADIUS = 10.8;
    private static final int BLOCKS = 24;
    // the cogwheel rim: its teeth run from the root radius to the well wall, its face lies just below the sidewall
    private static final double WELL_RADIUS = 9.5;
    private static final double COG_ROOT_RADIUS = 7;
    private static final double WELL_DEPTH = 2;
    private static final double COG_DEPTH = 0.5;
    private static final int TEETH = 12;
    // the round hub on the inner side that the axle housing disappears into
    private static final double AXLE_HUB_RADIUS = 4.6;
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

    @Test
    void tyresStayWithinAThreeBlockWideTruck() throws IOException {
        double left = boundsOf(readTyres(REAR_LEFT_MESH)).fromX - OUTSET;
        double right = boundsOf(readTyres(REAR_RIGHT_MESH)).toX + OUTSET;

        assertEquals(-15.95, left, TOLERANCE, "left");
        assertEquals(31.95, right, TOLERANCE, "right");
    }

    /** The axle housing ends where the renderer puts the inner side of the tyres. */
    @Test
    void axleHousingsReachTheTyres() throws IOException {
        assertSpanX("front housing", readBoxes(FRONT_FRAME_MODEL, "axle_housing").getFirst(), -1.95 - OUTSET, 17.95 + OUTSET);
        assertSpanX("rear housing", readBoxes(REAR_FRAME_MODEL, "axle_housing").getFirst(), 1.55 - OUTSET, 14.45 + OUTSET);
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
    void rearTyrePairsAreFifteenPixelsWide() throws IOException {
        Map<String, Box> left = readTyres(REAR_LEFT_MESH);
        Map<String, Box> right = readTyres(REAR_RIGHT_MESH);

        assertSpanX("tyre_left_outer", left.get("tyre_left_outer"), -13.45, -6.45);
        assertSpanX("tyre_left_inner", left.get("tyre_left_inner"), -5.45, 1.55);
        assertSpanX("tyre_right_inner", right.get("tyre_right_inner"), 14.45, 21.45);
        assertSpanX("tyre_right_outer", right.get("tyre_right_outer"), 22.45, 29.45);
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

    /** A pair of tyres reaches further inward than a single one, but turns around the same point: the middle of the rut. */
    @Test
    void pivotsSitInTheMiddleOfTheSingleTyres() throws IOException {
        Box left = boundsOf(readTyres(FRONT_LEFT_MESH));
        Box right = boundsOf(readTyres(FRONT_RIGHT_MESH));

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

    @Test
    void tyresHaveStaggeredBlocks() throws IOException {
        for (Map.Entry<String, List<Face>> tyre : readTreads().entrySet()) {
            Box bounds = boundsOf(tyre.getValue().stream().flatMap(face -> face.corners.stream()).toList());
            double middleX = (bounds.fromX + bounds.toX) / 2;
            List<Face> tops = tyre.getValue().stream().filter(face -> face.cornersAt(CORNER_RADIUS) == 4)
                .sorted(Comparator.comparingDouble(TruckWheelModelTest::middleAngle)).toList();

            assertEquals(BLOCKS, tops.size(), tyre.getKey() + " blocks");

            for (int block = 1; block < BLOCKS; block++) {
                Face previous = tops.get(block - 1);
                Face current = tops.get(block);
                double step = middleAngle(current) - middleAngle(previous);
                double sides = (current.middle()[0] - middleX) * (previous.middle()[0] - middleX);

                assertEquals(360d / BLOCKS, step, TOLERANCE, tyre.getKey() + " block " + block);
                assertTrue(sides < 0, tyre.getKey() + ": blocks " + (block - 1) + " and " + block + " are on the same side");
            }
        }
    }

    @Test
    void blocksStandOnAGrooveFloor() throws IOException {
        for (Map.Entry<String, List<Face>> tyre : readTreads().entrySet()) {
            List<Face> faces = tyre.getValue();
            List<Face> upright = faces.stream()
                .filter(face -> face.cornersAt(GROOVE_CORNER_RADIUS) == 2 && face.cornersAt(CORNER_RADIUS) == 2)
                .toList();
            long floors = faces.stream().filter(face -> face.cornersAt(GROOVE_CORNER_RADIUS) == 4).count();
            long sides = upright.stream().filter(face -> Math.abs(face.normal[0]) < TOLERANCE).count();
            long innerEnds = upright.stream().filter(face -> Math.abs(face.normal[0]) > 1 - TOLERANCE).count();
            long outerEnds = upright.stream().filter(face -> face.outwardness() > TOLERANCE).count();

            assertEquals(BLOCKS, floors, tyre.getKey() + " groove floors");
            assertEquals(2 * BLOCKS, sides, tyre.getKey() + " block sides");
            assertEquals(BLOCKS, innerEnds, tyre.getKey() + " inner block ends");
            assertEquals(BLOCKS, outerEnds, tyre.getKey() + " sloping block ends");
        }
    }

    @Test
    void shouldersJoinTheTreadToBothSidewalls() throws IOException {
        for (Map.Entry<String, List<Face>> tyre : readTreads().entrySet()) {
            List<Face> shoulders = tyre.getValue().stream()
                .filter(face -> face.cornersAt(LIP_RADIUS) == 2 && face.cornersAt(GROOVE_CORNER_RADIUS) == 2)
                .toList();

            assertEquals(BLOCKS, shoulders.stream().filter(face -> face.normal[0] < 0).count(), tyre.getKey() + " left shoulder");
            assertEquals(BLOCKS, shoulders.stream().filter(face -> face.normal[0] > 0).count(), tyre.getKey() + " right shoulder");
        }
    }

    @Test
    void wellIsClosedBehindTheCog() throws IOException {
        for (Map.Entry<CogSide, List<Face>> side : readCogs().entrySet()) {
            List<Face> faces = side.getValue();
            long floors = faces.stream().filter(face -> Math.abs(face.minDepth() - WELL_DEPTH) < TOLERANCE).count();
            long walls = faces.stream().filter(face -> face.cornersAt(WELL_RADIUS) == 4).count();
            long discs = faces.stream().filter(face -> face.cornersAt(0) == 1 && face.cornersAt(COG_ROOT_RADIUS) == 3).count();

            assertEquals(TEETH, floors, side.getKey() + " well floors");
            assertEquals(2 * TEETH, walls, side.getKey() + " well walls");
            assertEquals(TEETH, discs, side.getKey() + " cogwheel disc");
        }
    }

    /** The painted edge of the flat rim must not show in the rubber lip around the cogwheel. */
    @Test
    void lipAroundTheCogHasOneShade() throws IOException {
        for (Path mesh : List.of(FRONT_LEFT_MESH, FRONT_RIGHT_MESH, REAR_LEFT_MESH, REAR_RIGHT_MESH)) {
            List<Face> lip = readFaces(mesh).stream()
                .filter(face -> face.material.equals("side"))
                .filter(face -> face.cornersAt(WELL_RADIUS) == 2 && face.cornersAt(LIP_RADIUS) == 2)
                .toList();

            assertEquals(2 * BLOCKS, lip.size(), mesh.getFileName() + " lip faces");
            assertTrue(lip.stream().allMatch(face -> face.textureSpots == 1), mesh.getFileName() + ": the lip shows more than one texture spot");
        }
    }

    @Test
    void cogsHaveTwelveTeeth() throws IOException {
        for (Map.Entry<CogSide, List<Face>> side : readCogs().entrySet()) {
            List<Double> angles = side.getValue().stream().filter(TruckWheelModelTest::isToothFace)
                .map(TruckWheelModelTest::middleAngle).sorted().toList();

            assertEquals(TEETH, angles.size(), side.getKey() + " teeth");

            for (int tooth = 1; tooth < TEETH; tooth++) {
                assertEquals(360d / TEETH, angles.get(tooth) - angles.get(tooth - 1), TOLERANCE, side.getKey() + " tooth " + tooth);
            }
        }
    }

    @Test
    void onlyVisibleSidesHaveACog() throws IOException {
        for (Face face : readCogFaces()) {
            assertTrue(face.minDepth() > -TOLERANCE, face.tyre + ": cogwheel sticks out of the tyre");
            assertTrue(face.maxDepth() < WELL_DEPTH + TOLERANCE, face.tyre + ": cogwheel is deeper than the well");
        }
    }

    @Test
    void cogStaysBelowTheSidewall() throws IOException {
        for (Face face : readCogFaces()) {
            boolean isWellWall = face.cornersAt(WELL_RADIUS) == 4;

            assertTrue(isWellWall || face.minDepth() > COG_DEPTH - TOLERANCE, face.tyre + ": cogwheel reaches the sidewall");
        }
    }

    @Test
    void cogTeethHaveSides() throws IOException {
        for (Map.Entry<CogSide, List<Face>> side : readCogs().entrySet()) {
            List<Face> upright = side.getValue().stream()
                .filter(face -> Math.abs(face.minDepth() - COG_DEPTH) < TOLERANCE)
                .filter(face -> Math.abs(face.maxDepth() - WELL_DEPTH) < TOLERANCE)
                .toList();
            long toothSides = upright.stream()
                .filter(face -> face.cornersAt(COG_ROOT_RADIUS) == 2 && face.cornersAt(WELL_RADIUS) == 2)
                .filter(face -> Math.abs(face.outwardness()) < TOLERANCE)
                .count();
            long gapBottoms = upright.stream()
                .filter(face -> face.cornersAt(COG_ROOT_RADIUS) == 4)
                .filter(face -> face.outwardness() > 0.9)
                .count();

            assertEquals(2 * TEETH, toothSides, side.getKey() + " tooth sides");
            assertEquals(TEETH, gapBottoms, side.getKey() + " gap bottoms");
        }
    }

    @Test
    void cogFacesPointOutward() throws IOException {
        for (Path mesh : List.of(FRONT_LEFT_MESH, FRONT_RIGHT_MESH, REAR_LEFT_MESH, REAR_RIGHT_MESH)) {
            for (Face face : readFaces(mesh)) {
                assertTrue(face.windingAlongNormal() > 0, face.tyre + ": a " + face.material + " face is inside out");
            }
        }

        for (Map.Entry<CogSide, List<Face>> side : readCogs().entrySet()) {
            double outward = side.getKey().facing;
            List<Face> teeth = side.getValue().stream().filter(TruckWheelModelTest::isToothFace).toList();

            assertFalse(teeth.isEmpty(), side.getKey() + " has no teeth");
            teeth.forEach(tooth -> assertEquals(outward, tooth.normal[0], TOLERANCE, side.getKey().tyre));
        }
    }

    @Test
    void hubReachesTheCog() throws IOException {
        assertHub("front_wheel_left", "hub_left", -12.95 - 1, -12.95 + COG_DEPTH);
        assertHub("front_wheel_right", "hub_right", 28.95 - COG_DEPTH, 28.95 + 1);
        assertHub("rear_wheel_left", "hub_left", -13.45 - 1, -13.45 + COG_DEPTH);
        assertHub("rear_wheel_right", "hub_right", 29.45 - COG_DEPTH, 29.45 + 1);
    }

    /** The axle housing ends at the tyre: the hub must reach from the cogwheel around its end. */
    @Test
    void axleHubsTakeInTheAxleHousing() throws IOException {
        assertAxleHub(FRONT_LEFT_MESH, "axle_hub_left", -1.95 - COG_DEPTH, -1.95 + 1);
        assertAxleHub(FRONT_RIGHT_MESH, "axle_hub_right", 17.95 - 1, 17.95 + COG_DEPTH);
        assertAxleHub(REAR_LEFT_MESH, "axle_hub_left", 1.55 - COG_DEPTH, 1.55 + 1);
        assertAxleHub(REAR_RIGHT_MESH, "axle_hub_right", 14.45 - 1, 14.45 + COG_DEPTH);
    }

    @Test
    void spacerHidesBetweenTheRearTyres() throws IOException {
        for (String side : List.of("left", "right")) {
            Box spacer = readBoxes(MODELS.resolve("truck_bogey/rear_wheel_" + side + ".json"), "rim_" + side).getFirst();
            double cornerRadius = Math.hypot(spacer.toY - WHEEL_CENTRE, spacer.toZ - WHEEL_CENTRE);

            assertEquals(WHEEL_CENTRE, (spacer.fromY + spacer.toY) / 2, TOLERANCE, side + " spacer height");
            assertEquals(WHEEL_CENTRE, (spacer.fromZ + spacer.toZ) / 2, TOLERANCE, side + " spacer length");
            assertTrue(cornerRadius < LIP_RADIUS, side + " spacer sticks out past the flat sidewalls");
        }
    }

    private static void assertHub(String wheel, String hub, double expectedFromX, double expectedToX) throws IOException {
        Box box = readBoxes(MODELS.resolve("truck_bogey/" + wheel + ".json"), hub).getFirst();

        assertSpanX(wheel + " " + hub, box, expectedFromX, expectedToX);
    }

    private static void assertAxleHub(Path mesh, String name, double expectedFromX, double expectedToX) throws IOException {
        List<Face> hub = readFaces(mesh).stream().filter(face -> face.tyre.equals(name)).toList();

        assertFalse(hub.isEmpty(), mesh.getFileName() + " has no " + name);
        Box bounds = boundsOf(hub.stream().flatMap(face -> face.corners.stream()).toList());

        assertSpanX(mesh.getFileName() + " " + name, bounds, expectedFromX, expectedToX);
        assertEquals(24, hub.stream().filter(face -> face.cornersAt(AXLE_HUB_RADIUS) == 4).count(), name + " sides");
        assertEquals(12, hub.stream().filter(face -> face.cornersAt(0) == 1).count(), name + " end");
    }

    /** The front of a tooth: on the cogwheel's plane, from the root radius to the well wall. */
    private static boolean isToothFace(Face face) {
        return Math.abs(face.minDepth() - COG_DEPTH) < TOLERANCE && Math.abs(face.maxDepth() - COG_DEPTH) < TOLERANCE
            && face.cornersAt(COG_ROOT_RADIUS) == 2 && face.cornersAt(WELL_RADIUS) == 2;
    }

    /** The angle of the middle of a face around the axle, 0 to 360 degrees. */
    private static double middleAngle(Face face) {
        double[] middle = face.middle();
        double angle = Math.toDegrees(Math.atan2(middle[1] - WHEEL_CENTRE, middle[2] - WHEEL_CENTRE));

        // a hair below 0 is 0, not 360
        return angle < -TOLERANCE ? angle + 360 : angle;
    }

    /** The tread faces of every tyre: blocks, grooves and shoulders. */
    private static Map<String, List<Face>> readTreads() throws IOException {
        Map<String, List<Face>> treads = new LinkedHashMap<>();

        for (Path mesh : List.of(FRONT_LEFT_MESH, FRONT_RIGHT_MESH, REAR_LEFT_MESH, REAR_RIGHT_MESH)) {
            readFaces(mesh).stream().filter(face -> face.material.equals("tread"))
                .forEach(face -> treads.computeIfAbsent(face.tyre, name -> new ArrayList<>()).add(face));
        }

        assertEquals(6, treads.size(), "tyres with a tread");

        return treads;
    }

    private static List<Face> readCogFaces() throws IOException {
        List<Face> faces = new ArrayList<>();

        for (Path mesh : List.of(FRONT_LEFT_MESH, FRONT_RIGHT_MESH, REAR_LEFT_MESH, REAR_RIGHT_MESH)) {
            readFaces(mesh).stream().filter(face -> face.material.equals("cog") && face.tyre.startsWith("tyre"))
                .forEach(faces::add);
        }

        return faces;
    }

    /** The cogwheel faces of each side that should have one, with an empty list where it is missing. */
    private static Map<CogSide, List<Face>> readCogs() throws IOException {
        List<Face> faces = readCogFaces();
        Map<CogSide, List<Face>> cogs = new LinkedHashMap<>();

        COG_SIDES.forEach(side -> cogs.put(side, faces.stream().filter(face -> face.cogSide().equals(side)).toList()));

        return cogs;
    }

    /** The faces of a mesh. The generator writes each face as one normal, its four corners and the face line. */
    private static List<Face> readFaces(Path mesh) throws IOException {
        List<Face> faces = new ArrayList<>();
        List<double[]> corners = new ArrayList<>();
        Set<String> textureSpots = new HashSet<>();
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
                textureSpots.add(line);
                continue;
            }

            if (!line.startsWith("f ")) {
                continue;
            }

            assertEquals(4, corners.size(), mesh.getFileName() + ": corners of " + line);
            faces.add(new Face(tyre, material, List.copyOf(corners), normal, textureSpots.size()));
            corners.clear();
            textureSpots.clear();
        }

        return faces;
    }

    /** Every vertex of a tyre lies on its axle, on its 24-sided edge, on its grooves or sidewall lip, or on its cogwheel. */
    private static void assertVerticesOnAxleOrRim(Path mesh) throws IOException {
        for (String line : Files.readAllLines(mesh)) {
            if (!line.startsWith("v ")) {
                continue;
            }

            double[] point = parseNumbers(line.substring(2), " ");
            double distance = Math.hypot(point[1] * 16 - WHEEL_CENTRE, point[2] * 16 - WHEEL_CENTRE);
            boolean onAxle = distance < TOLERANCE;
            boolean onRim = Math.abs(distance - CORNER_RADIUS) < TOLERANCE;
            boolean onCog = Math.abs(distance - COG_ROOT_RADIUS) < TOLERANCE || Math.abs(distance - WELL_RADIUS) < TOLERANCE;
            boolean onShoulder = Math.abs(distance - GROOVE_CORNER_RADIUS) < TOLERANCE || Math.abs(distance - LIP_RADIUS) < TOLERANCE;
            boolean onAxleHub = Math.abs(distance - AXLE_HUB_RADIUS) < TOLERANCE;

            assertTrue(onAxle || onRim || onCog || onShoulder || onAxleHub, mesh.getFileName() + ": vertex at distance " + distance + " in " + line);
        }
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

    /** A face of a tyre mesh, corners in model pixels; one texture spot means one plain colour. */
    private record Face(String tyre, String material, List<double[]> corners, double[] normal, int textureSpots) {
        /** How many corners lie this far from the axle. */
        long cornersAt(double radius) {
            return corners.stream()
                .filter(corner -> Math.abs(Math.hypot(corner[1] - WHEEL_CENTRE, corner[2] - WHEEL_CENTRE) - radius) < TOLERANCE)
                .count();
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
            double[] first = subtract(corners.get(1), corners.get(0));
            double[] second = subtract(corners.get(2), corners.get(0));

            return normal[0] * (first[1] * second[2] - first[2] * second[1])
                + normal[1] * (first[2] * second[0] - first[0] * second[2])
                + normal[2] * (first[0] * second[1] - first[1] * second[0]);
        }

        private static double[] subtract(double[] point, double[] origin) {
            return new double[] {point[0] - origin[0], point[1] - origin[1], point[2] - origin[2]};
        }
    }
}
