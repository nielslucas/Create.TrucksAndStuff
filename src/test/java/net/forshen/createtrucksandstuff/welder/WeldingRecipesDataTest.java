package net.forshen.createtrucksandstuff.welder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Welder is the cheap way to these parts; the Fitting Table makes them for more steel (see FittingPricesTest). */
class WeldingRecipesDataTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final Path WELDS = RECIPES.resolve("welding");
    private static final String STEEL = "{\"tag\":\"c:plates/steel\"}";
    private static final String LAVA = "{\"type\":\"neoforge:single\",\"amount\":100,\"fluid\":\"minecraft:lava\"}";

    private record Weld(int steelSheets, String otherItem, int otherCount, int parts) {
    }

    private static final Map<String, Weld> PARTS = Map.of(
        "truck_fuel_tank", new Weld(2, "", 0, 1),
        "truck_frame", new Weld(3, "", 0, 2),
        "truck_exhaust_pipe", new Weld(1, "", 0, 1),
        "truck_cab_door", new Weld(4, "create_trucksandstuff:steel_glass_pane", 2, 3),
        "truck_bull_bar", new Weld(2, "", 0, 1),
        "truck_fender", new Weld(1, "", 0, 1),
        "truck_grille_block", new Weld(0, "create_trucksandstuff:truck_grille", 1, 1));

    // also made on a crafting table, from the same items
    private static final List<String> STEERING_WHEELS = List.of("truck_steering_wheel", "industrial_truck_steering_wheel");

    // also made on a crafting table, from frames
    private static final String GLASS_PANE = "steel_glass_pane";

    @Test
    void everyPartIsWeldedFromItsOwnSheets() throws IOException {
        try (Stream<Path> files = Files.list(WELDS)) {
            assertEquals(PARTS.size() + STEERING_WHEELS.size() + 1, files.count());
        }

        for (Map.Entry<String, Weld> part : PARTS.entrySet()) {
            String text = read(WELDS.resolve(part.getKey() + ".json"));
            Weld weld = part.getValue();

            assertTrue(text.contains("\"type\":\"create_trucksandstuff:welding\""), part.getKey());
            assertTrue(text.contains(LAVA), part.getKey() + " lava");
            assertTrue(text.contains("\"processing_time\":240"), part.getKey() + " time");
            assertEquals(weld.steelSheets(), count(text, STEEL), part.getKey() + " steel");
            assertEquals(weld.otherCount(), count(text, "{\"item\":\"" + weld.otherItem() + "\"}"), part.getKey());

            String count = weld.parts() == 1 ? "" : ",\"count\":" + weld.parts();

            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + part.getKey() + "\"" + count + "}]"),
                part.getKey() + " result");
        }
    }

    @Test
    void theGrilleGoesOnASteelIngot() throws IOException {
        String text = read(WELDS.resolve("truck_grille_block.json"));

        assertEquals(1, count(text, "{\"tag\":\"c:ingots/steel\"}"));
    }

    @Test
    void aSteeringWheelIsWeldedFromTheSameItemsAsOnACraftingTable() throws IOException {
        for (String wheel : STEERING_WHEELS) {
            String text = read(WELDS.resolve(wheel + ".json"));
            String casing = wheel.replace("steering_wheel", "casing");

            assertTrue(text.contains("\"type\":\"create_trucksandstuff:welding\""), wheel);
            assertTrue(text.contains("\"ingredients\":[{\"item\":\"create_trucksandstuff:" + casing
                + "\"},{\"item\":\"create:copper_valve_handle\"},{\"item\":\"create:precision_mechanism\"},"
                + LAVA + "]"), wheel + " ingredients");
            assertTrue(text.contains("\"processing_time\":240"), wheel + " time");
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + wheel + "\"}]"), wheel + " result");
        }
    }

    /** Like Create's Train Controls, with a Copper Valve Handle as the wheel instead of a lever. */
    @Test
    void aSteeringWheelIsCraftedLikeTrainControls() throws IOException {
        Map<String, String> crafts = Map.of(
            "truck_steering_wheel", "truck_steering_wheel",
            "industrial_truck_steering_wheel_from_industrial_casing", "industrial_truck_steering_wheel");

        for (Map.Entry<String, String> craft : crafts.entrySet()) {
            String text = read(RECIPES.resolve(craft.getKey() + ".json"));
            String wheel = craft.getValue();
            String casing = wheel.replace("steering_wheel", "casing");

            assertTrue(text.contains("\"type\":\"minecraft:crafting_shaped\""), wheel);
            assertTrue(text.contains("\"pattern\":[\"W\",\"C\",\"P\"]"), wheel + " pattern");
            assertTrue(text.contains("\"W\":{\"item\":\"create:copper_valve_handle\"}"), wheel + " handle");
            assertTrue(text.contains("\"C\":{\"item\":\"create_trucksandstuff:" + casing + "\"}"), wheel + " casing");
            assertTrue(text.contains("\"P\":{\"item\":\"create:precision_mechanism\"}"), wheel + " mechanism");
            assertTrue(text.contains("\"id\":\"create_trucksandstuff:" + wheel + "\""), wheel + " result");
        }
    }

    @Test
    void aGlassPaneIsWeldedFromSheetsAndGlass() throws IOException {
        String text = read(WELDS.resolve(GLASS_PANE + ".json"));

        assertTrue(text.contains("\"type\":\"create_trucksandstuff:welding\""));
        assertTrue(text.contains("\"ingredients\":[" + STEEL + "," + STEEL + ",{\"item\":\"minecraft:glass\"}," + LAVA + "]"));
        assertTrue(text.contains("\"processing_time\":240"));
        assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + GLASS_PANE + "\",\"count\":8}]"));
    }

    @Test
    void noneOfThemComesFromACraftingTable() {
        for (String part : PARTS.keySet()) {
            assertFalse(Files.exists(RECIPES.resolve(part + ".json")), part);
        }
    }

    private static int count(String text, String piece) {
        return (text.length() - text.replace(piece, "").length()) / piece.length();
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
