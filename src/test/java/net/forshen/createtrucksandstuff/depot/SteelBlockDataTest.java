package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Steel Block has the riveted look, and every steel shape has it too; the smooth look is only for the Truck Casing. */
class SteelBlockDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");

    @Test
    void isMadeOfFourSteelIngots() throws IOException {
        String recipe = read(RECIPES.resolve("steel_block.json"));

        assertTrue(recipe.contains("\"pattern\":[\"##\",\"##\"]"));
        assertTrue(recipe.contains("\"tag\":\"c:ingots/steel\""));
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_block\",\"count\":1"));
    }

    // a Steel Block is four ingots, so a shape costs as many as the quarters of a block it fills
    @Test
    void shapesAreMadeOfSteelIngots() throws IOException {
        Map<String, String> piecesByRecipe = Map.of("steel_stairs", "\"pattern\":[\"#\",\"##\"]", "steel_slab",
            "\"pattern\":[\"##\"]");

        for (Map.Entry<String, String> shape : piecesByRecipe.entrySet()) {
            String recipe = read(RECIPES.resolve(shape.getKey() + ".json"));

            assertTrue(recipe.contains(shape.getValue()), shape.getKey());
            assertTrue(recipe.contains("{\"tag\":\"c:ingots/steel\"}"), shape.getKey());
            assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:" + shape.getKey() + "\",\"count\":1"), shape.getKey());
        }
    }

    @Test
    void onlyTheTruckCasingLooksSmooth() throws IOException {
        for (String folder : List.of("blockstates", "models")) {
            try (Stream<Path> files = Files.walk(ASSETS.resolve(folder))) {
                for (Path file : files.filter(path -> path.toString().endsWith(".json")
                    && !path.getFileName().toString().endsWith("truck_casing.json")).toList()) {
                    assertFalse(read(file).contains("truck_casing\""), file + " uses the Truck Casing's look");
                }
            }
        }
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
