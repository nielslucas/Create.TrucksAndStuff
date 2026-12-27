package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs above a belt or Depot, one block of air in between, and cuts steel with water. The shaft runs along its facing;
 * the filter and the pipes go on the other two sides.
 */
public class WaterjetBlock extends HorizontalKineticBlock implements IBE<WaterjetBlockEntity> {
    public WaterjetBlock(Properties properties) {
        super(properties);
    }

    /** Whether this is one of the two sides without a shaft. */
    static boolean isOpenSide(BlockState state, Direction side) {
        return side.getAxis().isHorizontal() && side.getAxis() != state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaftBeside = getPreferredHorizontalFacing(context);

        return shaftBeside == null ? super.getStateForPlacement(context)
            : defaultBlockState().setValue(HORIZONTAL_FACING, shaftBeside);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos position, BlockState state, Direction face) {
        return face.getAxis() == getRotationAxis(state);
    }

    // items may stick into the open bottom, like under Create's Mechanical Press
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean isPlayer = context instanceof EntityCollisionContext entityContext
            && entityContext.getEntity() instanceof Player;

        return isPlayer ? AllShapes.CASING_14PX.get(Direction.DOWN) : AllShapes.MECHANICAL_PROCESSOR_SHAPE;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos position) {
        return ComparatorUtil.levelOfSmartFluidTank(level, position);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<WaterjetBlockEntity> getBlockEntityClass() {
        return WaterjetBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WaterjetBlockEntity> getBlockEntityType() {
        return Waterjets.WATERJET_ENTITY.get();
    }
}
