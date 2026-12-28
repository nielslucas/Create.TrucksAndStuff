package net.forshen.createtrucksandstuff.welder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WeldPatternTest {
    private static final String EMPTY = "";

    @Test
    void fillsTheNineSlotsOfAPackage() {
        assertEquals(List.of("sheet", "sheet", "bars", "", "", "", "", "", ""),
            new WeldPattern<>(List.of("sheet", "sheet", "bars"), 0).slots(EMPTY));
    }

    // the Truck Fuel Tank and the Truck Bull Bar both take two Steel Sheets
    @Test
    void weldsWithTheSameIngredientsStayApart() {
        List<String> sheets = List.of("sheet", "sheet");

        assertEquals(new WeldPattern<>(sheets, 0), roundTrip(new WeldPattern<>(sheets, 0)));
        assertEquals(new WeldPattern<>(sheets, 1), roundTrip(new WeldPattern<>(sheets, 1)));
    }

    @Test
    void keepsAFullPackageWhole() {
        WeldPattern<String> full = new WeldPattern<>(Collections.nCopies(9, "sheet"), 0);

        assertEquals(full, roundTrip(full));
    }

    @Test
    void anEmptyPatternIsNoWeld() {
        assertTrue(WeldPattern.read(Collections.nCopies(9, EMPTY), String::isEmpty).isEmpty());
        assertTrue(WeldPattern.read(List.<String>of(), String::isEmpty).isEmpty());
    }

    private static WeldPattern<String> roundTrip(WeldPattern<String> pattern) {
        Optional<WeldPattern<String>> read = WeldPattern.read(pattern.slots(EMPTY), String::isEmpty);

        return read.orElseThrow();
    }
}
