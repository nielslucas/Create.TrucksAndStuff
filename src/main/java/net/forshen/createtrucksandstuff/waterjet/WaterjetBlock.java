package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs above a belt or Depot, one block of air in between, and cuts steel with water. A cogwheel beside it drives it,
 * like Create's Mechanical Mixer. The filter is on its front and back. Its tank is the block above it, a
 * {@link WaterjetTankBlock}: the two are placed and broken together.
 */
public class WaterjetBlock extends HorizontalKineticBlock implements IBE<WaterjetBlockEntity>, ICogWheel {
    public WaterjetBlock(Properties properties) {
        super(properties);
    }

    /** Whether this is the front or the back. */
    static boolean isFilterSide(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos tank = context.getClickedPos().above();
        boolean hasRoom = !level.isOutsideBuildHeight(tank) && level.getBlockState(tank).canBeReplaced(context);

        return hasRoom ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, position, state, placer, stack);
        level.setBlockAndUpdate(position.above(), Waterjets.WATERJET_TANK.get().defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        // a contraption asks this before it sets the halves down, one by one: then nothing may be missing yet
        boolean isPlaced = level.getBlockState(position).is(this);

        if (isPlaced && side == Direction.UP && !neighbour.is(Waterjets.WATERJET_TANK)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, side, neighbour, level, position, neighbourPosition);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos position, BlockState state, Direction face) {
        return false;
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
