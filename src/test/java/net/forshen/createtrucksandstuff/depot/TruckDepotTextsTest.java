package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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

    @Test
    void everyAssemblyMessageOfCreateGetsTheDepotsOwnText() {
        List<String> messages = List.of("bogey_created", "bogeys_too_close", "frontmost_bogey_at_station", "no_bogeys",
            "no_controls", "not_connected_in_order", "nothing_attached", "requires_casing", "sideways_controls",
            "single_bogey_carriage", "too_many_bogeys");

        for (String message : messages) {
            assertEquals("create_trucksandstuff.depot.train_assembly." + message,
                TruckDepotTexts.ownKey("create.train_assembly." + message));
        }
    }

    @Test
    void otherTextsKeepTheirKey() {
        String otherCreateText = "create.gui.assembly.exception.structureTooLarge";
        String otherModText = "othermod.train_assembly.no_controls";

        assertEquals(otherCreateText, TruckDepotTexts.ownKey(otherCreateText));
        assertEquals(otherModText, TruckDepotTexts.ownKey(otherModText));
    }

    @Test
    void messagesNameTheTruckPartsToUse() throws IOException {
        String lang = Files.readString(LANG);

        assertTrue(textOf(lang, "train_assembly.no_controls").contains("Truck Steering Wheel"));
        assertTrue(textOf(lang, "train_assembly.requires_casing").contains("Truck Casing"));
    }

    private static String textOf(String lang, String key) {
        String start = "\"" + TruckDepotTexts.PREFIX + key + "\": \"";
        int from = lang.indexOf(start);

        assertTrue(from >= 0, key);

        return lang.substring(from + start.length(), lang.indexOf('\n', from));
    }
}
