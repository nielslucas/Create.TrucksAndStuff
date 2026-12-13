package net.forshen.createtrucksandstuff.material;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Steel Ingot and Steel Sheet: names, models, textures and common tags. */
public class SteelDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path COMMON_ITEM_TAGS = Path.of("src/main/resources/data/c/tags/item");

    @Test
    void steelItemsHaveEnglishNames() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        assertTrue(lang.contains("\"item.create_trucksandstuff.steel_ingot\": \"Steel Ingot\""));
        assertTrue(lang.contains("\"item.create_trucksandstuff.steel_sheet\": \"Steel Sheet\""));
    }

    @Test
    void steelItemModelsPointAtExistingTextures() throws IOException {
        for (String item : new String[] {"steel_ingot", "steel_sheet"}) {
            String model = Files.readString(ASSETS.resolve("models/item/" + item + ".json"));

            assertTrue(model.contains("\"create_trucksandstuff:item/" + item + "\""), item);
            assertTrue(Files.exists(ASSETS.resolve("textures/item/" + item + ".png")), item);
        }
    }

    @Test
    void steelIsInCommonTags() throws IOException {
        String ingots = Files.readString(COMMON_ITEM_TAGS.resolve("ingots/steel.json"));
        String plates = Files.readString(COMMON_ITEM_TAGS.resolve("plates/steel.json"));

        assertTrue(ingots.contains("\"create_trucksandstuff:steel_ingot\""));
        assertTrue(ingots.contains("\"replace\": false"));
        assertTrue(plates.contains("\"create_trucksandstuff:steel_sheet\""));
        assertTrue(plates.contains("\"replace\": false"));
        assertTrue(Files.readString(COMMON_ITEM_TAGS.resolve("ingots.json")).contains("\"#c:ingots/steel\""));
        assertTrue(Files.readString(COMMON_ITEM_TAGS.resolve("plates.json")).contains("\"#c:plates/steel\""));
    }
}
