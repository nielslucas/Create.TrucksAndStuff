package net.forshen.createtrucksandstuff.exhaust;

import net.forshen.createtrucksandstuff.part.WrenchTurn;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** The side the cut end of an exhaust opens to, apart from the side its clamps hold on to. The wrench turns it. */
final class ExhaustOpening {
    static final DirectionProperty OPENING =
        DirectionProperty.create("opening", BlockStateProperties.HORIZONTAL_FACING.getPossibleValues());

    private ExhaustOpening() {
    }

    /** Opens away from the cab, as a new tip does. */
    static BlockState awayFromCab(BlockState state) {
        return state.setValue(OPENING, state.getValue(TruckExhaustPipeBlock.FACING).getOpposite());
    }

    static InteractionResult turn(BlockState state, UseOnContext context) {
        return WrenchTurn.apply(context, state.setValue(OPENING, state.getValue(OPENING).getClockWise()));
    }

    static BlockState rotate(BlockState state, Rotation rotation) {
        Direction opening = state.getValue(OPENING);

        return state.setValue(OPENING, rotation.rotate(opening));
    }

    static BlockState mirror(BlockState state, Mirror mirror) {
        Direction opening = state.getValue(OPENING);

        return state.setValue(OPENING, mirror.mirror(opening));
    }
}
