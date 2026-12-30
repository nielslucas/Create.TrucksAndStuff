package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A Mechanical Press bends a Steel Deck half a block down, and a second one bends it the other half. */
class DeckPressingDataTest {
    private static final Path PRESSING = Path.of("src/main/resources/data/create_trucksandstuff/recipe/pressing");

    @Test
    void everyPressBendsADeckHalfABlock() throws IOException {
        for (String prefix : List.of("", "industrial_")) {
            assertPressedInto(prefix + "steel_deck", prefix + "steel_deck_step");
            assertPressedInto(prefix + "steel_deck_step", prefix + "steel_deck_raised_step");
        }
    }

    private static void assertPressedInto(String ingredient, String result) throws IOException {
        String recipe = Files.readString(PRESSING.resolve(result + ".json")).replaceAll("\\s+", "");

        assertTrue(recipe.contains("\"type\":\"create:pressing\""), result);
        assertTrue(recipe.contains("\"ingredients\":[{\"item\":\"create_trucksandstuff:" + ingredient + "\"}]"), result);
        assertTrue(recipe.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + result + "\"}]"), result);
    }
}
