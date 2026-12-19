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
 * connected ones). The grid can only show one result for one item, so no two of them may start from the same item. Other
 * shape changes (fender, grille) go through the stonecutter.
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

    // the fender shapes are cut into each other in the stonecutter, so the one-item crafting recipe of each stays free
    // for its light <-> Industrial twin
    @Test
    void stonecutterTurnsEveryFenderShapeIntoTheOthers() throws IOException {
        List<String> fenders = List.of("truck_fender", "truck_fender_half_block", "truck_fender_full_block");

        for (String prefix : List.of("", "industrial_")) {
            for (String result : fenders) {
                for (String ingredient : fenders) {
                    if (result.equals(ingredient)) {
                        continue;
                    }

                    assertCut(prefix + ingredient, prefix + result);
                }
            }
        }
    }

    // the Grille Block is crafted; the thin Truck Grille is only cut from it, never back
    @Test
    void stonecutterCutsTheGrilleFromTheBlock() throws IOException {
        for (String prefix : List.of("", "industrial_")) {
            assertCut(prefix + "truck_grille_block", prefix + "truck_grille");
            assertFalse(Files.exists(RECIPES.resolve(prefix + "truck_grille_block_from_" + prefix + "truck_grille.json")),
                prefix + "truck_grille_block from the grille");
        }

        String crafted = read(RECIPES.resolve("truck_grille_block.json"));

        assertTrue(crafted.contains("\"type\":\"minecraft:crafting_shaped\""), "grille block crafted");
        assertTrue(crafted.contains("\"result\":{\"id\":\"create_trucksandstuff:truck_grille_block\",\"count\":1}"),
            "one grille block");
        assertFalse(Files.exists(RECIPES.resolve("truck_grille.json")), "truck grille crafted");
    }

    private static void assertCut(String ingredient, String result) throws IOException {
        Path recipe = RECIPES.resolve(result + "_from_" + ingredient + ".json");
        String text = read(recipe);

        assertTrue(text.contains("\"type\":\"minecraft:stonecutting\""), recipe.toString());
        assertTrue(text.contains("\"ingredient\":{\"item\":\"create_trucksandstuff:" + ingredient + "\"}"), recipe.toString());
        assertTrue(text.contains("\"result\":{\"id\":\"create_trucksandstuff:" + result + "\",\"count\":1}"),
            recipe.toString());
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
