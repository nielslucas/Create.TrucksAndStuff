package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The Truck Saddle and Truck Kingpin stay inside their block; the saddle's plate is on top, the kingpin's at the bottom. */
class TruckSaddleModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block");

    @Test
    void saddleStaysInsideItsBlockAndReachesTheTop() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve("truck_saddle.json"));

        assertInsideBlock("truck_saddle", boxes);
        assertTrue(boxes.stream().anyMatch(box -> box[1][1] == 16), "no plate reaching the top of the block");
    }

    @Test
    void kingpinStaysInsideItsBlockAndStartsAtTheBottom() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve("truck_kingpin.json"));

        assertInsideBlock("truck_kingpin", boxes);
        assertTrue(boxes.stream().anyMatch(box -> box[0][1] == 0), "no plate starting at the bottom of the block");
    }

    @Test
    void blockstatesHaveEveryDirection() throws IOException {
        String saddle = Files.readString(ASSETS.resolve("blockstates/truck_saddle.json"));
        String kingpin = Files.readString(ASSETS.resolve("blockstates/truck_kingpin.json"));

        for (String facing : List.of("north", "east", "south", "west")) {
            assertTrue(saddle.contains("\"facing=" + facing + "\""), "saddle has no " + facing);
        }

        for (String axis : List.of("x", "z")) {
            assertTrue(kingpin.contains("\"axis=" + axis + "\""), "kingpin has no axis " + axis);
        }
    }

    private static void assertInsideBlock(String model, List<double[][]> boxes) {
        for (double[][] box : boxes) {
            for (int index = 0; index < 3; index++) {
                assertTrue(box[0][index] >= 0 && box[1][index] <= 16, model + " axis " + index + ": "
                    + box[0][index] + "-" + box[1][index]);
            }
        }
    }
}
