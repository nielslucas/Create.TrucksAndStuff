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

    /** The first cut of the item. */
    public static <T, R> Optional<CutPlan<T, R>> oneStep(T item, Function<T, List<Cut<T, R>>> cutsOf, int tankSize) {
        return cutsOf.apply(item).stream()
            .filter(cut -> cut.water() <= tankSize)
            .findFirst()
            .map(cut -> new CutPlan<>(List.of(cut)));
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
