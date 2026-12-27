package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Seam;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import org.junit.jupiter.api.Test;

/**
 * Cargo Pallets form a group from mutual links (both pallets flag each other). A group is a full rectangle of at most
 * 3×3; anything else (an L, a one-sided link, a link to an empty spot) falls back to single pallets.
 */
class CargoGroupTest {
    @Test
    void singlePalletIsOneByOne() {
        TestLinks links = new TestLinks().pallet(0, 0);

        assertEquals(new CargoGroup(0, 0, 1, 1), CargoGroup.of(cell(0, 0), links));
    }

    @Test
    void mutualLinksMakeARectangle() {
        TestLinks links = new TestLinks();

        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 2; z++) {
                links.pallet(x, z);
            }
        }

        links.link(0, 0, Side.EAST).link(1, 0, Side.EAST).link(0, 1, Side.EAST).link(1, 1, Side.EAST);
        links.link(0, 0, Side.SOUTH).link(1, 0, Side.SOUTH).link(2, 0, Side.SOUTH);

        CargoGroup group = CargoGroup.of(cell(1, 1), links);

        assertEquals(new CargoGroup(0, 0, 3, 2), group);
        assertEquals(6, group.pallets());
        assertTrue(group.isOrigin(cell(0, 0)));
        assertFalse(group.isOrigin(cell(1, 0)));
    }

    @Test
    void oneSidedLinkDoesNotCount() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0);

        links.flag(0, 0, Side.EAST);

        assertEquals(new CargoGroup(0, 0, 1, 1), CargoGroup.of(cell(0, 0), links));
        assertEquals(new CargoGroup(1, 0, 1, 1), CargoGroup.of(cell(1, 0), links));
    }

    @Test
    void missingNeighbourDoesNotCount() {
        TestLinks links = new TestLinks().pallet(0, 0);

        links.flag(0, 0, Side.EAST);

        assertEquals(new CargoGroup(0, 0, 1, 1), CargoGroup.of(cell(0, 0), links));
    }

    @Test
    void lShapeFallsBackToSingles() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(0, 1).pallet(1, 1);

        links.link(0, 0, Side.EAST).link(0, 0, Side.SOUTH);

        assertEquals(new CargoGroup(0, 0, 1, 1), CargoGroup.of(cell(0, 0), links));
        assertEquals(new CargoGroup(0, 1, 1, 1), CargoGroup.of(cell(0, 1), links));
        assertEquals(new CargoGroup(1, 1, 1, 1), CargoGroup.of(cell(1, 1), links));
    }

    @Test
    void canLinkGrowsARectangle() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(0, 1).pallet(1, 1);

        links.link(0, 0, Side.EAST).link(0, 1, Side.EAST);

        assertTrue(CargoGroup.canLink(cell(0, 0), Side.SOUTH, links));
    }

    @Test
    void canLinkRefusesFourLong() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(2, 0).pallet(3, 0);

        links.link(0, 0, Side.EAST).link(1, 0, Side.EAST);

        assertFalse(CargoGroup.canLink(cell(2, 0), Side.EAST, links));
    }

    @Test
    void canLinkAllowsAnLWithinThreeByThree() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(0, 1);

        links.link(0, 0, Side.EAST);

        assertTrue(CargoGroup.canLink(cell(0, 0), Side.SOUTH, links));
    }

    @Test
    void anUnfinishedLShowsItsPalletsAlone() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(0, 1);

        links.link(0, 0, Side.EAST).link(0, 0, Side.SOUTH);

        assertEquals(new CargoGroup(1, 0, 1, 1), CargoGroup.of(cell(1, 0), links));
    }

    @Test
    void canLinkRefusesAnLWiderThanThree() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(2, 0).pallet(3, 0).pallet(0, 1);

        links.link(0, 0, Side.EAST).link(1, 0, Side.EAST).link(0, 0, Side.SOUTH);

        assertFalse(CargoGroup.canLink(cell(2, 0), Side.EAST, links));
    }

    @Test
    void canLinkNeedsAPalletThere() {
        TestLinks links = new TestLinks().pallet(0, 0);

        assertFalse(CargoGroup.canLink(cell(0, 0), Side.EAST, links));
    }

    @Test
    void linkingTwoRowsClosesEverySeamBetweenThem() {
        TestLinks links = twoRowsOfThree();

        assertTrue(CargoGroup.seamsToLink(cell(1, 0), Side.SOUTH, links).containsAll(rowSeams()));
        // the same from the other row
        assertTrue(CargoGroup.seamsToLink(cell(1, 1), Side.NORTH, links).containsAll(rowSeams()));
    }

    @Test
    void linkingLeavesLoosePalletsAlone() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(2, 0).pallet(0, 1);

        assertEquals(Set.of(new Seam(cell(0, 0), Side.EAST)), CargoGroup.seamsToLink(cell(0, 0), Side.EAST, links));
    }

    @Test
    void linkingAnOpenSeamWithinAGroupClosesTheOthersToo() {
        TestLinks links = twoRowsOfThree().link(0, 0, Side.SOUTH);

        assertTrue(CargoGroup.seamsToLink(cell(1, 0), Side.SOUTH, links).containsAll(rowSeams()));
    }

    @Test
    void unlinkingSplitsTheGroupAlongTheWholeLine() {
        TestLinks links = twoRowsOfThree().link(0, 0, Side.SOUTH).link(1, 0, Side.SOUTH).link(2, 0, Side.SOUTH);

        assertEquals(rowSeams(), CargoGroup.seamsToUnlink(cell(1, 0), Side.SOUTH, links));
        assertEquals(Set.of(new Seam(cell(1, 0), Side.WEST), new Seam(cell(1, 1), Side.WEST)),
            CargoGroup.seamsToUnlink(cell(1, 1), Side.WEST, links));
    }

    @Test
    void aWholeLayerHasEverySeamOnce() {
        assertEquals(12, CargoGroup.seamsWithin(new CargoGroup(0, 0, 3, 3).cells()).size());
        assertEquals(Set.of(new Seam(cell(5, 7), Side.EAST)), CargoGroup.seamsWithin(new CargoGroup(5, 7, 2, 1).cells()));
    }

    @Test
    void aLayerIsSeparateUntilItLinksOutsideTheGroupBelow() {
        CargoGroup below = new CargoGroup(0, 0, 2, 1);
        TestLinks layer = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(2, 0).link(0, 0, Side.EAST);

        assertTrue(below.separate(layer));
        assertFalse(below.separate(layer.link(1, 0, Side.EAST)));
    }

    // x 0 to 2, at z 0 and z 1, not linked to each other
    private static TestLinks twoRowsOfThree() {
        TestLinks links = new TestLinks().pallet(0, 0).pallet(1, 0).pallet(2, 0).pallet(0, 1).pallet(1, 1).pallet(2, 1);

        return links.link(0, 0, Side.EAST).link(1, 0, Side.EAST).link(0, 1, Side.EAST).link(1, 1, Side.EAST);
    }

    // the three between those two rows
    private static Set<Seam> rowSeams() {
        return Set.of(new Seam(cell(0, 0), Side.SOUTH), new Seam(cell(1, 0), Side.SOUTH), new Seam(cell(2, 0), Side.SOUTH));
    }

    private static Cell cell(int x, int z) {
        return new Cell(x, z);
    }

    // pallets and their own link flags, by cell
    private static final class TestLinks implements CargoGroup.Links {
        private final Map<Cell, Set<Side>> flags = new HashMap<>();

        TestLinks pallet(int x, int z) {
            flags.put(cell(x, z), EnumSet.noneOf(Side.class));

            return this;
        }

        TestLinks flag(int x, int z, Side side) {
            flags.get(cell(x, z)).add(side);

            return this;
        }

        TestLinks link(int x, int z, Side side) {
            Cell other = cell(x, z).step(side);

            flag(x, z, side);
            flags.get(other).add(side.opposite());

            return this;
        }

        @Override
        public boolean isPallet(Cell cell) {
            return flags.containsKey(cell);
        }

        @Override
        public boolean linked(Cell cell, Side side) {
            return flags.containsKey(cell) && flags.get(cell).contains(side);
        }
    }
}
