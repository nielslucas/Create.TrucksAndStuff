package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The Truck Saddle is half a block high; the Truck Kingpin in the block above is a flat plate hanging just under its own
 * block (level with a Truck Steel Deck in the top half of the saddle's block) with a pin poking out of
 * its bottom into the saddle's slot. Every element stays where Minecraft loads it (-16 to 32).
 */
class TruckSaddleModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block");

    @Test
    void saddleIsHalfABlockHigh() throws IOException {
        for (String model : List.of("truck_saddle", "industrial_truck_saddle")) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

            assertLoadable(model, boxes);
            assertTrue(boxes.stream().anyMatch(box -> box[1][1] == 8), model + ": no plate reaching y 8");
            assertTrue(boxes.stream().allMatch(box -> box[0][1] >= 0 && box[1][1] <= 8),
                model + ": not inside the lower half of its block");
        }
    }

    @Test
    void kingpinIsAPlateWithAPinIntoTheSaddle() throws IOException {
        for (String model : List.of("truck_kingpin", "industrial_truck_kingpin")) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

            assertLoadable(model, boxes);
            // the plate ends at y 0, the top of the saddle's block, level with a Truck Steel Deck in that block's top half
            assertTrue(boxes.stream().anyMatch(box -> box[1][1] == 0 && box[0][1] >= -4 && box[1][0] - box[0][0] == 16),
                model + ": no full plate just under the block, level with a top-half deck");
            // the pin pokes down from the plate into the slot of the half-block saddle below (its plate top is y -8)
            assertTrue(boxes.stream().anyMatch(box -> box[0][1] < -8 && box[1][0] - box[0][0] <= 4),
                model + ": no pin reaching into the saddle");
        }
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

    private static void assertLoadable(String model, List<double[][]> boxes) {
        for (double[][] box : boxes) {
            for (int index = 0; index < 3; index++) {
                assertTrue(box[0][index] >= -16 && box[1][index] <= 32, model + " axis " + index + ": "
                    + box[0][index] + "-" + box[1][index]);
            }
        }
    }
}
