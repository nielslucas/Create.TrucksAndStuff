package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Soft Mud and Deep Mud have everything a block needs, and each is made from the mud before it. */
class MudDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud"})
    void hasItsFiles(String mud) {
        assertExists(ASSETS.resolve("blockstates/" + mud + ".json"));
        assertExists(ASSETS.resolve("models/block/" + mud + ".json"));
        assertExists(ASSETS.resolve("models/item/" + mud + ".json"));
        assertExists(ASSETS.resolve("textures/block/" + mud + ".png"));
        assertExists(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + mud + ".json"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud"})
    void hasANameAndATooltip(String mud) throws IOException {
        String language = read(ASSETS.resolve("lang/en_us.json"));

        assertTrue(language.contains("\"block.create_trucksandstuff." + mud + "\":"), "name");
        assertTrue(language.contains("\"block.create_trucksandstuff." + mud + ".tooltip.summary\":"), "tooltip");
    }

    @ParameterizedTest
    @ValueSource(strings = {"soft_mud", "deep_mud"})
    void isDugWithAShovel(String mud) throws IOException {
        String shovel = read(DATA.resolve("minecraft/tags/block/mineable/shovel.json"));

        assertTrue(shovel.contains("\"create_trucksandstuff:" + mud + "\""));
    }

    @ParameterizedTest
    @CsvSource({"soft_mud, minecraft:mud", "deep_mud, create_trucksandstuff:soft_mud"})
    void fourInASquareMakeFour(String mud, String ingredient) throws IOException {
        String recipe = read(DATA.resolve("create_trucksandstuff/recipe/" + mud + ".json"));

        assertTrue(recipe.contains("\"pattern\":[\"MM\",\"MM\"]"), "pattern");
        assertTrue(recipe.contains("\"M\":{\"item\":\"" + ingredient + "\"}"), "ingredient");
        assertTrue(recipe.contains("\"id\":\"create_trucksandstuff:" + mud + "\",\"count\":4"), "result");
    }

    private static void assertExists(Path path) {
        assertTrue(Files.exists(path), path + " is missing");
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
