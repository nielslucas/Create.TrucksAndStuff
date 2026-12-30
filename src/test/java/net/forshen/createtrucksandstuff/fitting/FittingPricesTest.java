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
 * The Fitting Table makes nearly every steel part from ingots or sheets alone, one at a time. It needs no machine, so a
 * part a machine makes costs about twice the steel here. Prices are in steel for one craft.
 */
class FittingPricesTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe/fitting");
    private static final String STEEL = "\"ingredient\":[{\"tag\":\"c:ingots/steel\"},{\"tag\":\"c:plates/steel\"}],";

    private static final Map<String, Integer> PRICES = Map.ofEntries(
        Map.entry("steel_beam", 1),
        Map.entry("steel_panel", 1),
        Map.entry("smooth_steel_panel", 1),
        Map.entry("steel_slab", 2),
        Map.entry("steel_stairs", 3),
        Map.entry("steel_deck", 1),
        Map.entry("truck_grille", 2),
        Map.entry("truck_exhaust_pipe", 2),
        Map.entry("truck_frame", 3),
        Map.entry("truck_cab_door", 3),
        Map.entry("truck_bull_bar", 4),
        Map.entry("truck_fuel_tank", 4),
        Map.entry("truck_saddle", 4),
        Map.entry("truck_kingpin", 4),
        Map.entry("truck_fender", 8),
        Map.entry("truck_fender_half_block", 8),
        Map.entry("truck_fender_full_block", 8),
        Map.entry("truck_grille_block", 10));

    @Test
    void everyPartHasItsPrice() throws IOException {
        try (Stream<Path> files = Files.list(RECIPES)) {
            assertEquals(PRICES.size(), files.count());
        }

        for (Map.Entry<String, Integer> part : PRICES.entrySet()) {
            String recipe = Files.readString(RECIPES.resolve(part.getKey() + ".json")).replaceAll("\\s+", "");
            // a panel is an eighth of a block, so one ingot makes two
            int made = part.getKey().endsWith("panel") ? 2 : 1;

            assertTrue(recipe.contains(STEEL), part.getKey() + " steel");
            assertTrue(recipe.contains("\"ingredient_count\":" + part.getValue() + ","), part.getKey() + " price");
            assertTrue(recipe.contains("\"result\":{\"id\":\"create_trucksandstuff:" + part.getKey() + "\",\"count\":"
                + made + "}"),
                part.getKey() + " result");
        }
    }
}
