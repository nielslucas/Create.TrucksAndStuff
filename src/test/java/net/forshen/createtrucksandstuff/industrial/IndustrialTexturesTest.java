package net.forshen.createtrucksandstuff.industrial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The Industrial truck parts have the dark steel the parts had before the light steel look: every texture the
 * industrial specs render exists next to its light twin, with the same size, and the steel ones are dark.
 */
class IndustrialTexturesTest {
    private static final Path ART = Path.of("art");
    private static final Path TEXTURES = Path.of("src/main/resources/assets/create_trucksandstuff/textures/block");
    private static final List<String> DARK_STEEL = List.of("casing", "fender", "frame");
    private static final double MAX_DARK_MEAN = 100;

    @Test
    void everyIndustrialTextureHasALightTwinOfTheSameSize() throws IOException {
        List<String> names = industrialTextureNames();

        assertFalse(names.isEmpty());

        for (String name : names) {
            BufferedImage industrial = read("industrial_" + name);
            BufferedImage light = read(name);

            assertEquals(light.getWidth(), industrial.getWidth(), name + " width");
            assertEquals(light.getHeight(), industrial.getHeight(), name + " height");
        }
    }

    @Test
    void industrialSteelIsDark() throws IOException {
        for (String name : DARK_STEEL) {
            BufferedImage image = read("industrial_truck_" + name);
            double sum = 0;
            int count = 0;

            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getRGB(x, y);

                    if ((argb >>> 24) < 128) {
                        continue;
                    }

                    sum += 0.299 * ((argb >> 16) & 0xFF) + 0.587 * ((argb >> 8) & 0xFF) + 0.114 * (argb & 0xFF);
                    count++;
                }
            }

            assertTrue(sum / count < MAX_DARK_MEAN, name + " mean luminance " + sum / count);
        }
    }

    // the light name of every texture the industrial specs render: "image block/industrial_truck_x.png" gives "truck_x"
    private static List<String> industrialTextureNames() throws IOException {
        List<String> names = new ArrayList<>();

        try (Stream<Path> specs = Files.list(ART)) {
            for (Path spec : specs.filter(path -> path.getFileName().toString().startsWith("industrial_truck_")
                && path.toString().endsWith(".pxl")).toList()) {
                for (String line : Files.readAllLines(spec)) {
                    if (line.startsWith("image block/industrial_")) {
                        names.add(line.substring("image block/industrial_".length(), line.length() - ".png".length()));
                    }
                }
            }
        }

        return names;
    }

    private static BufferedImage read(String name) throws IOException {
        return ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
    }
}
