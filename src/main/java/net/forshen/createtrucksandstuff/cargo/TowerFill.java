package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * How a tower of stacked Cargo Pallet groups on a truck shows its packages: all of them added up and handed out group by
 * group, front first and then bottom up as the Postbox loads, but a group only once every group it stands on is full. So
 * the front stack fills to the top first, and no crate ever floats over an empty spot.
 */
public final class TowerFill {
    /**
     * A group of the tower: {@code capacity} packages, {@code front} its distance from the front (lower is further
     * forward), {@code level} its block height and {@code below} the indexes of the groups it stands on.
     */
    public record Group(int capacity, int front, int level, Set<Integer> below) {
    }

    /** One package that goes from the pallet at index {@code from} to the one at {@code to}. */
    public record Move(int from, int to) {
    }

    private TowerFill() {
    }

    /** The count each of {@code groups} draws for {@code total} packages in the tower, in the same order. */
    public static int[] shown(List<Group> groups, int total) {
        int[] shown = new int[groups.size()];
        List<Integer> order = new ArrayList<>();
        int remaining = total;

        for (int index = 0; index < groups.size(); index++) {
            order.add(index);
        }

        order.sort(Comparator.<Integer>comparingInt(index -> groups.get(index).front)
            .thenComparingInt(index -> groups.get(index).level)
            .thenComparingInt(index -> index));

        while (remaining > 0) {
            OptionalInt found = nextToFill(groups, order, shown);

            if (found.isEmpty()) {
                break;
            }

            int next = found.getAsInt();
            int given = Math.min(remaining, groups.get(next).capacity - shown[next]);

            shown[next] += given;
            remaining -= given;
        }

        return shown;
    }

    /**
     * The fewest moves that bring each pallet from its {@code counts} to its {@code targets}: from the last pallet with
     * too many to the first with too few, until one side runs out.
     */
    public static List<Move> moves(int[] counts, int[] targets) {
        int[] left = counts.clone();
        List<Move> moves = new ArrayList<>();
        int to = 0;
        int from = left.length - 1;

        while (true) {
            while (to < left.length && left[to] >= targets[to]) {
                to++;
            }

            while (from >= 0 && left[from] <= targets[from]) {
                from--;
            }

            if (to >= left.length || from < 0) {
                return moves;
            }

            left[from]--;
            left[to]++;
            moves.add(new Move(from, to));
        }
    }

    // the first group in order that has room and stands only on full groups; empty when none does
    private static OptionalInt nextToFill(List<Group> groups, List<Integer> order, int[] shown) {
        for (int index : order) {
            Group group = groups.get(index);

            if (shown[index] >= group.capacity) {
                continue;
            }

            boolean standsOnFull = group.below.stream().allMatch(below -> shown[below] >= groups.get(below).capacity);

            if (standsOnFull) {
                return OptionalInt.of(index);
            }
        }

        return OptionalInt.empty();
    }
}
