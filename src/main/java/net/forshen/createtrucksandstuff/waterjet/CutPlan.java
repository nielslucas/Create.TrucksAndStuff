package net.forshen.createtrucksandstuff.waterjet;

import java.util.List;

/** The cuts, at least one, that the Waterjet does on an item in one go. */
public record CutPlan<T, R>(List<Cut<T, R>> cuts) {
    public int water() {
        return cuts.stream().mapToInt(Cut::water).sum();
    }

    public int duration() {
        return cuts.stream().mapToInt(Cut::duration).sum();
    }

    public T part() {
        return cuts.getLast().part();
    }
}
