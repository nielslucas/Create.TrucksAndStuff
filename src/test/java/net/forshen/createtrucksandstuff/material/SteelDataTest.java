package net.forshen.createtrucksandstuff.material;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Steel Ingot and Steel Sheet: names, models, textures, recipes and common tags. */
public class SteelDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final Path COMMON_ITEM_TAGS = Path.of("src/main/resources/data/c/tags/item");

    @Test
    void steelItemsHaveEnglishNames() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        assertTrue(lang.contains("\"item.create_trucksandstuff.steel_ingot\": \"Steel Ingot\""));
        assertTrue(lang.contains("\"item.create_trucksandstuff.steel_sheet\": \"Steel Sheet\""));
    }

    @Test
    void steelItemModelsPointAtExistingTextures() throws IOException {
        for (String item : new String[] {"steel_ingot", "steel_sheet"}) {
            String model = Files.readString(ASSETS.resolve("models/item/" + item + ".json"));

            assertTrue(model.contains("\"create_trucksandstuff:item/" + item + "\""), item);
            assertTrue(Files.exists(ASSETS.resolve("textures/item/" + item + ".png")), item);
        }
    }

    @Test
    void steelIngotIsHeatedMixingOfIronAndCoal() throws IOException {
        String recipe = Files.readString(RECIPES.resolve("steel_ingot.json"));

        assertTrue(recipe.contains("\"create:mixing\""));
        assertTrue(recipe.contains("\"heat_requirement\": \"heated\""));
        assertTrue(recipe.contains("\"tag\": \"c:ingots/iron\""));
        assertTrue(recipe.contains("\"tag\": \"minecraft:coals\""));
        assertTrue(recipe.contains("\"create_trucksandstuff:steel_ingot\""));
    }

    @Test
    void steelSheetIsPressedFromAnySteelIngot() throws IOException {
        String recipe = Files.readString(RECIPES.resolve("steel_sheet.json"));

        assertTrue(recipe.contains("\"create:pressing\""));
        assertTrue(recipe.contains("\"tag\": \"c:ingots/steel\""));
        assertTrue(recipe.contains("\"create_trucksandstuff:steel_sheet\""));
        assertFalse(recipe.contains("\"item\": \"create_trucksandstuff:steel_ingot\""));
    }

    @Test
    void truckPartsUseSteelPlates() throws IOException {
        for (String part : new String[] {
            "waterjet_cutting/steel_frame", "steel_deck", "welding/truck_frame", "welding/truck_fuel_tank",
            "waterjet_cutting/truck_grille", "waterjet_cutting/truck_bull_bar", "welding/truck_cab_door"
        }) {
            String recipe = Files.readString(RECIPES.resolve(part + ".json"));

            assertTrue(recipe.contains("\"tag\": \"c:plates/steel\""), part);
            assertFalse(recipe.contains("create:iron_sheet"), part);
            assertFalse(recipe.contains("c:plates/iron"), part);
            assertFalse(recipe.contains("create_trucksandstuff:steel_sheet"), part);
        }
    }

    /** Like Create's Fluid Pipe, in steel. */
    @Test
    void aSteelPipeIsCraftedLikeAFluidPipe() throws IOException {
        Map<String, String> patterns = Map.of("steel_fluid_pipe", "[\"SIS\"]", "steel_fluid_pipe_vertical", "[\"S\",\"I\",\"S\"]");

        for (Map.Entry<String, String> pattern : patterns.entrySet()) {
            String recipe = Files.readString(RECIPES.resolve(pattern.getKey() + ".json")).replaceAll("\\s+", "");

            assertTrue(recipe.contains("\"pattern\":" + pattern.getValue()), pattern.getKey());
            assertTrue(recipe.contains("\"key\":{\"I\":{\"tag\":\"c:ingots/steel\"},\"S\":{\"tag\":\"c:plates/steel\"}}"),
                pattern.getKey());
            assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_fluid_pipe\",\"count\":4"), pattern.getKey());
        }
    }

    @Test
    void threeSheetsMakeSixDecks() throws IOException {
        String recipe = Files.readString(RECIPES.resolve("steel_deck.json")).replaceAll("\\s+", "");

        assertTrue(recipe.contains("\"pattern\":[\"III\"]"));
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_deck\",\"count\":6"));
    }

    // one frame for every pane and every flatbed, and an Industrial frame makes the Industrial ones
    @Test
    void framesHoldGlassOrPlanks() throws IOException {
        assertFrameMakes("", "steel_glass_pane", "truck_flatbed");
        assertFrameMakes("industrial_", "industrial_steel_glass_pane_from_industrial_steel_frame",
            "industrial_truck_flatbed_from_industrial_steel_frame");
    }

    private static void assertFrameMakes(String prefix, String paneFile, String flatbedFile) throws IOException {
        String pane = Files.readString(RECIPES.resolve(paneFile + ".json")).replaceAll("\\s+", "");
        String flatbed = Files.readString(RECIPES.resolve(flatbedFile + ".json")).replaceAll("\\s+", "");
        String frame = "{\"item\":\"create_trucksandstuff:" + prefix + "steel_frame\"}";

        assertTrue(pane.contains("\"pattern\":[\"FFF\",\"FGF\",\"FFF\"]"), paneFile);
        assertTrue(pane.contains("\"F\":" + frame + ",\"G\":{\"item\":\"minecraft:glass\"}"), paneFile);
        assertTrue(pane.contains("\"id\":\"create_trucksandstuff:" + prefix + "steel_glass_pane\",\"count\":8"), paneFile);
        assertTrue(flatbed.contains("\"ingredients\":[" + frame + ",{\"tag\":\"minecraft:planks\"}]"), flatbedFile);
        assertTrue(flatbed.contains("\"id\":\"create_trucksandstuff:" + prefix + "truck_flatbed\",\"count\":1"),
            flatbedFile);
    }

    @Test
    void steelIsInCommonTags() throws IOException {
        String ingots = Files.readString(COMMON_ITEM_TAGS.resolve("ingots/steel.json"));
        String plates = Files.readString(COMMON_ITEM_TAGS.resolve("plates/steel.json"));

        assertTrue(ingots.contains("\"create_trucksandstuff:steel_ingot\""));
        assertTrue(ingots.contains("\"replace\": false"));
        assertTrue(plates.contains("\"create_trucksandstuff:steel_sheet\""));
        assertTrue(plates.contains("\"replace\": false"));
        assertTrue(Files.readString(COMMON_ITEM_TAGS.resolve("ingots.json")).contains("\"#c:ingots/steel\""));
        assertTrue(Files.readString(COMMON_ITEM_TAGS.resolve("plates.json")).contains("\"#c:plates/steel\""));
    }
}
