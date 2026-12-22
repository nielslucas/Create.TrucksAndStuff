package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A slab-high piece of truck chassis in the top half of the block: two frame rails with a cross member, as wide as
 * the block, placed between the truck bogeys. The rails run along the axis the player looks, so they line up with the direction of travel. Its
 * top is the block's top, so blocks built on the frame sit flush on it, and the tyres and fenders show below it. The
 * wrench switches a drive shaft on and off, for a truck that drives more than one axle (4x4). The shaft runs just
 * under the rails, at the height of the bogey's own drive shafts, so it runs straight into the top of the
 * differentials. It is drawn by {@link TruckFrameRenderer}, not the block model, so that it can spin on a moving truck.
 * The rails end at the block's edge: a truck bogey in the frame's row has Create's bogey top in its top half, and the
 * rails butt into its side.
 */
public class TruckFrameBlock extends Block implements IWrenchable, EntityBlock {
    public static final MapCodec<TruckFrameBlock> CODEC = simpleCodec(TruckFrameBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty DRIVE_SHAFT = BooleanProperty.create("drive_shaft");

    // the rails and the cross member in the top half: light reaches the drive shaft and the blocks around it
    private static final VoxelShape FRAME_Z = Shapes.or(
        box(0, 8, 0, 3, 16, 16),
        box(13, 8, 0, 16, 16, 16),
        box(3, 9, 6, 13, 15, 10));
    private static final VoxelShape FRAME_X = Shapes.or(
        box(0, 8, 0, 16, 16, 3),
        box(0, 8, 13, 16, 16, 16),
        box(6, 9, 3, 10, 15, 13));

    public TruckFrameBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(DRIVE_SHAFT, false));
    }

    @Override
    protected MapCodec<TruckFrameBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, DRIVE_SHAFT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new TruckFrameBlockEntity(position, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        // no drive shaft: a thin spinning part, drawn by the renderer
        return state.getValue(AXIS) == Direction.Axis.X ? FRAME_X : FRAME_Z;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, state.cycle(DRIVE_SHAFT), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(AXIS, rotation.rotate(AxisEnds.modelNorth(state.getValue(AXIS))).getAxis());
    }
}
