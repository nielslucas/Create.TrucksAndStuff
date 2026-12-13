package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The truck axle gives back a Truck Casing, and the recipes of the truck casing and depot use the right items. */
public class TruckCasingDataTest {
    private static final Path DATA = Path.of("src/main/resources/data/create_trucksandstuff");

    @Test
    void truckBogeyDropsTruckCasing() throws IOException {
        String lootTable = Files.readString(DATA.resolve("loot_table/blocks/truck_bogey.json"));

        assertTrue(lootTable.contains("\"create_trucksandstuff:truck_casing\""));
        assertFalse(lootTable.contains("\"create:railway_casing\""));
    }

    @Test
    void truckCasingRecipeIsAndesiteCasingPlusSteelSheet() throws IOException {
        String recipe = Files.readString(DATA.resolve("recipe/truck_casing.json"));

        assertTrue(recipe.contains("\"create:item_application\""));
        assertTrue(recipe.contains("\"create:andesite_casing\""));
        assertTrue(recipe.contains("\"c:plates/steel\""));
        assertTrue(recipe.contains("\"create_trucksandstuff:truck_casing\""));
    }

    @Test
    void truckDepotRecipeIsTruckCasingPlusCompassGivesTwo() throws IOException {
        String recipe = Files.readString(DATA.resolve("recipe/truck_depot.json"));

        assertTrue(recipe.contains("\"minecraft:crafting_shapeless\""));
        assertTrue(recipe.contains("\"create_trucksandstuff:truck_casing\""));
        assertTrue(recipe.contains("\"minecraft:compass\""));
        assertTrue(recipe.contains("\"count\": 2"));
        assertTrue(recipe.contains("\"create_trucksandstuff:truck_depot\""));
    }
}
