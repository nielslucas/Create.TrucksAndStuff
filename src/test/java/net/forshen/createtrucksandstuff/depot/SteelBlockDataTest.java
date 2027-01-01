package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Steel Block has the riveted look, and every steel shape has it too; the smooth look is only for the Truck Casing. */
class SteelBlockDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");

    @Test
    void fourSteelIngotsMakeFour() throws IOException {
        String recipe = read(RECIPES.resolve("steel_block.json"));

        assertTrue(recipe.contains("\"pattern\":[\"##\",\"##\"]"));
        assertTrue(recipe.contains("\"tag\":\"c:ingots/steel\""));
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_block\",\"count\":4"));
    }

    // the shape of Minecraft's own stairs, but six of them: one ingot each, like a Steel Block
    @Test
    void stairsAreMadeOfSixSteelIngots() throws IOException {
        String recipe = read(RECIPES.resolve("steel_stairs.json"));

        assertTrue(recipe.contains("\"pattern\":[\"#\",\"##\",\"###\"]"));
        assertTrue(recipe.contains("{\"tag\":\"c:ingots/steel\"}"));
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_stairs\",\"count\":6"));
    }

    @Test
    void threeSteelIngotsMakeSixSlabs() throws IOException {
        String recipe = read(RECIPES.resolve("steel_slab.json"));

        assertTrue(recipe.contains("\"pattern\":[\"###\"]"));
        assertTrue(recipe.contains("{\"tag\":\"c:ingots/steel\"}"));
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:steel_slab\",\"count\":6"));
    }

    @Test
    void onlyTheTruckCasingLooksSmooth() throws IOException {
        for (String folder : List.of("blockstates", "models")) {
            try (Stream<Path> files = Files.walk(ASSETS.resolve(folder))) {
                for (Path file : files.filter(path -> path.toString().endsWith(".json")
                    && !path.getFileName().toString().endsWith("truck_casing.json")
                    && !path.getFileName().toString().contains("encased_steel_fluid_pipe")).toList()) {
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
