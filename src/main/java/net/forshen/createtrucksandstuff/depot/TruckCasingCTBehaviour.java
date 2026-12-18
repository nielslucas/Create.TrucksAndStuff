package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.frame.TruckGrilleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Joins Truck Casing faces into one panel, also across the Truck Grille Block, whose sides, top, bottom and back are
 * Truck Casing too. Only the grille's front is no casing, so a face in that plane does not join it. A Truck Body Panel
 * joins on its outward face, the one on the block's edge: its inward face and edges use a plain steel sprite, which
 * Create leaves as it is.
 */
public class TruckCasingCTBehaviour extends SimpleCTBehaviour {
    public TruckCasingCTBehaviour(CTSpriteShiftEntry shift) {
        super(shift);
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
        BlockPos otherPos, Direction face) {
        return hasCasingFace(other, face) && !isBeingBlocked(state, reader, pos, otherPos, face);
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
        if (face.getAxis() != Direction.Axis.Y || !state.is(TruckFrames.TRUCK_GRILLE_BLOCK.get())) {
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

    private static boolean hasCasingFace(BlockState state, Direction face) {
        if (state.is(TruckDepots.TRUCK_CASING.get())) {
            return true;
        }

        if (state.is(TruckDepots.TRUCK_BODY_PANEL.get())) {
            return MultifaceBlock.hasFace(state, face);
        }

        return state.is(TruckFrames.TRUCK_GRILLE_BLOCK.get()) && state.getValue(TruckGrilleBlock.FACING) != face;
    }
}
