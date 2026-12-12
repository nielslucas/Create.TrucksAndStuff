package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyRenderer;
import org.junit.jupiter.api.Test;

/**
 * A truck fender stands beside the truck frame, in the column of the tyres. Each half (north, z 0-8) is flat where a
 * fender joins it and, where none does, slopes down and then drops straight down past the tyre. The plate covers every tyre (single and twin, left
 * and right) and the slope stays clear of the tyre, for an axle under the middle of the block (single axle) and 4 px
 * further in (the outer axle of a tandem). Block model pixels; the wheel centre is below the block, in the track's row.
 */
class TruckFenderModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/truck_fender");
    private static final double TOLERANCE = 0.01;
    // where the tyres run in the column beside the frame: rear twin tyres on the left reach furthest each way
    private static final double TYRES_FROM_X = 1.95;
    private static final double TYRES_TO_X = 14.05;
    private static final double TYRE_TOP_Y = 2.2;
    // the corners of the 24-sided tyres
    private static final double TYRE_CORNER_RADIUS = 10 / Math.cos(Math.PI / 24);
    // the wheel centre in block pixels: below the frame row, and Create draws a bogey 1/128 block lower
    private static final double WHEEL_CENTRE_Y = TruckBogeyRenderer.WHEEL_CENTRE_Y * 16 - 16 - 16 / 128d;
    private static final List<Double> WHEEL_CENTRES_Z = List.of(8d, 12d);
    // the angles Minecraft allows for an element rotation
    private static final Set<Double> ALLOWED_ANGLES = Set.of(-45d, -22.5, 0d, 22.5, 45d);

    private static final Pattern FROM = Pattern.compile("\"from\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TO = Pattern.compile("\"to\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern ORIGIN = Pattern.compile("\"origin\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern ANGLE = Pattern.compile("\"angle\"\\s*:\\s*(-?[0-9.]+)");
    private static final Pattern AXIS = Pattern.compile("\"axis\"\\s*:\\s*\"([xyz])\"");

    @Test
    void flatHalfCoversEveryTyre() throws IOException {
        List<double[][]> flat = TruckFrameModelTest.readBoxes(MODELS.resolve("half_flat.json"));

        assertEquals(1, flat.size());

        double[][] box = flat.getFirst();

        assertTrue(box[0][0] <= TYRES_FROM_X && box[1][0] >= TYRES_TO_X, "plate x " + box[0][0] + "-" + box[1][0]);
        assertTrue(box[0][1] > TYRE_TOP_Y, "plate touches the tyres");
        assertEquals(0, box[0][2], TOLERANCE, "plate back");
        assertEquals(8, box[1][2], TOLERANCE, "plate middle");
    }

    @Test
    void openHalfComesDownPastTheTyre() throws IOException {
        double plateTop = TruckFrameModelTest.readBoxes(MODELS.resolve("half_flat.json")).getFirst()[1][1];
        List<double[][]> sections = crossSections(MODELS.resolve("half_slope.json"));
        List<double[]> corners = sections.stream().flatMap(section -> List.of(section).stream()).toList();

        assertFalse(sections.isEmpty());
        // it meets the flat plate in the middle of the block, at the plate's height, and comes down past the block edge
        assertEquals(8, corners.stream().mapToDouble(corner -> corner[0]).max().orElseThrow(), TOLERANCE, "slope middle");
        assertEquals(plateTop, corners.stream().mapToDouble(corner -> corner[1]).max().orElseThrow(), TOLERANCE, "slope top");
        assertTrue(corners.stream().anyMatch(corner -> corner[0] < 0 && corner[1] < 0), "slope does not come down");
        // the last piece hangs straight down, not further out than the old fender ends
        assertTrue(corners.stream().allMatch(corner -> corner[0] >= -4 - TOLERANCE), "slope reaches past z -4");

        for (double wheelCentreZ : WHEEL_CENTRES_Z) {
            for (double[][] section : sections) {
                double distance = distanceToSection(section, wheelCentreZ, WHEEL_CENTRE_Y);

                assertTrue(distance > TYRE_CORNER_RADIUS,
                    "a slope piece is " + distance + " px from a wheel at z " + wheelCentreZ);
            }
        }
    }

    /**
     * The side view (z, y) of every element: its four corners, turned by its rotation about the x axis. One element
     * per line.
     */
    private static List<double[][]> crossSections(Path model) throws IOException {
        List<double[][]> sections = new ArrayList<>();

        for (String line : Files.readAllLines(model)) {
            Matcher from = FROM.matcher(line);
            Matcher to = TO.matcher(line);

            if (!from.find() || !to.find()) {
                continue;
            }

            double[] fromPoint = parseNumbers(from.group(1));
            double[] toPoint = parseNumbers(to.group(1));
            double[][] corners = {
                {fromPoint[2], fromPoint[1]}, {toPoint[2], fromPoint[1]}, {toPoint[2], toPoint[1]}, {fromPoint[2], toPoint[1]}
            };
            Matcher angle = ANGLE.matcher(line);

            if (!angle.find()) {
                sections.add(corners);
                continue;
            }

            Matcher axis = AXIS.matcher(line);
            Matcher origin = ORIGIN.matcher(line);
            double degrees = Double.parseDouble(angle.group(1));

            assertTrue(axis.find() && axis.group(1).equals("x"), "the side view only turns about x: " + line);
            assertTrue(origin.find(), "rotation without origin: " + line);
            assertTrue(ALLOWED_ANGLES.contains(degrees), "Minecraft does not allow the angle " + degrees);
            sections.add(turnAboutX(corners, parseNumbers(origin.group(1)), Math.toRadians(degrees)));
        }

        return sections;
    }

    /** Minecraft turns +y towards +z for a positive angle about x. */
    private static double[][] turnAboutX(double[][] corners, double[] origin, double radians) {
        double[][] turned = new double[corners.length][];

        for (int index = 0; index < corners.length; index++) {
            double offsetZ = corners[index][0] - origin[2];
            double offsetY = corners[index][1] - origin[1];

            turned[index] = new double[] {
                origin[2] + offsetY * Math.sin(radians) + offsetZ * Math.cos(radians),
                origin[1] + offsetY * Math.cos(radians) - offsetZ * Math.sin(radians)
            };
        }

        return turned;
    }

    /** Distance from a point to a convex four-corner section; 0 inside it. */
    private static double distanceToSection(double[][] section, double z, double y) {
        double nearest = Double.MAX_VALUE;
        boolean inside = true;
        double firstSide = 0;

        for (int index = 0; index < section.length; index++) {
            double[] start = section[index];
            double[] end = section[(index + 1) % section.length];
            double edgeZ = end[0] - start[0];
            double edgeY = end[1] - start[1];
            double side = Math.signum(edgeZ * (y - start[1]) - edgeY * (z - start[0]));
            double along = Math.clamp(((z - start[0]) * edgeZ + (y - start[1]) * edgeY) / (edgeZ * edgeZ + edgeY * edgeY), 0, 1);

            nearest = Math.min(nearest, Math.hypot(z - start[0] - along * edgeZ, y - start[1] - along * edgeY));

            if (index == 0) {
                firstSide = side;
            }

            if (side != firstSide) {
                inside = false;
            }
        }

        return inside ? 0 : nearest;
    }

    private static double[] parseNumbers(String numbers) {
        String[] parts = numbers.trim().split(",");

        return new double[] {
            Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())
        };
    }
}
