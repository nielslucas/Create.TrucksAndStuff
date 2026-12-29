package net.forshen.createtrucksandstuff.waterjet;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Works out which cuts to do on an item. A plan that needs more water than the tank holds is no plan: the item would
 * wait under the Waterjet forever.
 */
public final class CutPlanner {
    private CutPlanner() {
    }

    /** Every single cut of the item. One that leaves several parts counts once. */
    public static <T, R> List<CutPlan<T, R>> singleCuts(T item, Function<T, List<Cut<T, R>>> cutsOf, int tankSize) {
        Set<R> seen = new HashSet<>();

        return cutsOf.apply(item).stream()
            .filter(cut -> cut.water() <= tankSize && seen.add(cut.recipe()))
            .map(cut -> new CutPlan<>(List.of(cut)))
            .toList();
    }

    /** Every part that cuts can make of the item, the ones with the fewest cuts first and always in the same order. */
    public static <T, R> List<T> partsOf(T item, Function<T, List<Cut<T, R>>> cutsOf) {
        List<T> parts = new ArrayList<>();
        Queue<T> toCut = new ArrayDeque<>(List.of(item));

        while (!toCut.isEmpty()) {
            for (Cut<T, R> cut : cutsOf.apply(toCut.remove())) {
                if (cut.part().equals(item) || parts.contains(cut.part())) {
                    continue;
                }

                parts.add(cut.part());

                // cutting on from one of several parts would lose the others
                if (cut.count() == 1) {
                    toCut.add(cut.part());
                }
            }
        }

        return parts;
    }

    /** The fewest cuts from the item to a wanted part; none when the item is wanted itself or no cut leads there. */
    public static <T, R> Optional<CutPlan<T, R>> towards(T item, Function<T, List<Cut<T, R>>> cutsOf,
                                                         Predicate<T> wanted, int tankSize) {
        if (wanted.test(item)) {
            return Optional.empty();
        }

        Queue<List<Cut<T, R>>> ways = new ArrayDeque<>();
        Set<T> seen = new HashSet<>();

        ways.add(List.of());
        seen.add(item);

        while (!ways.isEmpty()) {
            List<Cut<T, R>> way = ways.remove();
            T reached = way.isEmpty() ? item : way.getLast().part();

            for (Cut<T, R> cut : cutsOf.apply(reached)) {
                boolean isWanted = wanted.test(cut.part());

                // cutting on from one of several parts would lose the others
                if (!isWanted && (cut.count() != 1 || !seen.add(cut.part()))) {
                    continue;
                }

                List<Cut<T, R>> longerWay = new ArrayList<>(way);

                longerWay.add(cut);

                if (!isWanted) {
                    ways.add(longerWay);
                    continue;
                }

                CutPlan<T, R> plan = new CutPlan<>(List.copyOf(longerWay));

                return plan.water() <= tankSize ? Optional.of(plan) : Optional.empty();
            }
        }

        return Optional.empty();
    }
}
