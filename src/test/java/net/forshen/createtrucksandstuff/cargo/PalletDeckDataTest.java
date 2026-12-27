package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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
    private static final List<String> CORNER_DECKS =
        List.of("truck_steel_deck_corner", "industrial_truck_steel_deck_corner");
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

    // on a truck an empty pallet is hidden: every part of the pallet, and nothing of the deck
    @Test
    void hiddenPalletLeavesOnlyTheDeck() throws IOException {
        List<String> blockstates = new ArrayList<>(List.of("cargo_pallet"));

        FLAT_DECKS.forEach(deck -> blockstates.add(deck + "_with_cargo_pallet"));
        CORNER_DECKS.forEach(deck -> blockstates.add(deck + "_with_cargo_pallet"));

        for (String blockstate : blockstates) {
            for (String line : Files.readAllLines(ASSETS.resolve("blockstates/" + blockstate + ".json"))) {
                assertEquals(line.contains("block/cargo_pallet"), line.contains("\"pallet_hidden\": \"false\""), blockstate + ": " + line);
            }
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

    @Test
    void cornerTwinBlockstatesExist() throws IOException {
        for (String deck : CORNER_DECKS) {
            assertModelsExist(deck + "_with_cargo_pallet");
        }
    }

    // drawn for north, like the plate: the triangle with z >= x; on the plate's top (4 px) and 2 px high
    @Test
    void cornerPalletStaysInsideTheCut() throws IOException {
        List<String> vertices = Files.readAllLines(ASSETS.resolve("models/block/steel_deck/corner_pallet.obj")).stream()
            .filter(line -> line.startsWith("v "))
            .toList();

        assertTrue(!vertices.isEmpty());

        for (String vertex : vertices) {
            String[] parts = vertex.split(" ");
            double x = Double.parseDouble(parts[1]);
            double y = Double.parseDouble(parts[2]);
            double z = Double.parseDouble(parts[3]);

            assertTrue(z >= x && x >= 0 && z <= 1, vertex);
            assertTrue(y >= 4 / 16.0 && y <= 6 / 16.0, vertex);
        }
    }

    // the link strips on its straight sides run from 1 to 15 px: the pallet reaches that far, so they don't overhang it
    @Test
    void cornerPalletReachesTheLinkStripsEnds() throws IOException {
        double reach = Files.readAllLines(ASSETS.resolve("models/block/steel_deck/corner_pallet.obj")).stream()
            .filter(line -> line.startsWith("v "))
            .mapToDouble(line -> Double.parseDouble(line.split(" ")[1]))
            .max()
            .orElse(0);

        assertTrue(reach >= 15 / 16.0, "reaches x " + reach);
    }

    @Test
    void cornerTwinLootAndLang() throws IOException {
        for (String deck : CORNER_DECKS) {
            assertDropsDeckAndPallet(deck);
            assertNamed(deck);
        }
    }
}
