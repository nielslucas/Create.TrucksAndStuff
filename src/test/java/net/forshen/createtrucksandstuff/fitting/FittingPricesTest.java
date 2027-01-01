package net.forshen.createtrucksandstuff.fitting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The Fitting Table makes nearly every steel part from ingots or sheets alone. It needs no machine, so a
 * part a machine makes costs more steel here, but for the Truck Grille and its block. A Steel Block is one
 * ingot, and the plain shapes cost their part of a block, but for stairs, which cost a whole one.
 */
class FittingPricesTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe/fitting");
    private static final String STEEL = "\"ingredient\":[{\"tag\":\"c:ingots/steel\"},{\"tag\":\"c:plates/steel\"}],";

    private record Price(int steel, int made) {
    }

    private static final Map<String, Price> PRICES = Map.ofEntries(
        Map.entry("steel_frame", new Price(1, 2)),
        Map.entry("steel_beam", new Price(1, 4)),
        Map.entry("steel_panel", new Price(1, 8)),
        Map.entry("smooth_steel_panel", new Price(1, 8)),
        Map.entry("steel_slab", new Price(1, 2)),
        Map.entry("steel_stairs", new Price(1, 1)),
        Map.entry("steel_deck", new Price(1, 2)),
        Map.entry("truck_grille", new Price(1, 1)),
        Map.entry("truck_exhaust_pipe", new Price(2, 1)),
        Map.entry("truck_frame", new Price(3, 1)),
        Map.entry("truck_cab_door", new Price(3, 1)),
        Map.entry("truck_bull_bar", new Price(4, 1)),
        Map.entry("truck_fuel_tank", new Price(4, 1)),
        Map.entry("truck_saddle", new Price(1, 1)),
        Map.entry("truck_kingpin", new Price(1, 1)),
        Map.entry("truck_fender", new Price(2, 1)),
        Map.entry("truck_fender_half_block", new Price(1, 1)),
        Map.entry("truck_fender_full_block", new Price(1, 1)),
        Map.entry("truck_grille_block", new Price(2, 1)));

    @Test
    void everyPartHasItsPrice() throws IOException {
        try (Stream<Path> files = Files.list(RECIPES)) {
            assertEquals(PRICES.size(), files.count());
        }

        for (Map.Entry<String, Price> part : PRICES.entrySet()) {
            String recipe = Files.readString(RECIPES.resolve(part.getKey() + ".json")).replaceAll("\\s+", "");

            assertTrue(recipe.contains(STEEL), part.getKey() + " steel");
            assertTrue(recipe.contains("\"ingredient_count\":" + part.getValue().steel() + ","), part.getKey() + " price");
            assertTrue(recipe.contains("\"result\":{\"id\":\"create_trucksandstuff:" + part.getKey() + "\",\"count\":"
                + part.getValue().made() + "}"),
                part.getKey() + " result");
        }
    }
}
