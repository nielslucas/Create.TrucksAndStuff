package net.forshen.createtrucksandstuff;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * Every item icon fits in its inventory slot: a block model that reaches below or above its own block (like the Truck
 * Kingpin's plate and pin, which hang down into the block below) would be drawn off-centre, out of the slot. Such an
 * item model moves and shrinks its geometry with its own "gui" display. The inventory draws a block at scale 0.625,
 * turned 225 degrees around y and then 30 degrees around x, around the block's centre; the translation counts in screen
 * pixels after that. A thin part in the middle, like the tip of a machine, may hang lower than a corner.
 */
class ItemIconsTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models");
    private static final String BLOCK_PARENT = "create_trucksandstuff:block/";
    private static final Pattern PARENT = Pattern.compile("\"parent\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern GUI = Pattern.compile("\"gui\"\\s*:\\s*\\{([^}]*)}");
    private static final Pattern SCALE = Pattern.compile("\"scale\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TRANSLATION = Pattern.compile("\"translation\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final double DEFAULT_SCALE = 0.625;
    private static final double TILT = Math.toRadians(30);
    private static final double TURN = Math.toRadians(225);
    // a pixel of slack: a slab or plate sits low in its slot, that is fine
    private static final double TOLERANCE = 1;

    @Test
    void everyIconStaysInsideItsSlot() throws IOException {
        List<String> outside = new ArrayList<>();

        try (Stream<Path> items = Files.list(MODELS.resolve("item"))) {
            for (Path item : items.filter(path -> path.toString().endsWith(".json")).toList()) {
                Icon icon = resolve(item);

                if (icon.boxes.isEmpty()) {
                    continue;
                }

                double slotBottom = icon.heights().min().orElse(0);
                double slotTop = icon.heights().max().orElse(16);

                if (slotBottom < -TOLERANCE || slotTop > 16 + TOLERANCE) {
                    outside.add(item.getFileName() + String.format(" (y %.1f to %.1f)", slotBottom, slotTop));
                }
            }
        }

        assertTrue(outside.isEmpty(), "icons drawn out of their slot: " + outside);
    }

    /** The boxes of the first model up the parent chain that has elements, and the first gui display on the way. */
    private static Icon resolve(Path model) throws IOException {
        String gui = null;
        Path current = model;

        while (current != null && Files.exists(current)) {
            String text = Files.readString(current);
            Matcher guiMatcher = GUI.matcher(text);

            if (gui == null && guiMatcher.find()) {
                gui = guiMatcher.group(1);
            }

            if (text.contains("\"loader\"")) {
                return Icon.NONE;
            }

            if (text.contains("\"elements\"")) {
                return new Icon(TruckFrameModelTest.readBoxes(current), number(gui, SCALE, DEFAULT_SCALE),
                    number(gui, TRANSLATION, 0));
            }

            Matcher parent = PARENT.matcher(text);

            if (!parent.find() || !parent.group(1).startsWith(BLOCK_PARENT)) {
                return Icon.NONE;
            }

            current = MODELS.resolve("block/" + parent.group(1).substring(BLOCK_PARENT.length()) + ".json");
        }

        return Icon.NONE;
    }

    // the y value (the second number) of the gui's scale or translation
    private static double number(String gui, Pattern pattern, double fallback) {
        if (gui == null) {
            return fallback;
        }

        Matcher matcher = pattern.matcher(gui);

        if (!matcher.find()) {
            return fallback;
        }

        return Double.parseDouble(matcher.group(1).split(",")[1].trim());
    }

    private record Icon(List<double[][]> boxes, double scale, double translationY) {
        static final Icon NONE = new Icon(List.of(), DEFAULT_SCALE, 0);

        /** The height in the slot of every corner of every box, where 0 is its bottom and 16 its top. */
        DoubleStream heights() {
            return boxes.stream().flatMapToDouble(box -> IntStream.range(0, 8).mapToDouble(corner ->
                inSlot(box[corner & 1][0], box[corner >> 1 & 1][1], box[corner >> 2][2])));
        }

        private double inSlot(double x, double y, double z) {
            double towardsViewer = (z - 8) * Math.cos(TURN) - (x - 8) * Math.sin(TURN);

            return 8 + ((y - 8) * Math.cos(TILT) - towardsViewer * Math.sin(TILT)) * scale + translationY;
        }
    }
}
