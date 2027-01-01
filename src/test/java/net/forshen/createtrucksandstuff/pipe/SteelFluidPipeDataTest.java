package net.forshen.createtrucksandstuff.pipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The Steel Fluid Pipe and its glass and encased forms: names, models, textures, loot, recipes and tags. */
public class SteelFluidPipeDataTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path ASSETS = RESOURCES.resolve("assets/create_trucksandstuff");
    private static final Path DATA = RESOURCES.resolve("data/create_trucksandstuff");
    private static final Path MINEABLE = RESOURCES.resolve("data/minecraft/tags/block/mineable");
    private static final Map<String, String> NAMES = Map.of(
        "steel_fluid_pipe", "Steel Fluid Pipe",
        "glass_steel_fluid_pipe", "Glass Steel Fluid Pipe",
        "encased_steel_fluid_pipe", "Encased Steel Fluid Pipe",
        "industrial_encased_steel_fluid_pipe", "Industrial Encased Steel Fluid Pipe");

    @Test
    void everyFormHasANameAndABlockstate() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        for (Map.Entry<String, String> name : NAMES.entrySet()) {
            assertTrue(lang.contains("\"block.create_trucksandstuff." + name.getKey() + "\": \"" + name.getValue() + "\""),
                name.getKey());
            assertTrue(Files.exists(ASSETS.resolve("blockstates/" + name.getKey() + ".json")), name.getKey());
        }
    }

    @Test
    void everyFormDropsThePipe() throws IOException {
        for (String block : NAMES.keySet()) {
            String loot = read(DATA.resolve("loot_table/blocks/" + block + ".json"));

            assertTrue(loot.contains("\"name\":\"create_trucksandstuff:steel_fluid_pipe\""), block);
        }
    }

    @Test
    void everyFormIsMinedWithAPickaxe() throws IOException {
        String pickaxe = read(MINEABLE.resolve("pickaxe.json"));

        for (String block : NAMES.keySet()) {
            assertTrue(pickaxe.contains("\"create_trucksandstuff:" + block + "\""), block);
        }
    }

    /** Create's models are used with these sheets in place of its copper ones, see SteelPipeModel. */
    @Test
    void everyCopperSheetHasASteelOne() {
        for (String texture : List.of("steel_pipes", "steel_pipes_connected", "glass_steel_fluid_pipe",
            "encased_steel_pipe", "industrial_encased_steel_pipe")) {
            assertTrue(Files.exists(ASSETS.resolve("textures/block/" + texture + ".png")), texture);
        }
    }

    /** Old worlds still hold the Steel Pipe; only FormerIds may name it. */
    @Test
    void nothingAsksForTheFormerSteelPipe() throws IOException {
        try (Stream<Path> files = Files.walk(RESOURCES)) {
            List<Path> leftovers = files.filter(file -> file.toString().endsWith(".json"))
                .filter(SteelFluidPipeDataTest::namesSteelPipe)
                .toList();

            assertEquals(List.of(), leftovers);
        }
    }

    private static boolean namesSteelPipe(Path file) {
        try {
            return Files.readString(file).contains("create_trucksandstuff:steel_pipe\"");
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file).replaceAll("\\s+", "");
    }
}
