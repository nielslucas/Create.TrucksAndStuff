package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The Truck Saddle is half a block high; the Truck Kingpin in the block above is a flat plate with a pin poking out of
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
    void lockFillsTheSlotBehindThePin() throws IOException {
        for (String model : List.of("truck_saddle_lock", "industrial_truck_saddle_lock")) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

            assertEquals(1, boxes.size(), model);
            // between the two rear plates, from the pin (z 6-10) to the rear edge, level with the plate
            assertArrayEquals(new double[][] {{4, 5, 10}, {12, 8, 16}}, boxes.getFirst(), model);
        }
    }

    @Test
    void kingpinIsAPlateWithAPinIntoTheSaddle() throws IOException {
        for (String model : List.of("truck_kingpin", "industrial_truck_kingpin")) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

            assertLoadable(model, boxes);
            assertTrue(boxes.stream().anyMatch(box -> box[0][1] == 0 && box[1][0] - box[0][0] == 16),
                model + ": no full plate at the bottom of the block");
            // the pin pokes through the gap down into the slot of the half-block saddle below (its plate top is y -8),
            // straight or stepped: a boss and collar may stack between it and the plate
            double[][] pin = boxes.stream()
                .filter(box -> box[0][1] < -8 && box[1][0] - box[0][0] <= 4)
                .findFirst()
                .orElse(null);

            assertTrue(pin != null, model + ": no pin reaching into the saddle");
            assertTrue(reachesPlate(pin, boxes), model + ": pin not joined to the plate");
        }
    }

    // whether boxes stacked on top of each other, each around the pin, run from the pin's top up to y 0
    private static boolean reachesPlate(double[][] pin, List<double[][]> boxes) {
        double top = pin[1][1];

        while (top < 0) {
            double from = top;
            double[][] above = boxes.stream()
                .filter(box -> box[0][1] == from && box[0][0] <= pin[0][0] && box[1][0] >= pin[1][0]
                    && box[0][2] <= pin[0][2] && box[1][2] >= pin[1][2])
                .findFirst()
                .orElse(null);

            if (above == null) {
                return false;
            }

            top = above[1][1];
        }

        return top == 0;
    }

    @Test
    void blockstatesHaveEveryDirection() throws IOException {
        String saddle = Files.readString(ASSETS.resolve("blockstates/truck_saddle.json"));
        String kingpin = Files.readString(ASSETS.resolve("blockstates/truck_kingpin.json"));

        for (String facing : List.of("north", "east", "south", "west")) {
            assertTrue(saddle.contains("{\"facing\": \"" + facing + "\"}"), "saddle has no " + facing);
            assertTrue(saddle.contains("{\"facing\": \"" + facing + "\", \"closed\": \"true\"}"), "saddle has no closed " + facing);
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
