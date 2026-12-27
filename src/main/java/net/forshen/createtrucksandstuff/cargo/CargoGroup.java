package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * A group of Cargo Pallets that draws its load as one stack: a full rectangle of at most 3×3, found by following the
 * links both pallets set toward each other. A pallet whose linked pallets don't form such a rectangle (an L after a
 * corner was unlinked, or a group only partly assembled onto a contraption) is a group of its own.
 */
public record CargoGroup(int minX, int minZ, int width, int depth) {
    public static final int MAX_SIZE = 3;

    public enum Side {
        NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);

        public final int offsetX;
        public final int offsetZ;

        Side(int offsetX, int offsetZ) {
            this.offsetX = offsetX;
            this.offsetZ = offsetZ;
        }

        public Side opposite() {
            return values()[(ordinal() + 2) % 4];
        }
    }

    public record Cell(int x, int z) {
        public Cell step(Side side) {
            return new Cell(x + side.offsetX, z + side.offsetZ);
        }
    }

    /** The edge between the pallet at {@code cell} and its neighbour on {@code side}. */
    public record Seam(Cell cell, Side side) {
    }

    /** Where the pallets are and which sides each one flags as linked. */
    public interface Links {
        boolean isPallet(Cell cell);

        boolean linked(Cell cell, Side side);
    }

    public List<Cell> cells() {
        List<Cell> cells = new ArrayList<>();

        for (int z = minZ; z < minZ + depth; z++) {
            for (int x = minX; x < minX + width; x++) {
                cells.add(new Cell(x, z));
            }
        }

        return cells;
    }

    public boolean isOrigin(Cell cell) {
        return cell.x == minX && cell.z == minZ;
    }

    public int pallets() {
        return width * depth;
    }

    public static CargoGroup of(Cell cell, Links links) {
        CargoGroup rectangle = rectangle(component(cell, links));

        return rectangle != null ? rectangle : new CargoGroup(cell.x, cell.z, 1, 1);
    }

    /**
     * Whether linking the pallet at {@code cell} to the one on {@code side} keeps its linked pallets within 3×3. They
     * need not fill it yet: an L on the way to a full rectangle shows its pallets one by one until it is complete.
     */
    public static boolean canLink(Cell cell, Side side, Links links) {
        Cell other = cell.step(side);

        if (!links.isPallet(cell) || !links.isPallet(other)) {
            return false;
        }

        Links withLink = new Links() {
            @Override
            public boolean isPallet(Cell candidate) {
                return links.isPallet(candidate);
            }

            @Override
            public boolean linked(Cell candidate, Side candidateSide) {
                boolean newLink = candidate.equals(cell) && candidateSide == side
                    || candidate.equals(other) && candidateSide == side.opposite();

                return newLink || links.linked(candidate, candidateSide);
            }
        };

        return fitsMaxSize(component(cell, withLink));
    }

    /**
     * Every seam to link when the pallet at {@code cell} joins the one on {@code side}: all those within the two groups
     * together, so two rows close along their whole length. Only for a link {@link #canLink} allows.
     */
    public static Set<Seam> seamsToLink(Cell cell, Side side, Links links) {
        Set<Cell> joined = new HashSet<>(component(cell, links));

        joined.addAll(component(cell.step(side), links));

        return seamsWithin(joined);
    }

    /** Every seam between two of {@code cells}. */
    public static Set<Seam> seamsWithin(Collection<Cell> cells) {
        Set<Seam> seams = new HashSet<>();

        for (Cell cell : cells) {
            for (Side side : List.of(Side.EAST, Side.SOUTH)) {
                if (cells.contains(cell.step(side))) {
                    seams.add(new Seam(cell, side));
                }
            }
        }

        return seams;
    }

    /** Whether none of the pallets on this group's cells is linked to one outside them, by the links of another layer. */
    public boolean separate(Links links) {
        List<Cell> cells = cells();

        for (Cell cell : cells) {
            for (Side side : Side.values()) {
                if (!cells.contains(cell.step(side)) && mutual(cell, side, links)) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Every seam to unlink when the pallet at {@code cell} lets go of the one on {@code side}: the straight line through
     * the whole group, so a rectangle falls apart into two rectangles.
     */
    public static Set<Seam> seamsToUnlink(Cell cell, Side side, Links links) {
        Set<Cell> group = component(cell, links);
        Set<Seam> seams = new HashSet<>();

        for (Cell member : group) {
            boolean onLine = side.offsetX != 0 ? member.x == cell.x : member.z == cell.z;

            if (onLine && group.contains(member.step(side))) {
                seams.add(new Seam(member, side));
            }
        }

        return seams;
    }

    private static boolean fitsMaxSize(Set<Cell> cells) {
        int width = cells.stream().mapToInt(Cell::x).max().orElseThrow() - cells.stream().mapToInt(Cell::x).min().orElseThrow() + 1;
        int depth = cells.stream().mapToInt(Cell::z).max().orElseThrow() - cells.stream().mapToInt(Cell::z).min().orElseThrow() + 1;

        return width <= MAX_SIZE && depth <= MAX_SIZE;
    }

    // the pallets reachable over mutual links; stops once it is too big for any group
    private static Set<Cell> component(Cell start, Links links) {
        Set<Cell> found = new HashSet<>();
        Deque<Cell> open = new ArrayDeque<>();

        found.add(start);
        open.add(start);

        while (!open.isEmpty() && found.size() <= MAX_SIZE * MAX_SIZE) {
            Cell cell = open.poll();

            for (Side side : Side.values()) {
                Cell neighbour = cell.step(side);

                if (found.contains(neighbour) || !mutual(cell, side, links)) {
                    continue;
                }

                found.add(neighbour);
                open.add(neighbour);
            }
        }

        return found;
    }

    private static boolean mutual(Cell cell, Side side, Links links) {
        Cell neighbour = cell.step(side);

        return links.isPallet(neighbour) && links.linked(cell, side) && links.linked(neighbour, side.opposite());
    }

    // the group these cells fill completely, or null when they are no rectangle of at most 3×3
    @Nullable
    private static CargoGroup rectangle(Set<Cell> cells) {
        int minX = cells.stream().mapToInt(Cell::x).min().orElseThrow();
        int maxX = cells.stream().mapToInt(Cell::x).max().orElseThrow();
        int minZ = cells.stream().mapToInt(Cell::z).min().orElseThrow();
        int maxZ = cells.stream().mapToInt(Cell::z).max().orElseThrow();
        int width = maxX - minX + 1;
        int depth = maxZ - minZ + 1;

        if (width > MAX_SIZE || depth > MAX_SIZE || cells.size() != width * depth) {
            return null;
        }

        return new CargoGroup(minX, minZ, width, depth);
    }
}
