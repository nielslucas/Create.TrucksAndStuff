package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import java.util.function.Supplier;
import net.forshen.createtrucksandstuff.frame.TruckGrilleBlock;
import net.forshen.createtrucksandstuff.frame.TruckGrilleFullBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Joins Truck Casing faces into one panel, also across the Truck Grille Block, whose sides, top, bottom and back are
 * Truck Casing too. Only the grille's front is no casing, so a face in that plane does not join it. A Truck Body Panel
 * joins on its outward face, the one on the block's edge: its inward face and edges use a plain steel sprite, which
 * Create leaves as it is. Light and Industrial parts are two kinds: each joins only faces of its own kind.
 */
public class TruckCasingCTBehaviour extends SimpleCTBehaviour {
    private final Supplier<? extends Block> casing;
    private final Supplier<? extends Block> bodyPanel;
    private final Supplier<? extends Block> grilleBlock;

    /** The casing, body panel and grille block of this kind; a kind without a body panel or grille block yet gives null. */
    public TruckCasingCTBehaviour(CTSpriteShiftEntry shift, Supplier<? extends Block> casing,
                                  Supplier<? extends Block> bodyPanel, Supplier<? extends Block> grilleBlock) {
        super(shift);
        this.casing = casing;
        this.bodyPanel = bodyPanel;
        this.grilleBlock = grilleBlock;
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

    private boolean hasCasingFace(BlockState state, Direction face) {
        if (is(state, casing)) {
            return true;
        }

        if (is(state, bodyPanel)) {
            return MultifaceBlock.hasFace(state, face);
        }

        return is(state, grilleBlock) && state.getValue(TruckGrilleBlock.FACING) != face;
    }

    private static boolean is(BlockState state, Supplier<? extends Block> block) {
        return block != null && state.is(block.get());
    }
}
