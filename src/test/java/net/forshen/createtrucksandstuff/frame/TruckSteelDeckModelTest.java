package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The Truck Steel Deck is the Truck Flatbed with a steel plate on top: the same generated models, only the top texture
 * differs.
 */
class TruckSteelDeckModelTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models/block");

    @Test
    void deckUsesSteelTop() throws IOException {
        List<Path> models = jsonFiles(MODELS.resolve("truck_steel_deck"));

        assertFalse(models.isEmpty());

        for (Path model : models) {
            String text = Files.readString(model);

            assertTrue(text.contains("\"create_trucksandstuff:block/truck_steel_deck_top\""), model.toString());
            assertFalse(text.contains("truck_flatbed_top"), model.toString());
        }
    }

    static List<Path> jsonFiles(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }

        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(path -> path.toString().endsWith(".json")).toList();
        }
    }
}
