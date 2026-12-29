package net.forshen.createtrucksandstuff;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Recipes of one item in the crafting grid turn a block into its twin (light into Industrial, stairs and slabs into
 * connected ones). The grid can only show one result for one item, so no two of them may start from the same item.
 */
class OneItemRecipesTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final Pattern ONE_ITEM =
        Pattern.compile("\"type\":\"minecraft:crafting_shapeless\".*\"ingredients\":\\[\\{\"item\":\"([^\"]+)\"}]");
    private static final Pattern RESULT = Pattern.compile("\"result\":\\{\"id\":\"([^\"]+)\"");

    @Test
    void noItemMakesTwoThings() throws IOException {
        Map<String, Path> recipeByIngredient = new HashMap<>();

        for (Path recipe : recipes()) {
            Matcher matcher = ONE_ITEM.matcher(read(recipe));

            if (!matcher.find()) {
                continue;
            }

            Path earlier = recipeByIngredient.put(matcher.group(1), recipe);

            assertNull(earlier, matcher.group(1) + " is used by " + earlier + " and " + recipe);
        }
    }

    @Test
    void connectedStairsAndSlabsCraftBothWays() throws IOException {
        for (String plain : List.of("truck_casing_stairs", "industrial_truck_casing_stairs", "truck_casing_slab",
            "industrial_truck_casing_slab")) {
            String connected = plain + "_connected";

            assertTurnsInto(RECIPES.resolve(connected + ".json"), plain, connected);
            assertTurnsInto(RECIPES.resolve(plain + "_from_connected.json"), connected, plain);
        }
    }

    // in the grid these already turn into their connected twins, so the Stonecutter swaps them to Industrial and back
    @Test
    void stairsAndSlabsTurnIndustrialInTheStonecutter() throws IOException {
        for (String light : List.of("truck_casing_stairs", "truck_casing_stairs_connected", "truck_casing_slab",
            "truck_casing_slab_connected")) {
            String industrial = "industrial_" + light;

            assertCutsInto(RECIPES.resolve(industrial + "_from_" + light + "_stonecutting.json"), light, industrial);
            assertCutsInto(RECIPES.resolve(light + "_from_" + industrial + "_stonecutting.json"), industrial, light);
        }
    }

    // the grille comes first and goes into the block (see WaterjetRecipesDataTest and WeldingRecipesDataTest)
    @Test
    void noGrilleComesOutOfItsBlock() {
        for (String prefix : List.of("", "industrial_")) {
            String grille = prefix + "truck_grille";

            assertFalse(Files.exists(RECIPES.resolve(grille + "_from_" + grille + "_block.json")), grille);
        }

        assertFalse(Files.exists(RECIPES.resolve("truck_grille.json")), "truck grille crafted");
    }

    private static void assertTurnsInto(Path recipe, String ingredient, String result) throws IOException {
        String text = read(recipe);
        Matcher oneItem = ONE_ITEM.matcher(text);
        Matcher resultMatcher = RESULT.matcher(text);

        assertTrue(oneItem.find(), recipe + " is a one-item recipe");
        assertEquals("create_trucksandstuff:" + ingredient, oneItem.group(1), recipe.toString());
        assertTrue(resultMatcher.find(), recipe + " has a result");
        assertEquals("create_trucksandstuff:" + result, resultMatcher.group(1), recipe.toString());
    }

    private static void assertCutsInto(Path recipe, String ingredient, String result) throws IOException {
        String expected = "{\"type\":\"minecraft:stonecutting\",\"ingredient\":{"
            + "\"item\":\"create_trucksandstuff:" + ingredient
            + "\"},\"result\":{\"id\":\"create_trucksandstuff:" + result + "\",\"count\":1}}";

        assertEquals(expected, read(recipe), recipe.toString());
    }

    private static List<Path> recipes() throws IOException {
        try (Stream<Path> files = Files.list(RECIPES)) {
            return files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
