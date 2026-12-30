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
 * Everything that turns one item into another is made at the Fitting Table: parts cut from a casing or deck, and
 * swaps between twins (light and Industrial, plain and connected). Its menu shows every result of an item.
 */
class OneItemRecipesTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final Pattern FITTING = Pattern.compile("\\{\"type\":\"create_trucksandstuff:fitting\","
        + "\"ingredient\":\\{\"item\":\"([^\"]+)\"},\"result\":\\{\"id\":\"([^\"]+)\",\"count\":\\d+}}");
    private static final Pattern ONE_ITEM_ELSEWHERE = Pattern.compile(
        "\"type\":\"minecraft:stonecutting\"|\"type\":\"minecraft:crafting_shapeless\".*\"ingredients\":\\[\\{[^}]*}]");
    private static final int FITTING_RECIPES = 96;

    @Test
    void oneItemRecipesAreAtTheFittingTable() throws IOException {
        int fittingRecipes = 0;

        for (Path recipe : recipes()) {
            String text = read(recipe);

            assertFalse(ONE_ITEM_ELSEWHERE.matcher(text).find(), recipe + " belongs at the Fitting Table");

            if (FITTING.matcher(text).matches()) {
                fittingRecipes++;
            }
        }

        assertEquals(FITTING_RECIPES, fittingRecipes);
    }

    @Test
    void noItemMakesTheSameThingTwice() throws IOException {
        Map<String, Path> recipeByItems = new HashMap<>();

        for (Path recipe : recipes()) {
            Matcher matcher = FITTING.matcher(read(recipe));

            if (!matcher.matches()) {
                continue;
            }

            String items = matcher.group(1) + " into " + matcher.group(2);
            Path earlier = recipeByItems.put(items, recipe);

            assertNull(earlier, items + " is made by " + earlier + " and " + recipe);
        }
    }

    @Test
    void connectedStairsSlabsAndBeamsTurnBothWays() throws IOException {
        for (String plain : List.of("truck_casing_stairs", "industrial_truck_casing_stairs", "truck_casing_slab",
            "industrial_truck_casing_slab", "truck_casing_beam", "industrial_truck_casing_beam")) {
            String connected = plain + "_connected";

            assertTurnsInto(RECIPES.resolve(connected + ".json"), plain, connected);
            assertTurnsInto(RECIPES.resolve(plain + "_from_connected.json"), connected, plain);
        }
    }

    @Test
    void stairsSlabsAndBeamsTurnIndustrialAndBack() throws IOException {
        for (String light : List.of("truck_casing_stairs", "truck_casing_stairs_connected", "truck_casing_slab",
            "truck_casing_slab_connected", "truck_casing_beam", "truck_casing_beam_connected")) {
            String industrial = "industrial_" + light;

            assertTurnsInto(RECIPES.resolve(industrial + "_from_" + light + ".json"), light, industrial);
            assertTurnsInto(RECIPES.resolve(light + "_from_" + industrial + ".json"), industrial, light);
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
        Matcher matcher = FITTING.matcher(read(recipe));

        assertTrue(matcher.matches(), recipe + " is made at the Fitting Table");
        assertEquals("create_trucksandstuff:" + ingredient, matcher.group(1), recipe.toString());
        assertEquals("create_trucksandstuff:" + result, matcher.group(2), recipe.toString());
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
