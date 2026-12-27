package net.forshen.createtrucksandstuff.material;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
        for (String item : new String[] {"steel_ingot", "steel_nugget", "steel_sheet"}) {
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

    // the Waterjet pays in nuggets: nine must be worth exactly one ingot, both ways
    @Test
    void nineNuggetsAreOneIngot() throws IOException {
        String toNuggets = Files.readString(RECIPES.resolve("steel_nugget.json"));
        String toIngot = Files.readString(RECIPES.resolve("steel_ingot_from_nuggets.json"));

        assertTrue(toNuggets.contains("\"id\": \"create_trucksandstuff:steel_nugget\", \"count\": 9"));
        assertTrue(toIngot.contains("\"NNN\",\n    \"NNN\",\n    \"NNN\"") || toIngot.contains("\"NNN\",\r\n    \"NNN\",\r\n    \"NNN\""));
        assertTrue(toIngot.contains("\"id\": \"create_trucksandstuff:steel_ingot\", \"count\": 1"));
    }

    @Test
    void truckPartsUseSteelPlates() throws IOException {
        for (String part : new String[] {
            "truck_casing", "truck_frame", "truck_fuel_tank", "truck_saddle", "truck_kingpin", "truck_flatbed", "truck_steel_deck", "truck_exhaust_pipe", "truck_grille_block",
            "truck_bull_bar", "truck_cab_door"
        }) {
            String recipe = Files.readString(RECIPES.resolve(part + ".json"));

            assertTrue(recipe.contains("\"tag\": \"c:plates/steel\""), part);
            assertFalse(recipe.contains("create:iron_sheet"), part);
            assertFalse(recipe.contains("c:plates/iron"), part);
            assertFalse(recipe.contains("create_trucksandstuff:steel_sheet"), part);
        }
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
