package net.forshen.createtrucksandstuff.dye;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The dyeable truck parts have a light steel base texture, close to the Steel Ingot, that a dye colour multiplies. The
 * texture must stay light, and keep enough contrast between frame, plate and rivets that detail survives a dark dye.
 */
class TruckSteelTexturesTest {
    private static final Path TEXTURES = Path.of("src/main/resources/assets/create_trucksandstuff/textures/block");
    // the textures that are steel all over (no wood, glass or brass)
    private static final List<String> METAL = List.of("truck_casing", "steel_block", "truck_frame", "truck_fender", "truck_bull_bar_steel",
        "truck_exhaust_pipe");
    // the plain noisy plate has no frame or rivets to keep apart, so only its brightness is checked
    private static final List<String> DETAILED = List.of("truck_casing", "steel_block", "truck_frame", "truck_fender", "truck_exhaust_pipe");
    private static final double MIN_MEAN = 110;
    private static final double MAX_MEAN = 190;
    // the frame sheet is mostly one flat filler colour around its rails, which lowers its span; hence 50 rather than 60
    private static final double MIN_SPAN = 50;

    @Test
    void metalTexturesAreLightSteel() throws IOException {
        for (String name : METAL) {
            List<Double> luminances = luminances(name);
            double mean = luminances.stream().mapToDouble(Double::doubleValue).average().orElseThrow();

            assertTrue(mean >= MIN_MEAN && mean <= MAX_MEAN, name + " mean luminance " + mean);
        }
    }

    @Test
    void metalTexturesKeepContrastForDarkDyes() throws IOException {
        for (String name : DETAILED) {
            List<Double> luminances = luminances(name);
            double span = percentile(luminances, 0.9) - percentile(luminances, 0.1);

            assertTrue(span >= MIN_SPAN, name + " 10th to 90th percentile span " + span);
        }
    }

    private static List<Double> luminances(String name) throws IOException {
        BufferedImage image = ImageIO.read(TEXTURES.resolve(name + ".png").toFile());
        List<Double> luminances = new ArrayList<>();

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);

                if ((argb >>> 24) < 128) {
                    continue;
                }

                luminances.add(0.299 * ((argb >> 16) & 0xFF) + 0.587 * ((argb >> 8) & 0xFF) + 0.114 * (argb & 0xFF));
            }
        }

        return luminances;
    }

    private static double percentile(List<Double> values, double fraction) {
        List<Double> sorted = new ArrayList<>(values);

        Collections.sort(sorted);

        return sorted.get((int) Math.min(sorted.size() - 1, Math.floor(fraction * sorted.size())));
    }
}
