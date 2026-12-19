package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import java.util.List;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.frame.TruckGrilleBlock;
import net.forshen.createtrucksandstuff.frame.TruckGrilleFullBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Joins Truck Casing faces into one panel, also across the Truck Grille Block, whose sides, top, bottom and back are
 * Truck Casing too. Only the grille's front is no casing, so a face in that plane does not join it. A Truck Body Panel
 * joins on its outward face, the one on the block's edge: its inward face and edges use a plain steel sprite, which
 * Create leaves as it is. Light and Industrial parts are two kinds: each joins only faces of its own kind.
 * <p>
 * Connected stairs join the stairs beside them in a row: the same facing and half, side by side across the facing.
 * Create gives every quad of one direction the same piece of the sheet, so the step and the lower part of a stair face
 * show the two halves of one joined casing face. On their full faces (the back, the bottom) stairs also join the casing.
 * <p>
 * Connected slabs join the slabs beside them in the same half; a double slab is a full block and joins like the casing.
 * On their full face (the bottom of a bottom slab, the top of a top slab) half slabs also join the casing.
 * A quarter (a wrenched slab) has no full face, so it joins only the quarters in a row beside it. A corner joins
 * both rows that meet in it.
 */
public class TruckCasingCTBehaviour extends SimpleCTBehaviour {
    private final Supplier<? extends Block> casing;
    private final Supplier<? extends Block> bodyPanel;
    private final Supplier<? extends Block> grilleBlock;
    private final Supplier<? extends Block> connectedStairs;
    private final Supplier<? extends Block> connectedSlab;

    /**
     * The casing, body panel, grille block, connected stairs and connected slab of this kind; a part this kind lacks
     * gives null.
     */
    public TruckCasingCTBehaviour(CTSpriteShiftEntry shift, Supplier<? extends Block> casing,
                                  Supplier<? extends Block> bodyPanel, Supplier<? extends Block> grilleBlock,
                                  Supplier<? extends Block> connectedStairs, Supplier<? extends Block> connectedSlab) {
        super(shift);
        this.casing = casing;
        this.bodyPanel = bodyPanel;
        this.grilleBlock = grilleBlock;
        this.connectedStairs = connectedStairs;
        this.connectedSlab = connectedSlab;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
        BlockPos otherPos, Direction face) {
        if (isBeingBlocked(state, reader, pos, otherPos, face)) {
            return false;
        }

        if (is(state, connectedStairs) && is(other, connectedStairs)) {
            return inOneRow(state, other, pos, otherPos);
        }

        if (is(state, connectedSlab) && is(other, connectedSlab) && !bothDouble(state, other)) {
            return inOneLayer(state, other, pos, otherPos);
        }

        return hasCasingFace(state, face) && hasCasingFace(other, face);
    }

    // a stair face can be hidden by the block in front of it while the step further in still shows: that step needs
    // the joined texture too
    @Override
    public boolean buildContextForOccludedDirections() {
        return true;
    }

    // the grille block's model is turned to its facing, and so are the textures on its top and bottom
    @Override
    protected Direction getUpDirection(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face) {
        return turnedLikeGrille(state, face, super.getUpDirection(reader, pos, state, face));
    }

    @Override
    protected Direction getRightDirection(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face) {
        return turnedLikeGrille(state, face, super.getRightDirection(reader, pos, state, face));
    }

    private static Direction turnedLikeGrille(BlockState state, Direction face, Direction direction) {
        if (face.getAxis() != Direction.Axis.Y || !(state.getBlock() instanceof TruckGrilleFullBlock)) {
            return direction;
        }

        // the model is made facing north and turned clockwise (seen from above) once per step
        int clockwiseTurns = Math.floorMod(state.getValue(TruckGrilleBlock.FACING).get2DDataValue()
            - Direction.NORTH.get2DDataValue(), 4);
        Direction turned = direction;

        for (int turn = 0; turn < clockwiseTurns; turn++) {
            turned = turned.getClockWise();
        }

        return turned;
    }

    // stairs side by side, facing the same way: one behind the other or above each other, their steps would not line up
    private static boolean inOneRow(BlockState state, BlockState other, BlockPos pos, BlockPos otherPos) {
        Direction facing = state.getValue(StairBlock.FACING);

        if (facing != other.getValue(StairBlock.FACING) || state.getValue(StairBlock.HALF) != other.getValue(StairBlock.HALF)) {
            return false;
        }

        BlockPos offset = otherPos.subtract(pos);

        return offset.getY() == 0 && facing.getAxis().choose(offset.getX(), 0, offset.getZ()) == 0;
    }

    private static boolean bothDouble(BlockState state, BlockState other) {
        return state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE && other.getValue(SlabBlock.TYPE) == SlabType.DOUBLE;
    }

    // slabs in the same half, side by side: a slab above or below another one has its border in another place. Quarters
    // join only quarters in a row along a side they both lie against; a corner lies against two sides, so it joins
    // both rows that meet in it
    private static boolean inOneLayer(BlockState state, BlockState other, BlockPos pos, BlockPos otherPos) {
        if (state.getValue(SlabBlock.TYPE) != other.getValue(SlabBlock.TYPE) || otherPos.getY() != pos.getY()) {
            return false;
        }

        List<Direction> sides = ConnectedTruckCasingSlabBlock.sides(state);
        List<Direction> otherSides = ConnectedTruckCasingSlabBlock.sides(other);

        if (sides.isEmpty() || otherSides.isEmpty()) {
            return sides.isEmpty() && otherSides.isEmpty();
        }

        BlockPos offset = otherPos.subtract(pos);

        for (Direction side : sides) {
            if (otherSides.contains(side) && side.getAxis().choose(offset.getX(), 0, offset.getZ()) == 0) {
                return true;
            }
        }

        return false;
    }

    private boolean hasCasingFace(BlockState state, Direction face) {
        if (is(state, casing)) {
            return true;
        }

        if (is(state, bodyPanel)) {
            return MultifaceBlock.hasFace(state, face);
        }

        // the shape of a stair or slab does not depend on where it stands
        if (is(state, connectedStairs) || is(state, connectedSlab)) {
            return Block.isFaceFull(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), face);
        }

        return is(state, grilleBlock) && state.getValue(TruckGrilleBlock.FACING) != face;
    }

    private static boolean is(BlockState state, Supplier<? extends Block> block) {
        return block != null && state.is(block.get());
    }
}
