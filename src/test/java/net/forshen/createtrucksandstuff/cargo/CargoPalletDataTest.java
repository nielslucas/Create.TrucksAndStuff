package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * The Cargo Pallet is a flat wooden pallet, 2 px high, with its own textures, name, tooltip, recipe and loot table,
 * mined with an axe.
 */
class CargoPalletDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");
    private static final String KEY = "block.create_trucksandstuff.cargo_pallet";

    @Test
    void blockstatePointsAtTheModel() throws IOException {
        assertTrue(read(ASSETS.resolve("blockstates/cargo_pallet.json")).contains("create_trucksandstuff:block/cargo_pallet\""));
    }

    @Test
    void palletIsTwoPixelsHigh() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(ASSETS.resolve("models/block/cargo_pallet.json"));

        assertTrue(!boxes.isEmpty());

        for (double[][] box : boxes) {
            assertTrue(box[0][1] >= 0 && box[1][1] <= 2, "box from y " + box[0][1] + " to y " + box[1][1]);
        }
    }

    // on a deck in the bottom half of the block below (plate y 0-4) the pallet is drawn 12 px down, onto the plate
    @Test
    void loweredPalletLiesOnABottomHalfDeck() throws IOException {
        List<double[][]> boxes = TruckFrameModelTest.readBoxes(ASSETS.resolve("models/block/cargo_pallet_lowered.json"));
        String blockstate = read(ASSETS.resolve("blockstates/cargo_pallet.json"));

        assertTrue(!boxes.isEmpty());

        for (double[][] box : boxes) {
            assertTrue(box[0][1] >= -12 && box[1][1] <= -10, "box from y " + box[0][1] + " to y " + box[1][1]);
        }

        assertTrue(blockstate.contains("{\"lowered\": \"false\"}, \"apply\": {\"model\": \"create_trucksandstuff:block/cargo_pallet\"}"));
        assertTrue(blockstate.contains("{\"lowered\": \"true\"}, \"apply\": {\"model\": \"create_trucksandstuff:block/cargo_pallet_lowered\"}"));
    }

    @Test
    void texturesAndItemModelExist() {
        assertTrue(Files.exists(ASSETS.resolve("textures/block/cargo_pallet_top.png")));
        assertTrue(Files.exists(ASSETS.resolve("textures/block/cargo_pallet_side.png")));
        assertTrue(Files.exists(ASSETS.resolve("models/item/cargo_pallet.json")));
    }

    @Test
    void hasNameAndTooltip() throws IOException {
        String lang = read(ASSETS.resolve("lang/en_us.json"));

        assertTrue(lang.contains("\"" + KEY + "\": \"Cargo Pallet\""));

        for (String part : List.of("summary", "condition1", "behaviour1", "condition2", "behaviour2")) {
            assertTrue(lang.contains("\"" + KEY + ".tooltip." + part + "\""), part);
        }
    }

    @Test
    void dropsItselfAndHasARecipe() throws IOException {
        String loot = read(DATA.resolve("create_trucksandstuff/loot_table/blocks/cargo_pallet.json"));
        String recipe = read(DATA.resolve("create_trucksandstuff/recipe/cargo_pallet.json"));

        assertTrue(loot.contains("\"create_trucksandstuff:cargo_pallet\""));
        assertTrue(recipe.contains("\"id\": \"create_trucksandstuff:cargo_pallet\""));
    }

    @Test
    void minedWithAnAxe() throws IOException {
        assertTrue(read(DATA.resolve("minecraft/tags/block/mineable/axe.json")).contains("\"create_trucksandstuff:cargo_pallet\""));
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path);
    }
}
