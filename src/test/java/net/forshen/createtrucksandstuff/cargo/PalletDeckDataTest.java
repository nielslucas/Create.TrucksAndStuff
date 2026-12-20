package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * A Cargo Pallet used on a deck in the bottom half of its block goes into it: the deck turns into its twin "with Cargo
 * Pallet", which draws the deck and a pallet on its plate (y 4-6 px) and drops both.
 */
class PalletDeckDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");
    static final List<String> FLAT_DECKS =
        List.of("truck_flatbed", "industrial_truck_flatbed", "truck_steel_deck", "industrial_truck_steel_deck");
    private static final Pattern MODEL = Pattern.compile("\"model\": \"create_trucksandstuff:([^\"]+)\"");

    @Test
    void twinBlockstatesExist() throws IOException {
        for (String deck : FLAT_DECKS) {
            assertModelsExist(deck + "_with_cargo_pallet");
        }
    }

    @Test
    void palletOnDeckIsFourToSixPixels() throws IOException {
        for (String model : List.of("cargo_pallet_on_deck", "cargo_pallet_link_on_deck", "cargo_pallet_link_corner_on_deck")) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(ASSETS.resolve("models/block/" + model + ".json"));

            assertTrue(!boxes.isEmpty(), model);

            for (double[][] box : boxes) {
                assertTrue(box[0][1] >= 4 && box[1][1] <= 6, model + ": box from y " + box[0][1] + " to y " + box[1][1]);
            }
        }
    }

    @Test
    void twinLootDropsDeckAndPallet() throws IOException {
        for (String deck : FLAT_DECKS) {
            assertDropsDeckAndPallet(deck);
        }
    }

    @Test
    void twinNamesInLang() throws IOException {
        for (String deck : FLAT_DECKS) {
            assertNamed(deck);
        }
    }

    static void assertModelsExist(String twin) throws IOException {
        String blockstate = Files.readString(ASSETS.resolve("blockstates/" + twin + ".json"));
        Matcher matcher = MODEL.matcher(blockstate);
        int models = 0;

        while (matcher.find()) {
            models++;
            assertTrue(Files.exists(ASSETS.resolve("models/" + matcher.group(1) + ".json")), twin + ": " + matcher.group(1));
        }

        assertTrue(models > 0, twin);
        assertTrue(blockstate.contains("\"linked_north\": \"true\""), twin);
    }

    static void assertDropsDeckAndPallet(String deck) throws IOException {
        String loot = Files.readString(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + deck + "_with_cargo_pallet.json"));

        assertTrue(loot.contains("\"create_trucksandstuff:" + deck + "\""), deck);
        assertTrue(loot.contains("\"create_trucksandstuff:cargo_pallet\""), deck);
    }

    static void assertNamed(String deck) throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));
        Matcher deckName = Pattern.compile("\"block\\.create_trucksandstuff\\." + deck + "\": \"([^\"]+)\"").matcher(lang);

        assertTrue(deckName.find(), deck);
        assertTrue(lang.contains("\"block.create_trucksandstuff." + deck + "_with_cargo_pallet\": \"" + deckName.group(1)
            + " with Cargo Pallet\""), deck);
    }
}
