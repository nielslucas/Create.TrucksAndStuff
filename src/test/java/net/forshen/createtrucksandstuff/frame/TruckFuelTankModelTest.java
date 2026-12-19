package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The fuel tank is built per half (north, z 0-8) like the fender: a plain middle where a tank joins it, a cap at the
 * block's end where none does. It stays inside its block and under the frame rails' fender height.
 */
class TruckFuelTankModelTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block/truck_fuel_tank");
    private static final double TANK_TOP = 14;

    @Test
    void halvesStayInsideTheirHalfAndUnderTheTop() throws IOException {
        for (String model : List.of("half_middle", "half_end")) {
            for (double[][] box : TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"))) {
                assertTrue(box[0][0] >= 0 && box[1][0] <= 16, model + " x " + box[0][0] + "-" + box[1][0]);
                assertTrue(box[0][1] >= 0 && box[1][1] <= TANK_TOP, model + " y " + box[0][1] + "-" + box[1][1]);
                assertTrue(box[0][2] >= 0 && box[1][2] <= 8, model + " z " + box[0][2] + "-" + box[1][2]);
            }
        }
    }

    @Test
    void middleRunsThroughAndEndHasACap() throws IOException {
        double[][] body = TruckFrameModelTest.readBoxes(MODELS.resolve("half_middle.json")).getFirst();
        List<double[][]> end = TruckFrameModelTest.readBoxes(MODELS.resolve("half_end.json"));

        assertEquals(0, body[0][2], "middle starts at the block's end");
        assertEquals(8, body[1][2], "middle reaches the block's middle");
        assertTrue(end.stream().anyMatch(box -> box[0][2] == 0 && box[0][0] < body[0][0] && box[1][0] > body[1][0]),
            "no cap wider than the tank at the block's end");
        assertTrue(end.stream().anyMatch(box -> box[1][2] == 8), "end does not reach the block's middle");
    }

    @Test
    void blockstateHasEveryHalf() throws IOException {
        String blockstate = Files.readString(ASSETS.resolve("blockstates/truck_fuel_tank.json"));

        for (String axis : List.of("x", "z")) {
            for (String side : List.of("joined_north", "joined_south")) {
                for (String joined : List.of("true", "false")) {
                    String when = "{\"axis\": \"" + axis + "\", \"" + side + "\": \"" + joined + "\"}";

                    assertTrue(blockstate.contains(when), "missing " + when);
                }
            }

            String panel = "{\"axis\": \"" + axis + "\", \"panel\": \"true\"}, \"apply\": {\"model\": "
                + "\"create_trucksandstuff:block/truck_fender/half_flat\"";

            assertTrue(blockstate.contains(panel), "no fender plate on top for axis " + axis);
        }
    }
}
