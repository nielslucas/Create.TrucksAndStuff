package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

    // as Create's Andesite, Copper and Brass Casing: the metal on a stripped log or stripped wood
    @Test
    void truckCasingIsASteelIngotOnAStrippedLog() throws IOException {
        for (String kind : List.of("log", "wood")) {
            String recipe = Files.readString(DATA.resolve("recipe/truck_casing_from_" + kind + ".json"));

            assertTrue(recipe.contains("\"create:item_application\""), kind);
            assertTrue(recipe.contains("\"c:stripped_" + kind + "s\""), kind);
            assertTrue(recipe.contains("\"c:ingots/steel\""), kind);
            assertTrue(recipe.contains("\"create_trucksandstuff:truck_casing\""), kind);
        }

        assertFalse(Files.exists(DATA.resolve("recipe/truck_casing.json")));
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
