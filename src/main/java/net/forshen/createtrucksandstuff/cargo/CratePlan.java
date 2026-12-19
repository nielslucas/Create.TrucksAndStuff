package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The wooden crates a group of Cargo Pallets draws for its load. Every group shape has one fixed plan: two layers of
 * crates 1 to 3 blocks long, each spot with its own height and wood tone, two crate-blocks per pallet. The plan is in
 * fill order (bottom layer first, then row by row), and a crate shows once the group's packages reach its first block.
 */
public final class CratePlan {
    public static final int PACKAGES_PER_PALLET = 27;
    private static final int CRATE_BLOCKS_PER_PALLET = 2;

    /**
     * One crate, in blocks from the group's origin pallet; {@code bottom} and {@code height} in pixels above the pallet
     * top. {@code startUnit} is how many crate-blocks come before it in the plan.
     */
    public record Crate(int x, int z, int length, boolean alongX, int layer, int bottom, int height, int tone, int startUnit) {
    }

    // authored for width >= depth, crates along x: {x, z, length, layer, height, tone}, in fill order
    private static final Map<String, int[][]> PLANS = Map.of(
        "1x1", new int[][] {
            {0, 0, 1, 0, 8, 0},
            {0, 0, 1, 1, 6, 1}},
        "2x1", new int[][] {
            {0, 0, 2, 0, 8, 0},
            {0, 0, 1, 1, 6, 2}, {1, 0, 1, 1, 5, 1}},
        "3x1", new int[][] {
            {0, 0, 3, 0, 9, 0},
            {0, 0, 2, 1, 6, 1}, {2, 0, 1, 1, 7, 2}},
        "2x2", new int[][] {
            {0, 0, 2, 0, 8, 0}, {0, 1, 1, 0, 9, 1}, {1, 1, 1, 0, 7, 2},
            {0, 0, 2, 1, 6, 2}, {0, 1, 1, 1, 5, 0}, {1, 1, 1, 1, 7, 1}},
        "3x2", new int[][] {
            {0, 0, 3, 0, 9, 0}, {0, 1, 2, 0, 7, 1}, {2, 1, 1, 0, 10, 2},
            {0, 0, 1, 1, 6, 2}, {1, 0, 2, 1, 5, 0}, {0, 1, 2, 1, 7, 2}, {2, 1, 1, 1, 5, 0}},
        // the approved mockup
        "3x3", new int[][] {
            {0, 0, 3, 0, 9, 0}, {0, 1, 2, 0, 7, 1}, {2, 1, 1, 0, 10, 2}, {0, 2, 3, 0, 8, 1},
            {0, 0, 1, 1, 6, 2}, {1, 0, 2, 1, 5, 0}, {0, 1, 2, 1, 7, 2}, {2, 1, 1, 1, 5, 0}, {0, 2, 3, 1, 6, 2}});

    private CratePlan() {
    }

    /** The plan of a group {@code width} blocks along x and {@code depth} along z, both 1 to 3. */
    public static List<Crate> plan(int width, int depth) {
        boolean turned = depth > width;
        int[][] rows = PLANS.get(Math.max(width, depth) + "x" + Math.min(width, depth));
        List<Crate> lengthwise = new ArrayList<>();
        int startUnit = 0;

        for (int[] row : rows) {
            int x = row[0];
            int z = row[1];
            int length = row[2];
            int layer = row[3];
            int bottom = layer == 0 ? 0 : topBelow(lengthwise, x, z);

            lengthwise.add(new Crate(x, z, length, true, layer, bottom, row[4], row[5], startUnit));
            startUnit += length;
        }

        if (!turned) {
            return List.copyOf(lengthwise);
        }

        return lengthwise.stream()
            .map(crate -> new Crate(crate.z, crate.x, crate.length, false, crate.layer, crate.bottom, crate.height,
                crate.tone, crate.startUnit))
            .toList();
    }

    /** The crates of {@code plan} that show for {@code count} packages in a group of {@code pallets}. */
    public static List<Crate> visible(List<Crate> plan, int count, int pallets) {
        int units = Math.min(ceilDivide(count * CRATE_BLOCKS_PER_PALLET, PACKAGES_PER_PALLET), CRATE_BLOCKS_PER_PALLET * pallets);

        return plan.stream().filter(crate -> crate.startUnit < units).toList();
    }

    public static boolean full(int count, int pallets) {
        return count >= PACKAGES_PER_PALLET * pallets;
    }

    // the top of the bottom-layer crate under the block at x, z
    private static int topBelow(List<Crate> crates, int x, int z) {
        for (Crate crate : crates) {
            if (crate.layer == 0 && crate.z == z && x >= crate.x && x < crate.x + crate.length) {
                return crate.bottom + crate.height;
            }
        }

        throw new IllegalStateException("no crate under " + x + "," + z);
    }

    private static int ceilDivide(int dividend, int divisor) {
        return (dividend + divisor - 1) / divisor;
    }
}
