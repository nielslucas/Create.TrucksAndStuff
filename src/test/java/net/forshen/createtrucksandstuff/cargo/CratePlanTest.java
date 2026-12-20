package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CratePlan.Crate;
import org.junit.jupiter.api.Test;

/**
 * The crates a group of Cargo Pallets draws: two layers of crates 1 to 3 blocks long, two crate-blocks per pallet,
 * shown from the bottom layer up as the group fills (27 packages per pallet).
 */
class CratePlanTest {
    @Test
    void everyShapeHoldsTwoCrateBlocksPerPallet() {
        for (int width = 1; width <= 3; width++) {
            for (int depth = 1; depth <= 3; depth++) {
                int blocks = CratePlan.plan(width, depth).stream().mapToInt(Crate::length).sum();

                assertEquals(2 * width * depth, blocks, width + "x" + depth);
            }
        }
    }

    @Test
    void eachLayerCoversEveryCellOnce() {
        for (int width = 1; width <= 3; width++) {
            for (int depth = 1; depth <= 3; depth++) {
                for (int layer = 0; layer < 2; layer++) {
                    int[][] covered = new int[width][depth];

                    for (Crate crate : CratePlan.plan(width, depth)) {
                        if (crate.layer() != layer) {
                            continue;
                        }

                        for (int step = 0; step < crate.length(); step++) {
                            covered[crate.x() + (crate.alongX() ? step : 0)][crate.z() + (crate.alongX() ? 0 : step)]++;
                        }
                    }

                    for (int x = 0; x < width; x++) {
                        for (int z = 0; z < depth; z++) {
                            assertEquals(1, covered[x][z], width + "x" + depth + " layer " + layer + " at " + x + "," + z);
                        }
                    }
                }
            }
        }
    }

    @Test
    void upperCratesSitOnOneLowerCrate() {
        for (int width = 1; width <= 3; width++) {
            for (int depth = 1; depth <= 3; depth++) {
                List<Crate> plan = CratePlan.plan(width, depth);
                String shape = width + "x" + depth;

                for (Crate upper : plan) {
                    if (upper.layer() != 1) {
                        continue;
                    }

                    Crate lower = plan.stream()
                        .filter(crate -> crate.layer() == 0 && contains(crate, upper))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError(shape + " " + upper + " stands on no one crate"));

                    assertEquals(lower.bottom() + lower.height(), upper.bottom(), shape + " " + upper);
                }
            }
        }
    }

    @Test
    void cratesAreOneToThreeLongAndFiveToTenHigh() {
        for (int width = 1; width <= 3; width++) {
            for (int depth = 1; depth <= 3; depth++) {
                for (Crate crate : CratePlan.plan(width, depth)) {
                    assertTrue(crate.length() >= 1 && crate.length() <= 3, crate.toString());
                    assertTrue(crate.height() >= 5 && crate.height() <= 10, crate.toString());
                    assertTrue(crate.tone() >= 0 && crate.tone() <= 2, crate.toString());
                }
            }
        }
    }

    @Test
    void turnedShapeRunsAlongItsLongSide() {
        List<Crate> lengthwise = CratePlan.plan(3, 1);
        List<Crate> turned = CratePlan.plan(1, 3);

        assertEquals(lengthwise.size(), turned.size());

        for (int index = 0; index < turned.size(); index++) {
            Crate original = lengthwise.get(index);
            Crate crate = turned.get(index);

            assertFalse(crate.alongX(), crate.toString());
            assertEquals(original.x(), crate.z());
            assertEquals(original.z(), crate.x());
            assertEquals(original.length(), crate.length());
            assertEquals(original.height(), crate.height());
        }
    }

    @Test
    void onePackageShowsTheFirstCrate() {
        List<Crate> visible = CratePlan.visible(CratePlan.plan(3, 3), 1, 9);

        assertEquals(1, visible.size());
        assertEquals(3, visible.getFirst().length());
        assertEquals(0, visible.getFirst().z());
        assertEquals(0, visible.getFirst().layer());
    }

    @Test
    void emptyShowsNothingAndFullShowsAll() {
        List<Crate> plan = CratePlan.plan(3, 3);

        assertTrue(CratePlan.visible(plan, 0, 9).isEmpty());
        assertEquals(plan, CratePlan.visible(plan, 243, 9));
        assertTrue(CratePlan.full(243, 9));
        assertFalse(CratePlan.full(242, 9));
    }

    // 122 packages: ceil(244 / 27) = 10 units, the 9 blocks of the bottom layer and the first upper crate
    @Test
    void halfFillsTheBottomLayer() {
        List<Crate> visible = CratePlan.visible(CratePlan.plan(3, 3), 122, 9);
        List<Crate> bottomLayer = CratePlan.plan(3, 3).stream().filter(crate -> crate.layer() == 0).toList();

        assertEquals(bottomLayer.size() + 1, visible.size());
        assertTrue(visible.containsAll(bottomLayer));
        assertEquals(1, visible.getLast().layer());
    }

    private static boolean contains(Crate lower, Crate upper) {
        for (int step = 0; step < upper.length(); step++) {
            int x = upper.x() + (upper.alongX() ? step : 0);
            int z = upper.z() + (upper.alongX() ? 0 : step);
            boolean inside = lower.alongX()
                ? z == lower.z() && x >= lower.x() && x < lower.x() + lower.length()
                : x == lower.x() && z >= lower.z() && z < lower.z() + lower.length();

            if (!inside) {
                return false;
            }
        }

        return true;
    }

    // a Corner's cut pallet gets no crate: nothing may hang over the cut
    @Test
    void cratesOverBlockedCellsAreLeftOut() {
        List<Crate> kept = CratePlan.without(CratePlan.plan(2, 2), Set.of(new Cell(1, 1)));

        assertFalse(kept.isEmpty());

        for (Crate crate : kept) {
            assertFalse(covers(crate, 1, 1), crate.toString());
        }
    }

    @Test
    void nothingBlockedKeepsThePlan() {
        List<Crate> plan = CratePlan.plan(3, 2);

        assertEquals(plan, CratePlan.without(plan, Set.of()));
    }

    // in 2×2 the bottom crate along the first row is two blocks long: blocking (1, 0) drops it, so the top-layer crate
    // on its other block (0, 0) has nothing to stand on and goes too
    @Test
    void upperCrateOverDroppedCrateGoes() {
        List<Crate> kept = CratePlan.without(CratePlan.plan(2, 2), Set.of(new Cell(1, 0)));

        for (Crate crate : kept) {
            assertFalse(covers(crate, 0, 0), crate.toString());
        }
    }

    private static boolean covers(Crate crate, int x, int z) {
        if (crate.alongX()) {
            return crate.z() == z && x >= crate.x() && x < crate.x() + crate.length();
        }

        return crate.x() == x && z >= crate.z() && z < crate.z() + crate.length();
    }
}
