package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every message about a driving truck has an English text that talks about trucks and roads. */
public class TruckDrivingTextsTest {
    private static final Path LANG = Path.of("src/main/resources/assets/create_trucksandstuff/lang/en_us.json");

    @Test
    void everyReplacedKeyHasATruckText() throws IOException {
        List<String> lines = Files.readAllLines(LANG);

        for (String key : TruckDrivingTexts.REPLACED_KEYS) {
            String start = "\"" + TruckDrivingTexts.PREFIX + key + "\": \"";
            String line = lines.stream().filter(candidate -> candidate.contains(start)).findFirst().orElse("");

            assertFalse(line.isEmpty(), key);

            String text = line.substring(line.indexOf(start) + start.length()).toLowerCase();

            for (String trainWord : List.of("train", "track", "carriage", "station")) {
                assertFalse(text.contains(trainWord), line);
            }
        }
    }

    @Test
    void textsWithAValueStillShowIt() throws IOException {
        List<String> lines = Files.readAllLines(LANG);

        for (String key : List.of("train.status", "train.status.no_match", "train.relocate")) {
            String start = "\"" + TruckDrivingTexts.PREFIX + key + "\"";

            assertTrue(lines.stream().anyMatch(line -> line.contains(start) && line.contains("%1$s")), key);
        }
    }

    @Test
    void onlyTextsAboutTrainsGetATruckText() {
        assertEquals("create_trucksandstuff.truck_driving.train.status.collision",
            TruckDrivingTexts.ownKey("train.status.collision"));
        assertEquals("create.train.status.navigation_success", TruckDrivingTexts.ownKey("train.status.navigation_success"));
    }
}
