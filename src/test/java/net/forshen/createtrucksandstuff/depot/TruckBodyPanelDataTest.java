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
    // every kind of panel (id and English name); they share the edge models
    private static final Map<String, String> PANELS = Map.of("truck_body_panel", "Truck Body Panel",
        "smooth_truck_body_panel", "Smooth Truck Body Panel");
    // the model's edges, drawn on a north panel
    private static final List<String> EDGES = List.of("east", "west", "up", "down");
    // where those edges end up once the panel is turned to each side
    private static final Map<String, List<String>> EDGE_SIDES = Map.of(
        "north", List.of("east", "west", "up", "down"),
        "east", List.of("south", "north", "up", "down"),
        "south", List.of("west", "east", "up", "down"),
        "west", List.of("north", "south", "up", "down"),
        "up", List.of("east", "west", "south", "north"),
        "down", List.of("east", "west", "north", "south"));

    @Test
    void panelIsOneSheetOnTheNorthEdge() throws IOException {
        Path model = ASSETS.resolve("models/block/truck_body_panel.json");
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(model);

        assertEquals(1, boxes.size());
        assertArrayEquals(new double[] {0, 0, 0}, boxes.getFirst()[0], TOLERANCE, "from");
        assertArrayEquals(new double[] {16, 16, 2}, boxes.getFirst()[1], TOLERANCE, "to");

        String text = Files.readString(model);

        assertTrue(text.contains("\"north\": {\"texture\": \"#casing\", \"cullface\": \"north\"}"), "outside");
        assertTrue(text.contains("\"south\": {\"texture\": \"#inside\"}"), "inside");

        for (String edge : EDGES) {
            assertFalse(text.contains("\"" + edge + "\":"), "the sheet has no " + edge + " edge of its own");
        }

        assertTrue(text.contains("\"casing\": \"create_trucksandstuff:block/truck_casing\""));
        assertTrue(text.contains("\"inside\": \"create_trucksandstuff:block/truck_body_panel_inside\""));
    }

    // an edge lies in the plane of the outward face of a panel on that side, so it is left out when that panel is there
    @Test
    void edgesAreSeparateModelsOfOneFaceEach() throws IOException {
        for (String edge : EDGES) {
            Path model = ASSETS.resolve("models/block/truck_body_panel_edge_" + edge + ".json");
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(model);
            String text = Files.readString(model);

            assertEquals(1, boxes.size(), edge);
            assertArrayEquals(new double[] {16, 16, 2}, boxes.getFirst()[1], TOLERANCE, edge + " to");
            assertEquals(1, text.split("\"texture\"", -1).length - 1, edge + " has one face");
            assertTrue(text.contains("\"" + edge + "\": {\"texture\": \"#inside\""), edge);
        }
    }

    @Test
    void blockstateTurnsThePanelToEachSide() throws IOException {
        for (String panel : PANELS.keySet()) {
            assertBlockstateTurnsToEachSide(panel);
        }
    }

    private static void assertBlockstateTurnsToEachSide(String panel) throws IOException {
        List<String> parts = Files.readAllLines(ASSETS.resolve("blockstates/" + panel + ".json")).stream()
            .filter(line -> line.contains("\"apply\""))
            .toList();

        assertEquals(30, parts.size());

        for (String side : SIDES) {
            String rotation = ROTATIONS.get(side);

            assertTrue(parts.stream().anyMatch(part -> part.contains("{\"when\": {\"" + side + "\": \"true\"}")
                && part.contains("\"create_trucksandstuff:block/" + panel + "\"") && part.contains("\"uvlock\": true")
                && part.contains(rotation)), panel + " " + side);

            for (int edgeIndex = 0; edgeIndex < EDGES.size(); edgeIndex++) {
                String edge = EDGES.get(edgeIndex);
                String when = "{\"when\": {\"" + side + "\": \"true\", \"" + EDGE_SIDES.get(side).get(edgeIndex) + "\": \"false\"}";

                assertTrue(parts.stream().anyMatch(part -> part.contains(when)
                    && part.contains("\"create_trucksandstuff:block/truck_body_panel_edge_" + edge + "\"")
                    && part.contains(rotation)), panel + " " + side + " " + edge);
            }
        }

        assertFalse(parts.getFirst().contains("\"x\"") || parts.getFirst().contains("\"y\""), "north is not turned");
    }

    @Test
    void dropsOnePanelPerSide() throws IOException {
        for (String panel : PANELS.keySet()) {
            String lootTable = Files.readString(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + panel + ".json"));

            for (String side : SIDES) {
                assertTrue(lootTable.contains("\"properties\": {\"" + side + "\": \"true\"}"), panel + " " + side);
            }

            assertEquals(6, lootTable.split("minecraft:block_state_property", -1).length - 1, panel);
            assertEquals(7, lootTable.split("\"add\": true", -1).length - 1, panel);
            assertTrue(lootTable.contains("\"count\": -1"), panel);
            assertEquals(7, lootTable.split("\"create_trucksandstuff:" + panel + "\"", -1).length - 1, panel);
            assertFalse(lootTable.contains("shears"), panel);
        }
    }

    @Test
    void fittingTableMakesEightOfEveryKindFromOneCasing() throws IOException {
        for (String panel : PANELS.keySet()) {
            String recipe = Files.readString(DATA.resolve("create_trucksandstuff/recipe/" + panel + ".json"));

            assertTrue(recipe.contains("\"create_trucksandstuff:fitting\""), panel);
            assertTrue(recipe.contains("\"item\": \"create_trucksandstuff:truck_casing\""), panel);
            assertTrue(recipe.contains("\"id\": \"create_trucksandstuff:" + panel + "\""), panel);
            assertTrue(recipe.contains("\"count\": 8"), panel);
        }
    }

    // a panel of the wrong kind is cut into the other kind, one for one
    @Test
    void fittingTableTurnsOneKindIntoAnother() throws IOException {
        for (String panel : PANELS.keySet()) {
            for (String other : PANELS.keySet()) {
                if (other.equals(panel)) {
                    continue;
                }

                String recipe = Files.readString(DATA.resolve("create_trucksandstuff/recipe/" + panel + "_from_" + other + ".json"));

                assertTrue(recipe.contains("\"create_trucksandstuff:fitting\""), panel + " from " + other);
                assertTrue(recipe.contains("\"item\": \"create_trucksandstuff:" + other + "\""), panel + " from " + other);
                assertTrue(recipe.contains("\"id\": \"create_trucksandstuff:" + panel + "\""), panel + " from " + other);
                assertTrue(recipe.contains("\"count\": 1"), panel + " from " + other);
            }
        }
    }

    @Test
    void hasNameTooltipAndPickaxeTag() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));
        String pickaxe = Files.readString(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json"));

        for (Map.Entry<String, String> panel : PANELS.entrySet()) {
            String key = "\"block.create_trucksandstuff." + panel.getKey();

            assertTrue(lang.contains(key + "\": \"" + panel.getValue() + "\""), panel.getKey());
            assertTrue(lang.contains(key + ".tooltip.summary\""), panel.getKey());
            assertTrue(pickaxe.contains("\"create_trucksandstuff:" + panel.getKey() + "\""), panel.getKey());
            assertTrue(Files.isRegularFile(ASSETS.resolve("models/item/" + panel.getKey() + ".json")), panel.getKey());
        }
    }

    // in the hand and in a slot the sheet sits in the middle of the block, not on its north edge
    @Test
    void itemSheetSitsInTheMiddle() throws IOException {
        Path model = ASSETS.resolve("models/item/truck_body_panel.json");
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(model);

        assertEquals(1, boxes.size());
        assertArrayEquals(new double[] {0, 0, 7}, boxes.getFirst()[0], TOLERANCE, "from");
        assertArrayEquals(new double[] {16, 16, 9}, boxes.getFirst()[1], TOLERANCE, "to");
        assertTrue(Files.readString(model).contains("\"north\": {\"texture\": \"#casing\"}"), "outside");

        String smooth = Files.readString(ASSETS.resolve("models/item/smooth_truck_body_panel.json"));

        assertTrue(smooth.contains("\"parent\": \"create_trucksandstuff:item/truck_body_panel\""));
        assertTrue(smooth.contains("\"casing\": \"create_trucksandstuff:block/truck_body_panel_inside\""));
    }

    // the smooth panel is the plain steel of a panel's inside on both faces
    @Test
    void smoothPanelIsPlainSteelOutsideToo() throws IOException {
        String model = Files.readString(ASSETS.resolve("models/block/smooth_truck_body_panel.json"));

        assertTrue(model.contains("\"parent\": \"create_trucksandstuff:block/truck_body_panel\""));
        assertTrue(model.contains("\"casing\": \"create_trucksandstuff:block/truck_body_panel_inside\""));
        assertTrue(model.contains("\"particle\": \"create_trucksandstuff:block/truck_body_panel_inside\""));
    }

    @Test
    void insideTextureExists() {
        assertTrue(Files.isRegularFile(ASSETS.resolve("textures/block/truck_body_panel_inside.png")));
    }
}
