package net.forshen.createtrucksandstuff.depot;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.jetbrains.annotations.Nullable;

/**
 * The beams in one half (lower or upper) of a block: none, one against a side, or two that fill the half. One beam may
 * take a corner shape where two rows meet: outer is the cube where both rows overlap, inner is both rows together.
 */
public enum BeamLayer implements StringRepresentable {
    NONE(0),
    FULL(BeamCells.FULL),
    NORTH(Direction.NORTH, StairsShape.STRAIGHT),
    NORTH_INNER_LEFT(Direction.NORTH, StairsShape.INNER_LEFT),
    NORTH_INNER_RIGHT(Direction.NORTH, StairsShape.INNER_RIGHT),
    NORTH_OUTER_LEFT(Direction.NORTH, StairsShape.OUTER_LEFT),
    NORTH_OUTER_RIGHT(Direction.NORTH, StairsShape.OUTER_RIGHT),
    EAST(Direction.EAST, StairsShape.STRAIGHT),
    EAST_INNER_LEFT(Direction.EAST, StairsShape.INNER_LEFT),
    EAST_INNER_RIGHT(Direction.EAST, StairsShape.INNER_RIGHT),
    EAST_OUTER_LEFT(Direction.EAST, StairsShape.OUTER_LEFT),
    EAST_OUTER_RIGHT(Direction.EAST, StairsShape.OUTER_RIGHT),
    SOUTH(Direction.SOUTH, StairsShape.STRAIGHT),
    SOUTH_INNER_LEFT(Direction.SOUTH, StairsShape.INNER_LEFT),
    SOUTH_INNER_RIGHT(Direction.SOUTH, StairsShape.INNER_RIGHT),
    SOUTH_OUTER_LEFT(Direction.SOUTH, StairsShape.OUTER_LEFT),
    SOUTH_OUTER_RIGHT(Direction.SOUTH, StairsShape.OUTER_RIGHT),
    WEST(Direction.WEST, StairsShape.STRAIGHT),
    WEST_INNER_LEFT(Direction.WEST, StairsShape.INNER_LEFT),
    WEST_INNER_RIGHT(Direction.WEST, StairsShape.INNER_RIGHT),
    WEST_OUTER_LEFT(Direction.WEST, StairsShape.OUTER_LEFT),
    WEST_OUTER_RIGHT(Direction.WEST, StairsShape.OUTER_RIGHT);

    /** The side a single beam lies against; null for none or two. */
    @Nullable
    public final Direction side;
    public final StairsShape shape;
    /** The filled eighths of this half, see {@link BeamCells}. */
    final int cells;

    BeamLayer(int cells) {
        this.side = null;
        this.shape = StairsShape.STRAIGHT;
        this.cells = cells;
    }

    BeamLayer(Direction side, StairsShape shape) {
        this.side = side;
        this.shape = shape;
        this.cells = switch (shape) {
            case STRAIGHT -> cellsAt(side);
            case INNER_LEFT -> cellsAt(side) | cellsAt(side.getCounterClockWise());
            case INNER_RIGHT -> cellsAt(side) | cellsAt(side.getClockWise());
            case OUTER_LEFT -> cellsAt(side) & cellsAt(side.getCounterClockWise());
            case OUTER_RIGHT -> cellsAt(side) & cellsAt(side.getClockWise());
        };
    }

    static BeamLayer of(Direction side, StairsShape shape) {
        for (BeamLayer layer : values()) {
            if (layer.side == side && layer.shape == shape) {
                return layer;
            }
        }

        throw new IllegalArgumentException("No beam lies against " + side);
    }

    /** One beam, straight or in a corner. */
    boolean isSingle() {
        return side != null;
    }

    int beams() {
        return switch (this) {
            case NONE -> 0;
            case FULL -> 2;
            default -> 1;
        };
    }

    private static int cellsAt(Direction side) {
        return switch (side) {
            case NORTH -> BeamCells.NORTH;
            case EAST -> BeamCells.EAST;
            case SOUTH -> BeamCells.SOUTH;
            default -> BeamCells.WEST;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
