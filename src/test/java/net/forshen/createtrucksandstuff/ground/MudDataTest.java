package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Mud, sand and snow to sink into have everything a block needs, and the deep one is made from the soft one. */
class MudDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud", "soft_sand", "deep_sand", "soft_snow", "deep_snow"})
    void hasItsFiles(String mud) {
        assertExists(ASSETS.resolve("blockstates/" + mud + ".json"));
        assertExists(ASSETS.resolve("models/block/" + mud + ".json"));
        assertExists(ASSETS.resolve("models/item/" + mud + ".json"));
        assertExists(ASSETS.resolve("textures/block/" + mud + ".png"));
        assertExists(ASSETS.resolve("textures/block/" + mud + "_rut.png"));
        assertExists(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + mud + ".json"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud", "soft_mud_slab", "deep_mud_slab", "soft_sand", "deep_sand",
        "soft_sand_slab", "deep_sand_slab", "soft_dirt", "soft_grass", "soft_dirt_slab", "soft_grass_slab", "soft_snow",
        "deep_snow", "soft_snow_slab", "deep_snow_slab"})
    void hasANameAndATooltip(String mud) throws IOException {
        String language = read(ASSETS.resolve("lang/en_us.json"));

        assertTrue(language.contains("\"block.create_trucksandstuff." + mud + "\":"), "name");
        assertTrue(language.contains("\"block.create_trucksandstuff." + mud + ".tooltip.summary\":"), "tooltip");
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud", "soft_mud_slab", "deep_mud_slab", "soft_sand", "deep_sand",
        "soft_sand_slab", "deep_sand_slab", "soft_dirt", "soft_grass", "soft_dirt_slab", "soft_grass_slab", "soft_snow",
        "deep_snow", "soft_snow_slab", "deep_snow_slab"})
    void isDugWithAShovel(String mud) throws IOException {
        String shovel = read(DATA.resolve("minecraft/tags/block/mineable/shovel.json"));

        assertTrue(shovel.contains("\"create_trucksandstuff:" + mud + "\""));
    }

    /** They look like Minecraft's own, so the road does not stand out from the land around it. */
    @ParameterizedTest
    @ValueSource(strings = {"soft_dirt", "soft_grass"})
    void softEarthIsEarthToPlants(String earth) throws IOException {
        assertExists(ASSETS.resolve("blockstates/" + earth + ".json"));
        assertExists(ASSETS.resolve("models/item/" + earth + ".json"));
        assertExists(ASSETS.resolve("textures/block/soft_dirt_rut.png"));
        assertExists(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + earth + ".json"));
        assertTrue(read(DATA.resolve("minecraft/tags/block/dirt.json")).contains("\"create_trucksandstuff:" + earth + "\""));
    }

    /** Four in a square already make Sandstone. */
    @Test
    void aRingOfSandMakesSoftSand() throws IOException {
        String recipe = read(DATA.resolve("create_trucksandstuff/recipe/soft_sand.json"));

        assertTrue(recipe.contains("\"pattern\":[\"SSS\",\"SS\",\"SSS\"]"), "pattern, read without its space");
        assertTrue(recipe.contains("\"S\":{\"item\":\"minecraft:sand\"}"), "ingredient");
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:soft_sand\",\"count\":8"), "result");
    }

    @ParameterizedTest
    @CsvSource({"soft_mud, minecraft:mud", "deep_mud, create_trucksandstuff:soft_mud",
        "deep_sand, create_trucksandstuff:soft_sand", "soft_dirt, minecraft:dirt",
        "soft_grass, minecraft:grass_block", "soft_snow, minecraft:snow_block",
        "deep_snow, create_trucksandstuff:soft_snow"})
    void fourInASquareMakeFour(String mud, String ingredient) throws IOException {
        String recipe = read(DATA.resolve("create_trucksandstuff/recipe/" + mud + ".json"));
        String letter = letter(mud);

        assertTrue(recipe.contains("\"pattern\":[\"" + letter + letter + "\",\"" + letter + letter + "\"]"), "pattern");
        assertTrue(recipe.contains("\"" + letter + "\":{\"item\":\"" + ingredient + "\"}"), "ingredient");
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:" + mud + "\",\"count\":4"), "result");
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud", "soft_sand", "deep_sand", "soft_dirt", "soft_grass", "soft_snow",
        "deep_snow"})
    void slabHasItsFiles(String mud) throws IOException {
        String slab = mud + "_slab";

        assertExists(ASSETS.resolve("blockstates/" + slab + ".json"));
        assertExists(ASSETS.resolve("models/block/" + slab + ".json"));
        assertExists(ASSETS.resolve("models/block/" + slab + "_top.json"));
        assertExists(ASSETS.resolve("models/item/" + slab + ".json"));
        assertTrue(read(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + slab + ".json")).contains(
            "\"type\":\"double\""), "a double slab drops two");
        assertTrue(read(DATA.resolve("minecraft/tags/block/slabs.json")).contains(slab), "block tag");
        assertTrue(read(DATA.resolve("minecraft/tags/item/slabs.json")).contains(slab), "item tag");
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud", "soft_sand", "deep_sand", "soft_dirt", "soft_grass", "soft_snow",
        "deep_snow"})
    void threeInARowMakeSixSlabs(String mud) throws IOException {
        String recipe = read(DATA.resolve("create_trucksandstuff/recipe/" + mud + "_slab.json"));
        String letter = letter(mud);

        assertTrue(recipe.contains("\"pattern\":[\"" + letter.repeat(3) + "\"]"), "pattern");
        assertTrue(recipe.contains("\"" + letter + "\":{\"item\":\"create_trucksandstuff:" + mud + "\"}"), "ingredient");
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:" + mud + "_slab\",\"count\":6"), "result");
    }

    /** What stands for the ingredient in a recipe. */
    private static String letter(String ground) {
        return ground.endsWith("sand") || ground.endsWith("snow") ? "S" : ground.endsWith("mud") ? "M" : "D";
    }

    private static void assertExists(Path path) {
        assertTrue(Files.exists(path), path + " is missing");
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
