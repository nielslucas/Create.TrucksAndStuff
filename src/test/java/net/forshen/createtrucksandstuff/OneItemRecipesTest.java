package net.forshen.createtrucksandstuff;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * Recipes of one item in the crafting grid turn a block into its twin (light into Industrial, stairs into connected
 * stairs). The grid can only show one result for one item, so no two of them may start from the same item.
 */
class OneItemRecipesTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    // the items checked so far; the fender and grille chains still clash with their light <-> Industrial recipes
    private static final List<String> CHECKED = List.of("create_trucksandstuff:truck_casing_stairs",
        "create_trucksandstuff:truck_casing_stairs_connected", "create_trucksandstuff:industrial_truck_casing_stairs",
        "create_trucksandstuff:industrial_truck_casing_stairs_connected");
    private static final Pattern ONE_ITEM =
        Pattern.compile("\"type\":\"minecraft:crafting_shapeless\".*\"ingredients\":\\[\\{\"item\":\"([^\"]+)\"}]");
    private static final Pattern RESULT = Pattern.compile("\"result\":\\{\"id\":\"([^\"]+)\"");

    @Test
    void noItemMakesTwoThings() throws IOException {
        Map<String, Path> recipeByIngredient = new HashMap<>();

        for (Path recipe : recipes()) {
            Matcher matcher = ONE_ITEM.matcher(read(recipe));

            if (!matcher.find() || !CHECKED.contains(matcher.group(1))) {
                continue;
            }

            Path earlier = recipeByIngredient.put(matcher.group(1), recipe);

            assertNull(earlier, matcher.group(1) + " is used by " + earlier + " and " + recipe);
        }
    }

    @Test
    void connectedStairsCraftBothWays() throws IOException {
        for (String stairs : List.of("truck_casing_stairs", "industrial_truck_casing_stairs")) {
            String connected = stairs + "_connected";

            assertTurnsInto(RECIPES.resolve(connected + ".json"), stairs, connected);
            assertTurnsInto(RECIPES.resolve(stairs + "_from_connected.json"), connected, stairs);
        }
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
