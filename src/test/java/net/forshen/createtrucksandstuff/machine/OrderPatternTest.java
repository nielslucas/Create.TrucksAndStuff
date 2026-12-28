package net.forshen.createtrucksandstuff.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class OrderPatternTest {
    private static final String EMPTY = "";

    @Test
    void fillsTheNineSlotsOfAPackage() {
        assertEquals(List.of("sheet", "sheet", "bars", "", "", "", "", "", ""),
            new OrderPattern<>(List.of("sheet", "sheet", "bars"), 0).slots(EMPTY));
    }

    // the Truck Fuel Tank and the Truck Bull Bar both take two Steel Sheets
    @Test
    void weldsWithTheSameIngredientsStayApart() {
        List<String> sheets = List.of("sheet", "sheet");

        assertEquals(new OrderPattern<>(sheets, 0), roundTrip(new OrderPattern<>(sheets, 0)));
        assertEquals(new OrderPattern<>(sheets, 1), roundTrip(new OrderPattern<>(sheets, 1)));
    }

    @Test
    void keepsAFullPackageWhole() {
        OrderPattern<String> full = new OrderPattern<>(Collections.nCopies(9, "sheet"), 0);

        assertEquals(full, roundTrip(full));
    }

    @Test
    void anEmptyPatternIsNoWeld() {
        assertTrue(OrderPattern.read(Collections.nCopies(9, EMPTY), String::isEmpty).isEmpty());
        assertTrue(OrderPattern.read(List.<String>of(), String::isEmpty).isEmpty());
    }

    private static OrderPattern<String> roundTrip(OrderPattern<String> pattern) {
        Optional<OrderPattern<String>> read = OrderPattern.read(pattern.slots(EMPTY), String::isEmpty);

        return read.orElseThrow();
    }
}
