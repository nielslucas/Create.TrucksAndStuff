package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.forshen.createtrucksandstuff.part.WrenchTurn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ribbed fuel tank hanging on the side of the truck chassis, placed beside the truck frame. Decoration only: it holds
 * no fuel. Like the fender it joins its neighbours: tanks in a row along their axis make one long tank, with an end cap
 * on each side that has no tank next to it. The wrench switches a cover plate on top on and off: the Truck Fender's
 * plate, so it closes the gap up to the body and lines up with the fenders beside it.
 */
public class TruckFuelTankBlock extends JoinedRowBlock implements IWrenchable {
    public static final MapCodec<TruckFuelTankBlock> CODEC = simpleCodec(TruckFuelTankBlock::new);
    public static final BooleanProperty PANEL = BooleanProperty.create("panel");

    // under the frame rails, the caps reach the block's ends
    private static final VoxelShape TANK_Z = box(2, 2, 0, 14, 14, 16);
    private static final VoxelShape TANK_X = box(0, 2, 2, 16, 14, 14);
    // the cover plate: the Truck Fender's plate
    private static final VoxelShape PANEL_Z = box(1, 14, 0, 15, 16, 16);
    private static final VoxelShape PANEL_X = box(0, 14, 1, 16, 16, 15);

    public TruckFuelTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PANEL, false));
    }

    @Override
    protected MapCodec<TruckFuelTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PANEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean axisX = state.getValue(AXIS) == Direction.Axis.X;
        VoxelShape tank = axisX ? TANK_X : TANK_Z;

        if (!state.getValue(PANEL)) {
            return tank;
        }

        return Shapes.or(tank, axisX ? PANEL_X : PANEL_Z);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return WrenchTurn.apply(context, state.cycle(PANEL));
    }
}
