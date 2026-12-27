package net.forshen.createtrucksandstuff.hitch;

import java.lang.ref.WeakReference;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What stood in front of and behind one element of a row, null at an end of the row. Held weakly, so remembering a
 * carriage's neighbours keeps no train alive.
 */
record Neighbours<T>(WeakReference<T> front, WeakReference<T> back) {
    static <T> Neighbours<T> of(List<T> row, int index) {
        return new Neighbours<>(new WeakReference<>(at(row, index - 1)), new WeakReference<>(at(row, index + 1)));
    }

    /** Whether the element, now at this index of this row, still has the same neighbours. */
    boolean stillAround(List<T> row, int index) {
        return front.refersTo(at(row, index - 1)) && back.refersTo(at(row, index + 1));
    }

    private static <T> @Nullable T at(List<T> row, int index) {
        return index >= 0 && index < row.size() ? row.get(index) : null;
    }
}
