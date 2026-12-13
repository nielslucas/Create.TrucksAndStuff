package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * The Truck Grille Block is the grille as a full block, drawn facing north: the rim flush with the block's front, the
 * slats 2 px in, and behind them a body whose front is the dark back plate and whose other sides are Truck Casing. A
 * Truck Grille and a Truck Grille Block turn into each other one for one in the crafting table.
 */
class TruckGrilleBlockDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path MODELS = ASSETS.resolve("models/block/truck_grille_block");
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final double TOLERANCE = 0.01;
    private static final Map<String, Integer> FACING_ROTATIONS = Map.of("north", 0, "east", 90, "south", 180, "west", 270);
    private static final List<String> SIDES = List.of("up", "down", "left", "right");

    @Test
    void bodyIsCasingBehindTheSlats() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve("body.json"));

        assertEquals(9, boxes.size());
        assertArrayEquals(new double[] {0, 0, 4}, boxes.getFirst()[0], TOLERANCE, "body from");
        assertArrayEquals(new double[] {16, 16, 16}, boxes.getFirst()[1], TOLERANCE, "body to");

        for (int slat = 0; slat < 8; slat++) {
            double[][] box = boxes.get(slat + 1);

            assertArrayEquals(new double[] {2 * slat + 1, 0, 2}, box[0], TOLERANCE, "slat " + slat + " from");
            assertArrayEquals(new double[] {2 * slat + 2, 16, 4}, box[1], TOLERANCE, "slat " + slat + " to");
        }

        String body = elementLines("body").getFirst();

        for (String side : List.of("east", "west", "up", "down", "south")) {
            assertTrue(body.contains("\"" + side + "\": {\"texture\": \"#casing\", \"cullface\": \"" + side + "\"}"), side);
        }

        assertTrue(body.contains("\"north\": {\"texture\": \"#back\"}"), "back plate");
    }

    @Test
    void rimsAreFlushWithTheFront() throws IOException {
        assertOneBox("rim_up", new double[] {0, 14, 0}, new double[] {16, 16, 4});
        assertOneBox("rim_down", new double[] {0, 0, 0}, new double[] {16, 2, 4});
        assertOneBox("rim_left", new double[] {14, 0, 0}, new double[] {16, 16, 4});
        assertOneBox("rim_right", new double[] {0, 0, 0}, new double[] {2, 16, 4});

        for (String model : List.of("body", "rim_up", "rim_down", "rim_left", "rim_right", "single")) {
            assertFalse(Files.readString(MODELS.resolve(model + ".json")).contains("\"uv\""), model + " has a fixed uv");
        }
    }

    @Test
    void blockstateShowsTheBodyAndEveryOpenRim() throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/truck_grille_block.json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(20, parts.size());

        for (Map.Entry<String, Integer> facing : FACING_ROTATIONS.entrySet()) {
            String when = "\"facing\": \"" + facing.getKey() + "\"";
            String rotation = "\"y\": " + facing.getValue();

            assertTrue(parts.stream().anyMatch(part -> part.contains("{\"when\": {" + when + "}")
                && part.contains("truck_grille_block/body\"") && part.contains(rotation)), "body " + facing.getKey());

            for (String side : SIDES) {
                assertTrue(parts.stream().anyMatch(part -> part.contains(when) && part.contains("\"" + side + "\": \"false\"")
                    && part.contains("truck_grille_block/rim_" + side + "\"") && part.contains(rotation)),
                    "rim " + side + " " + facing.getKey());
            }
        }
    }

    @Test
    void grilleAndBlockTurnIntoEachOther() throws IOException {
        assertOneForOne("truck_grille_block", "truck_grille", "truck_grille_block");
        assertOneForOne("truck_grille_from_block", "truck_grille_block", "truck_grille");
    }

    private static void assertOneForOne(String recipeName, String from, String to) throws IOException {
        String recipe = Files.readString(RECIPES.resolve(recipeName + ".json"));

        assertTrue(recipe.contains("\"minecraft:crafting_shapeless\""), recipeName);
        assertEquals(1, recipe.split("\"item\":", -1).length - 1, recipeName + " ingredients");
        assertTrue(recipe.contains("\"item\": \"create_trucksandstuff:" + from + "\""), recipeName + " input");
        assertTrue(recipe.contains("\"id\": \"create_trucksandstuff:" + to + "\""), recipeName + " output");
        assertTrue(recipe.contains("\"count\": 1"), recipeName + " count");
    }

    private static List<String> elementLines(String model) throws IOException {
        return Files.readAllLines(MODELS.resolve(model + ".json")).stream()
            .filter(line -> line.contains("\"from\""))
            .toList();
    }

    private static void assertOneBox(String model, double[] from, double[] to) throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(MODELS.resolve(model + ".json"));

        assertEquals(1, boxes.size(), model);
        assertArrayEquals(from, boxes.getFirst()[0], TOLERANCE, model + " from");
        assertArrayEquals(to, boxes.getFirst()[1], TOLERANCE, model + " to");
    }
}
