package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * The Truck Body Panel is a 2 px sheet drawn on the north edge of the block, with Truck Casing outside and plain steel
 * inside and on its edges. The blockstate turns it to every side that has a panel, and breaking it drops one panel per
 * side.
 */
class TruckBodyPanelDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");
    private static final double TOLERANCE = 0.01;
    private static final List<String> SIDES = List.of("north", "east", "south", "west", "up", "down");
    private static final Map<String, String> ROTATIONS = Map.of("north", "", "east", "\"y\": 90", "south", "\"y\": 180",
        "west", "\"y\": 270", "up", "\"x\": 270", "down", "\"x\": 90");

    @Test
    void panelIsOneSheetOnTheNorthEdge() throws IOException {
        Path model = ASSETS.resolve("models/block/truck_body_panel.json");
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(model);

        assertEquals(1, boxes.size());
        assertArrayEquals(new double[] {0, 0, 0}, boxes.getFirst()[0], TOLERANCE, "from");
        assertArrayEquals(new double[] {16, 16, 2}, boxes.getFirst()[1], TOLERANCE, "to");

        String text = Files.readString(model);

        assertTrue(text.contains("\"north\": {\"texture\": \"#casing\", \"cullface\": \"north\"}"), "outside");

        for (String side : List.of("east", "south", "west", "up", "down")) {
            assertTrue(text.contains("\"" + side + "\": {\"texture\": \"#inside\""), side);
        }

        assertEquals(1, text.split("cullface", -1).length - 1, "only the outside is culled");
        assertTrue(text.contains("\"casing\": \"create_trucksandstuff:block/truck_casing\""));
        assertTrue(text.contains("\"inside\": \"create_trucksandstuff:block/truck_body_panel_inside\""));
    }

    @Test
    void blockstateTurnsThePanelToEachSide() throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/truck_body_panel.json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(6, parts.size());

        for (String side : SIDES) {
            String rotation = ROTATIONS.get(side);

            assertTrue(parts.stream().anyMatch(part -> part.contains("{\"when\": {\"" + side + "\": \"true\"}")
                && part.contains("\"create_trucksandstuff:block/truck_body_panel\"") && part.contains("\"uvlock\": true")
                && part.contains(rotation)), side);
        }

        assertFalse(parts.getFirst().contains("\"x\"") || parts.getFirst().contains("\"y\""), "north is not turned");
    }

    @Test
    void dropsOnePanelPerSide() throws IOException {
        String lootTable = Files.readString(DATA.resolve("create_trucksandstuff/loot_table/blocks/truck_body_panel.json"));

        for (String side : SIDES) {
            assertTrue(lootTable.contains("\"properties\": {\"" + side + "\": \"true\"}"), side);
        }

        assertEquals(6, lootTable.split("minecraft:block_state_property", -1).length - 1);
        assertEquals(7, lootTable.split("\"add\": true", -1).length - 1);
        assertTrue(lootTable.contains("\"count\": -1"));
        assertTrue(lootTable.contains("\"block\": \"create_trucksandstuff:truck_body_panel\""));
        assertFalse(lootTable.contains("shears"));
    }

    @Test
    void stonecutterMakesFourFromOneCasing() throws IOException {
        String recipe = Files.readString(DATA.resolve("create_trucksandstuff/recipe/truck_body_panel.json"));

        assertTrue(recipe.contains("\"minecraft:stonecutting\""));
        assertTrue(recipe.contains("\"item\": \"create_trucksandstuff:truck_casing\""));
        assertTrue(recipe.contains("\"id\": \"create_trucksandstuff:truck_body_panel\""));
        assertTrue(recipe.contains("\"count\": 4"));
    }

    @Test
    void hasNameTooltipAndPickaxeTag() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        assertTrue(lang.contains("\"block.create_trucksandstuff.truck_body_panel\": \"Truck Body Panel\""));
        assertTrue(lang.contains("\"block.create_trucksandstuff.truck_body_panel.tooltip.summary\""));
        assertTrue(Files.readString(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json"))
            .contains("\"create_trucksandstuff:truck_body_panel\""));
    }

    @Test
    void insideTextureExists() {
        assertTrue(Files.isRegularFile(ASSETS.resolve("textures/block/truck_body_panel_inside.png")));
        assertTrue(Files.isRegularFile(ASSETS.resolve("models/item/truck_body_panel.json")));
    }
}
