package net.forshen.createtrucksandstuff.welder;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class IngredientPickerTest {
    private static final Predicate<String> SHEET = "sheet"::equals;
    private static final Predicate<String> PANE = "pane"::equals;

    @Test
    void takesFromOneStack() {
        assertArrayEquals(new int[] {7}, pick(Collections.nCopies(7, SHEET), List.of("sheet"), 64));
    }

    @Test
    void takesEachIngredientFromItsOwnStack() {
        assertArrayEquals(new int[] {1, 0, 2}, pick(List.of(SHEET, SHEET, PANE), List.of("pane", "bars", "sheet"), 5));
    }

    @Test
    void goesOnInTheNextStackWhenOneRunsOut() {
        assertArrayEquals(new int[] {2, 1}, pick(Collections.nCopies(3, SHEET), List.of("sheet", "sheet"), 2));
    }

    @Test
    void findsNothingWhenAnItemIsShort() {
        assertTrue(IngredientPicker.pick(Collections.nCopies(3, SHEET), List.of("sheet"), slot -> 2).isEmpty());
        assertTrue(IngredientPicker.pick(List.of(SHEET, PANE), List.of("sheet"), slot -> 64).isEmpty());
    }

    @Test
    void countsHowOftenAllIngredientsAreThere() {
        List<Predicate<String>> door = List.of(SHEET, SHEET, PANE);

        assertEquals(2, IngredientPicker.times(door, List.of("sheet", "pane"), slot -> slot == 0 ? 5 : 2));
        assertEquals(0, IngredientPicker.times(door, List.of("sheet"), slot -> 64));
    }

    private static int[] pick(List<Predicate<String>> ingredients, List<String> slots, int countPerSlot) {
        return IngredientPicker.pick(ingredients, slots, slot -> countPerSlot).orElseThrow();
    }
}
