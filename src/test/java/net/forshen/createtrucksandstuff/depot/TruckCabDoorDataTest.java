package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * The Truck Cab Door is a vanilla-style door, 2 px thick instead of 3 px so it lies flush with the Steel Panels.
 * Both kinds share eight door shapes (cab_door/...) and only bring their own textures. It is no wooden door: it
 * stays out of the wooden door tags (fuel, wooden recipes); keeping zombies from breaking it is done in code.
 */
class TruckCabDoorDataTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/create_trucksandstuff");
    private static final Path DATA = Path.of("src/main/resources/data");
    private static final double TOLERANCE = 0.01;
    private static final List<String> DOORS = List.of("truck_cab_door", "industrial_truck_cab_door");
    private static final List<String> SHAPES = List.of("bottom_left", "bottom_left_open", "bottom_right",
        "bottom_right_open", "top_left", "top_left_open", "top_right", "top_right_open");

    // vanilla's door models put the door at x 0-3; ours at x 0-2
    @Test
    void sharedShapesAreTwoPixelsThick() throws IOException {
        for (String shape : SHAPES) {
            List<double[][]> boxes = TruckFrameModelTest.readBoxes(ASSETS.resolve("models/block/cab_door/" + shape + ".json"));

            assertEquals(1, boxes.size(), shape);
            assertArrayEquals(new double[] {0, 0, 0}, boxes.getFirst()[0], TOLERANCE, shape + " from");
            assertArrayEquals(new double[] {2, 16, 16}, boxes.getFirst()[1], TOLERANCE, shape + " to");
        }
    }

    @Test
    void eachDoorHasItsModelsWithASeeThroughWindow() throws IOException {
        for (String door : DOORS) {
            for (String shape : SHAPES) {
                String model = read(ASSETS.resolve("models/block/" + door + "/" + shape + ".json"));

                assertTrue(model.contains("\"parent\":\"create_trucksandstuff:block/cab_door/" + shape + "\""), door + " " + shape);
                assertTrue(model.contains("\"render_type\":\"minecraft:translucent\""), door + " " + shape);
                assertTrue(model.contains("\"create_trucksandstuff:block/" + door + "_bottom\""), door + " " + shape);
                assertTrue(model.contains("\"create_trucksandstuff:block/" + door + "_top\""), door + " " + shape);
            }

            assertTrue(Files.exists(ASSETS.resolve("textures/block/" + door + "_bottom.png")), door);
            assertTrue(Files.exists(ASSETS.resolve("textures/block/" + door + "_top.png")), door);
            assertTrue(Files.exists(ASSETS.resolve("textures/item/" + door + ".png")), door);
        }
    }

    // the door models put the left of the texture at the hinge, so the handle belongs on the right
    @Test
    void handleSitsAwayFromTheHinge() throws IOException {
        for (String kind : List.of("", "industrial_")) {
            BufferedImage steelBlock = ImageIO.read(ASSETS.resolve("textures/block/" + kind + "steel_block.png").toFile());
            BufferedImage door = ImageIO.read(ASSETS.resolve("textures/block/" + kind + "truck_cab_door_bottom.png").toFile());
            int hingeSide = 0;
            int openingSide = 0;

            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if (steelBlock.getRGB(x, y) == door.getRGB(x, y)) {
                        continue;
                    }

                    if (x < 8) {
                        hingeSide++;
                    } else {
                        openingSide++;
                    }
                }
            }

            assertEquals(0, hingeSide, kind);
            assertTrue(openingSide > 0, kind);
        }
    }

    // 4 facings x 2 halves x 2 hinges x 2 open, every one pointing at the door's own models
    @Test
    void blockstateHasEveryDoorVariant() throws IOException {
        for (String door : DOORS) {
            String blockstate = read(ASSETS.resolve("blockstates/" + door + ".json"));

            for (String facing : List.of("north", "east", "south", "west")) {
                for (String half : List.of("lower", "upper")) {
                    for (String hinge : List.of("left", "right")) {
                        for (String open : List.of("false", "true")) {
                            String variant = "\"facing=" + facing + ",half=" + half + ",hinge=" + hinge + ",open=" + open + "\"";

                            assertTrue(blockstate.contains(variant), door + " " + variant);
                        }
                    }
                }
            }

            assertEquals(32, blockstate.split("\"model\"", -1).length - 1, door);
            assertEquals(32, blockstate.split("create_trucksandstuff:block/" + door + "/", -1).length - 1, door);
        }
    }

    @Test
    void breakingEitherHalfDropsOneDoor() throws IOException {
        for (String door : DOORS) {
            String lootTable = read(DATA.resolve("create_trucksandstuff/loot_table/blocks/" + door + ".json"));

            assertTrue(lootTable.contains("\"name\":\"create_trucksandstuff:" + door + "\""), door);
            assertTrue(lootTable.contains("\"half\":\"lower\""), door);
        }
    }

    @Test
    void doorIsNoWoodenDoor() throws IOException {
        for (Path tag : List.of(DATA.resolve("minecraft/tags/block/wooden_doors.json"),
            DATA.resolve("minecraft/tags/item/wooden_doors.json"))) {
            if (!Files.exists(tag)) {
                continue;
            }

            assertFalse(Files.readString(tag).contains("truck_cab_door"), tag.toString());
        }
    }

    // Create places the blocks of minecraft:doors back last when a truck is disassembled, half by half without checking the
    // other half; a door outside the tag turns into air
    @Test
    void doorSurvivesDisassembly() throws IOException {
        Path tag = DATA.resolve("minecraft/tags/block/doors.json");

        assertTrue(Files.exists(tag), tag.toString());

        String doors = Files.readString(tag);

        for (String door : DOORS) {
            assertTrue(doors.contains("\"create_trucksandstuff:" + door + "\""), door);
        }
    }

    @Test
    void doorIsMinedWithAPickaxe() throws IOException {
        String pickaxe = Files.readString(DATA.resolve("minecraft/tags/block/mineable/pickaxe.json"));

        for (String door : DOORS) {
            assertTrue(pickaxe.contains("\"create_trucksandstuff:" + door + "\""), door);
        }
    }

    @Test
    void langNamesTheDoors() throws IOException {
        String lang = Files.readString(ASSETS.resolve("lang/en_us.json"));

        assertTrue(lang.contains("\"block.create_trucksandstuff.truck_cab_door\": \"Truck Cab Door\""));
        assertTrue(lang.contains("\"block.create_trucksandstuff.industrial_truck_cab_door\": \"Industrial Truck Cab Door\""));

        for (String door : DOORS) {
            assertTrue(lang.contains("\"block.create_trucksandstuff." + door + ".tooltip.condition1\": \"When Wrenched\""), door);
            assertTrue(lang.contains("\"block.create_trucksandstuff." + door + ".tooltip.behaviour1\""), door);
        }
    }

    // the file without whitespace, so the checks do not depend on formatting
    private static String read(Path path) throws IOException {
        return Files.readString(path).replaceAll("\\s+", "");
    }
}
