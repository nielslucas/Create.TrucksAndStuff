package net.forshen.createtrucksandstuff.welder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The ingredients of one weld in the nine slots of a package's recipe. Welds that take the same ingredients differ in
 * the number of empty slots in front: the variant. A Re-Packager keeps the slots as they are, so it survives one.
 */
record WeldPattern<T>(List<T> ingredients, int variant) {
    private static final int SLOTS = 9;

    List<T> slots(T empty) {
        List<T> slots = new ArrayList<>();

        for (int slot = 0; slot < variant; slot++) {
            slots.add(empty);
        }

        slots.addAll(ingredients);

        while (slots.size() < SLOTS) {
            slots.add(empty);
        }

        return slots;
    }

    /** What slots() made of it; empty when nothing lies in the slots. */
    static <T> Optional<WeldPattern<T>> read(List<T> slots, Predicate<T> isEmpty) {
        int first = 0;
        int end = slots.size();

        while (first < end && isEmpty.test(slots.get(first))) {
            first++;
        }

        while (end > first && isEmpty.test(slots.get(end - 1))) {
            end--;
        }

        return first == end ? Optional.empty() : Optional.of(new WeldPattern<>(slots.subList(first, end), first));
    }
}
