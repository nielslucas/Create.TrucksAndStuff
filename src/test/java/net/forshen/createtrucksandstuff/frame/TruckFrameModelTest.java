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
 * The frame stays in the top half of its block: its top is the block's top, so blocks built on it sit flush, and the
 * tyres and fenders show below it. Reads the block model (one element per line) as text, in model pixels.
 */
public class TruckFrameModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block/truck_frame");
    private static final double TOLERANCE = 0.01;

    private static final Pattern FROM = Pattern.compile("\"from\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TO = Pattern.compile("\"to\"\\s*:\\s*\\[([^\\]]*)\\]");

    @Test
    void frameStaysInTheTopHalf() throws IOException {
        List<double[][]> frame = readBoxes(MODELS.resolve("frame.json"));

        assertFalse(frame.isEmpty());
        assertTrue(frame.stream().allMatch(box -> box[0][1] >= 8 - TOLERANCE), "frame reaches below 8 px");
        assertEquals(16, frame.stream().mapToDouble(box -> box[1][1]).max().orElseThrow(), TOLERANCE, "frame top");
    }

    @Test
    void frameIsAsWideAsTheBlock() throws IOException {
        List<double[][]> frame = readBoxes(MODELS.resolve("frame.json"));

        assertEquals(0, frame.stream().mapToDouble(box -> box[0][0]).min().orElseThrow(), TOLERANCE, "left side");
        assertEquals(16, frame.stream().mapToDouble(box -> box[1][0]).max().orElseThrow(), TOLERANCE, "right side");
    }

    @Test
    void frameStaysInItsOwnBlock() throws IOException {
        // the bogey in the frame row has Create's bogey top in its top half (y 7-16): rails reaching into it z-fight
        try (Stream<Path> models = Files.list(MODELS)) {
            for (Path model : models.toList()) {
                for (double[][] box : readBoxes(model)) {
                    assertTrue(box[0][0] >= -TOLERANCE && box[1][0] <= 16 + TOLERANCE, model + " leaves its block along x");
                    assertTrue(box[0][2] >= -TOLERANCE && box[1][2] <= 16 + TOLERANCE, model + " leaves its block along z");
                }
            }
        }
    }

    /** The from and to corner of every element (one element per line). */
    public static List<double[][]> readBoxes(Path model) throws IOException {
        List<double[][]> boxes = new ArrayList<>();

        for (String line : Files.readAllLines(model)) {
            Matcher from = FROM.matcher(line);
            Matcher to = TO.matcher(line);

            if (!from.find() || !to.find()) {
                continue;
            }

            boxes.add(new double[][] {parseNumbers(from.group(1)), parseNumbers(to.group(1))});
        }

        return boxes;
    }

    private static double[] parseNumbers(String numbers) {
        String[] parts = numbers.trim().split(",");

        return new double[] {
            Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim()), Double.parseDouble(parts[2].trim())
        };
    }
}
