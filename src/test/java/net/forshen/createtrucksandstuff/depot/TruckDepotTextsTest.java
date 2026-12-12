package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Every text the depot replaces has an English text of its own, and none of them talks about trains or bogeys. */
public class TruckDepotTextsTest {
    private static final Path LANG = Path.of("src/main/resources/assets/create_trucksandstuff/lang/en_us.json");

    @Test
    void everyReplacedKeyHasAnEnglishText() throws IOException {
        String lang = Files.readString(LANG);

        for (String key : TruckDepotTexts.REPLACED_KEYS) {
            assertTrue(lang.contains("\"" + TruckDepotTexts.PREFIX + key + "\""), key);
        }

        assertTrue(lang.contains("\"" + TruckDepotTexts.UNNAMED_TRUCK + "\""));
        assertTrue(lang.contains("\"" + TruckDepotTexts.AXLE_CREATED + "\""));
    }

    @Test
    void depotTextsDoNotTalkAboutTrains() throws IOException {
        for (String line : Files.readAllLines(LANG)) {
            if (!line.contains("\"" + TruckDepotTexts.PREFIX) && !line.contains("\"create_trucksandstuff.truck")) {
                continue;
            }

            String text = line.substring(line.indexOf("\": \"") + 4).toLowerCase();

            assertFalse(text.contains("train"), line);
            assertFalse(text.contains("bogey"), line);
        }
    }
}
