package net.forshen.createtrucksandstuff.industrial;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every Industrial part is the dark twin of a light part: its own blockstate, models, item model, loot table (dropping
 * itself), lang name, and recipes from the light part and back. Nothing of it may point at the light part's models.
 */
class IndustrialPartsDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data/create_trucksandstuff");
    // the light parts that have an Industrial twin so far; each task adds its parts here
    private static final List<String> DONE = List.of("truck_casing", "steel_block", "steel_panel", "smooth_steel_panel",
        "steel_frame", "steel_glass_edge_pane", "steel_glass_pane", "truck_frame", "truck_fender", "truck_fender_half_block", "truck_fender_full_block", "truck_fuel_tank", "truck_saddle", "truck_kingpin", "truck_flatbed", "steel_deck", "steel_deck_corner", "steel_deck_step", "steel_deck_raised_step", "truck_grille", "truck_grille_block",
        "truck_bull_bar", "truck_exhaust_pipe", "truck_exhaust_elbow", "truck_exhaust_tip", "truck_exhaust_heat_shield",
        "shielded_truck_exhaust_elbow", "shielded_truck_exhaust_tip", "truck_depot", "truck_steering_wheel", "truck_cab_door");
    // Industrial twins that are not crafted from the light part: their one-item recipe already makes another block (see
    // OneItemRecipesTest)
    private static final List<String> WITHOUT_CONVERSION = List.of("steel_stairs_connected",
        "steel_slab_connected", "steel_beam", "steel_beam_connected");
    // models and textures that have no Industrial twin
    private static final Pattern LIGHT_REFERENCE =
        Pattern.compile("create_trucksandstuff:(?:block/|item/)(?:(?:smooth_)?(?:truck_(?!tyre|bogey)"
            + "|steel_(?:block|stairs|slab|beam|deck|panel|frame|glass_)))");

    @Test
    void everyPartHasItsFiles() {
        for (String id : allTwins()) {
            String twin = "industrial_" + id;

            assertTrue(Files.exists(ASSETS.resolve("blockstates/" + twin + ".json")), twin + " blockstate");
            assertTrue(Files.exists(ASSETS.resolve("models/item/" + twin + ".json")), twin + " item model");
            assertTrue(Files.exists(DATA.resolve("loot_table/blocks/" + twin + ".json")), twin + " loot table");
        }
    }

    @Test
    void nothingPointsAtTheLightPart() throws IOException {
        for (String id : allTwins()) {
            String twin = "industrial_" + id;

            assertNoLightReference(ASSETS.resolve("blockstates/" + twin + ".json"));
            assertNoLightReference(ASSETS.resolve("models/item/" + twin + ".json"));

            try (Stream<Path> models = Files.walk(ASSETS.resolve("models/block"))) {
                for (Path model : models.filter(path -> path.toString().endsWith(".json")
                    && path.toString().replace('\\', '/').contains("/industrial_")).toList()) {
                    assertNoLightReference(model);
                }
            }
        }
    }

    // the models the renderers draw by code, one per Industrial twin
    @Test
    void partialModelsExist() {
        List<String> partials = List.of("industrial_truck_frame/drive_shaft", "industrial_truck_depot/door",
            "industrial_truck_depot/boom", "industrial_truck_depot/lamp", "industrial_truck_steering_wheel/wheel",
            "industrial_truck_steering_wheel/needle");

        for (String partial : partials) {
            assertTrue(Files.exists(ASSETS.resolve("models/block/" + partial + ".json")), partial);
        }
    }

    @Test
    void lootTableDropsTheIndustrialPart() throws IOException {
        for (String id : allTwins()) {
            String lootTable = read(DATA.resolve("loot_table/blocks/industrial_" + id + ".json"));

            assertTrue(lootTable.contains("\"name\":\"create_trucksandstuff:industrial_" + id + "\""), id);
            assertFalse(lootTable.contains("\"create_trucksandstuff:" + id + "\""), id);
        }
    }

    @Test
    void modelTexturesExist() throws IOException {
        Pattern texture = Pattern.compile("\"create_trucksandstuff:block/(industrial_[a-z_]+)\"");

        for (String id : DONE) {
            try (Stream<Path> models = Files.walk(ASSETS.resolve("models/block"))) {
                for (Path model : models.filter(path -> path.toString().endsWith(".json")
                    && path.toString().replace('\\', '/').contains("/industrial_" + id)).toList()) {
                    Matcher matcher = texture.matcher(read(model));

                    while (matcher.find()) {
                        String name = matcher.group(1);

                        assertTrue(Files.exists(ASSETS.resolve("textures/block/" + name + ".png"))
                            || Files.exists(ASSETS.resolve("models/block/" + name + ".json"))
                            || Files.isDirectory(ASSETS.resolve("models/block/" + name)), model + " uses " + name);
                    }
                }
            }
        }
    }

    @Test
    void langNamesAndRecipesExist() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        for (String id : DONE) {
            assertTrue(lang.contains("\"block.create_trucksandstuff.industrial_" + id + "\": \"Industrial "), id + " lang");

            assertTrue(Files.exists(DATA.resolve("recipe/industrial_" + id + ".json")), id + " recipe to industrial");
            assertTrue(Files.exists(DATA.resolve("recipe/" + id + "_from_industrial.json")), id + " recipe back");

            String toIndustrial = read(DATA.resolve("recipe/industrial_" + id + ".json"));
            String back = read(DATA.resolve("recipe/" + id + "_from_industrial.json"));

            assertTrue(toIndustrial.contains("\"item\":\"create_trucksandstuff:" + id + "\""), id);
            assertTrue(toIndustrial.contains("\"id\":\"create_trucksandstuff:industrial_" + id + "\""), id);
            assertTrue(back.contains("\"item\":\"create_trucksandstuff:industrial_" + id + "\""), id);
            assertTrue(back.contains("\"id\":\"create_trucksandstuff:" + id + "\""), id);
        }
    }

    private static List<String> allTwins() {
        return Stream.concat(DONE.stream(), WITHOUT_CONVERSION.stream()).toList();
    }

    private static void assertNoLightReference(Path file) throws IOException {
        Matcher matcher = LIGHT_REFERENCE.matcher(read(file));

        assertFalse(matcher.find(), file + " points at a light part");
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
