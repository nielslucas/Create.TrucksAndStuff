package net.forshen.createtrucksandstuff.welder;

import java.util.List;
import java.util.Optional;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Finds the ingredients of a weld among the items on the table. */
final class IngredientPicker {
    private IngredientPicker() {
    }

    /** How many items to take from each slot, one for each ingredient; empty when one is missing. */
    static <T> Optional<int[]> pick(List<? extends Predicate<T>> ingredients, List<T> slots, IntUnaryOperator countIn) {
        int[] taken = new int[slots.size()];

        for (Predicate<T> ingredient : ingredients) {
            int slot = firstSlot(ingredient, slots, countIn, taken);

            if (slot < 0) {
                return Optional.empty();
            }

            taken[slot]++;
        }

        return Optional.of(taken);
    }

    /** How many times all ingredients can be picked from the slots. */
    static <T> int times(List<? extends Predicate<T>> ingredients, List<T> slots, IntUnaryOperator countIn) {
        int[] used = new int[slots.size()];
        int times = 0;

        while (true) {
            Optional<int[]> taken = pick(ingredients, slots, slot -> countIn.applyAsInt(slot) - used[slot]);

            if (taken.isEmpty()) {
                return times;
            }

            for (int slot = 0; slot < used.length; slot++) {
                used[slot] += taken.get()[slot];
            }

            times++;
        }
    }

    private static <T> int firstSlot(Predicate<T> ingredient, List<T> slots, IntUnaryOperator countIn, int[] taken) {
        for (int slot = 0; slot < taken.length; slot++) {
            if (taken[slot] < countIn.applyAsInt(slot) && ingredient.test(slots.get(slot))) {
                return slot;
            }
        }

        return -1;
    }
}
