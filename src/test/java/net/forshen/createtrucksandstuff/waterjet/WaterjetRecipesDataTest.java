package net.forshen.createtrucksandstuff.waterjet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Waterjet is the only way to a fender: every cut takes steel off, so no steel comes from nothing. */
class WaterjetRecipesDataTest {
    private static final Path RECIPES = Path.of("src/main/resources/data/create_trucksandstuff/recipe");
    private static final Path CUTS = RECIPES.resolve("waterjet_cutting");
    private static final List<String> PREFIXES = List.of("", "industrial_");
    // from the whole block to the smallest part; the open Truck Fender is welded
    private static final List<String> SHAPES =
        List.of("steel_block", "truck_fender_full_block", "truck_fender_half_block");
    private static final Pattern MAKES_FENDER =
        Pattern.compile("\"id\":\"create_trucksandstuff:((?:industrial_)?truck_fender[a-z_]*)\"");
    private static final Pattern FROM_TWIN =
        Pattern.compile("\"ingredient\":\\{\"item\":\"create_trucksandstuff:((?:industrial_)?truck_fender[a-z_]*)\"}");

    @Test
    void everyCutTakesWaterAndTime() throws IOException {
        List<Path> cuts = recipesIn(CUTS);

        assertEquals(22, cuts.size());

        for (Path cut : cuts) {
            String text = read(cut);

            assertTrue(text.contains("\"type\":\"create_trucksandstuff:waterjet_cutting\""), cut.toString());
            assertTrue(text.contains("{\"type\":\"neoforge:single\",\"amount\":250,\"fluid\":\"minecraft:water\"}"),
                cut + " water");
            assertTrue(text.contains("\"processing_time\":240"), cut + " time");
        }
    }

    // every cut takes a Steel Beam off, so the Waterjet stays cheaper than the Fitting Table
    @Test
    void cutsRunFromSteelBlockToHalfBlock() throws IOException {
        for (String prefix : PREFIXES) {
            for (int step = 1; step < SHAPES.size(); step++) {
                String part = prefix + SHAPES.get(step);
                String text = read(CUTS.resolve(part + ".json"));

                assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + SHAPES.get(step - 1) + "\"}"),
                    part + " ingredient");
                assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + part
                    + "\"},{\"id\":\"create_trucksandstuff:"
                    + prefix + "steel_beam\"}]"), part + " result");
            }
        }
    }

    @Test
    void theGrilleAndTheBullBarAreCutFromASteelSheet() throws IOException {
        for (String part : List.of("truck_grille", "truck_bull_bar")) {
            String text = read(CUTS.resolve(part + ".json"));

            assertTrue(text.contains("\"ingredients\":[{\"tag\":\"c:plates/steel\"},"), part + " ingredient");
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + part + "\"}]"), part + " result");
        }

        assertFalse(Files.exists(RECIPES.resolve("welding/truck_bull_bar.json")));
    }

    @Test
    void anExhaustPipeIsCutFromAPipeOfItsMaterial() throws IOException {
        Map<String, String> pipes = Map.of("truck_exhaust_pipe", "create_trucksandstuff:steel_fluid_pipe",
            "copper_truck_exhaust_pipe", "create:fluid_pipe");

        for (Map.Entry<String, String> cut : pipes.entrySet()) {
            String text = read(CUTS.resolve(cut.getKey() + ".json"));

            assertTrue(text.contains("\"ingredients\":[{\"item\":\"" + cut.getValue() + "\"},"), cut.getKey());
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + cut.getKey() + "\"}]"), cut.getKey());
        }

        assertFalse(Files.exists(RECIPES.resolve("welding/truck_exhaust_pipe.json")));
    }

    @Test
    void aSteelSheetIsCutIntoFourFrames() throws IOException {
        String text = read(CUTS.resolve("steel_frame.json"));

        assertTrue(text.contains("\"ingredients\":[{\"tag\":\"c:plates/steel\"},"));
        assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:steel_frame\",\"count\":4}]"));
    }

    // twice as many as at the Fitting Table
    @Test
    void aSteelSheetIsCutIntoSixteenPanels() throws IOException {
        String text = read(CUTS.resolve("steel_panel.json"));

        assertTrue(text.contains("\"ingredients\":[{\"tag\":\"c:plates/steel\"},"));
        assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:steel_panel\",\"count\":16}]"));
    }

    @Test
    void aPanelIsCutSmooth() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "smooth_steel_panel.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_panel\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix + "smooth_steel_panel\"}]"));
        }
    }

    // without a filter the Waterjet does the first cut by name: a Steel Block must still become a fender
    @Test
    void theSaddleAndItsKingpinAreCutFromOneCasing() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "truck_saddle.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_block\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix + "truck_saddle\"},"
                + "{\"id\":\"create_trucksandstuff:" + prefix + "truck_kingpin\"}]"));
        }

        assertTrue("truck_fender_full_block".compareTo("truck_saddle") < 0);
        assertFalse(Files.exists(RECIPES.resolve("welding/truck_saddle.json")));
        assertFalse(Files.exists(RECIPES.resolve("welding/truck_kingpin.json")));
    }

    // three quarters of the block and the quarter that is left over
    @Test
    void stairsLeaveABeamOver() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "steel_stairs.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_block\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix + "steel_stairs\"},"
                + "{\"id\":\"create_trucksandstuff:" + prefix + "steel_beam\"}]"));
        }
    }

    @Test
    void aSteelBlockIsCutInTwoSlabs() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "steel_slab.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_block\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix
                + "steel_slab\",\"count\":2}]"));
        }
    }

    @Test
    void aSlabIsCutInTwoBeams() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "steel_beam.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_slab\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix
                + "steel_beam\",\"count\":2}]"));
        }
    }

    // cut diagonally, both halves are a corner
    @Test
    void aDeckIsCutInTwoCorners() throws IOException {
        for (String prefix : PREFIXES) {
            String text = read(CUTS.resolve(prefix + "steel_deck_corner.json"));

            assertTrue(text.contains("{\"item\":\"create_trucksandstuff:" + prefix + "steel_deck\"}"));
            assertTrue(text.contains("\"results\":[{\"id\":\"create_trucksandstuff:" + prefix
                + "steel_deck_corner\",\"count\":2}]"));
        }
    }

    // but for the Welder and the Fitting Table's dearer way from steel (see FittingPricesTest), a recipe outside the
    // Waterjet may only turn a fender into its light or Industrial twin
    @Test
    void noFenderComesFromElsewhere() throws IOException {
        int twins = 0;

        for (Path recipe : recipesIn(RECIPES)) {
            String text = read(recipe);
            Matcher fender = MAKES_FENDER.matcher(text);

            if (!fender.find()) {
                continue;
            }

            Matcher twin = FROM_TWIN.matcher(text);

            assertTrue(twin.find(), recipe + " makes a fender");
            assertEquals(withoutPrefix(fender.group(1)), withoutPrefix(twin.group(1)), recipe.toString());

            twins++;
        }

        assertEquals(6, twins);
    }

    private static String withoutPrefix(String id) {
        return id.replace("industrial_", "");
    }

    private static List<Path> recipesIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
