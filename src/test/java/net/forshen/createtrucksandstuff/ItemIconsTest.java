package net.forshen.createtrucksandstuff;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.forshen.createtrucksandstuff.frame.TruckFrameModelTest;
import org.junit.jupiter.api.Test;

/**
 * Every item icon fits in its inventory slot: a block model that reaches below or above its own block (like the Truck
 * Kingpin's plate and pin, which hang down into the block below) would be drawn off-centre, out of the slot. Such an
 * item model moves and shrinks its geometry with its own "gui" display. The inventory draws a block at scale 0.625,
 * turned 30 degrees around x around the block's centre; the translation counts in screen pixels after that, so one
 * model pixel at the default scale is 0.625 * cos(30) of them.
 */
class ItemIconsTest {
    private static final Path MODELS = Path.of("src/main/resources/assets/create_trucksandstuff/models");
    private static final String BLOCK_PARENT = "create_trucksandstuff:block/";
    private static final Pattern PARENT = Pattern.compile("\"parent\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern GUI = Pattern.compile("\"gui\"\\s*:\\s*\\{([^}]*)}");
    private static final Pattern SCALE = Pattern.compile("\"scale\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final Pattern TRANSLATION = Pattern.compile("\"translation\"\\s*:\\s*\\[([^\\]]*)\\]");
    private static final double DEFAULT_SCALE = 0.625;
    private static final double SCREEN_PIXELS_PER_SLOT_PIXEL = DEFAULT_SCALE * Math.cos(Math.toRadians(30));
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

                double bottom = icon.boxes.stream().mapToDouble(box -> box[0][1]).min().orElse(0);
                double top = icon.boxes.stream().mapToDouble(box -> box[1][1]).max().orElse(16);
                double slotBottom = icon.inSlot(bottom);
                double slotTop = icon.inSlot(top);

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

        /** A model height in slot pixels, where a plain block at the default display fills 0 to 16. */
        double inSlot(double y) {
            return 8 + (y - 8) * scale / DEFAULT_SCALE + translationY / SCREEN_PIXELS_PER_SLOT_PIXEL;
        }
    }
}
