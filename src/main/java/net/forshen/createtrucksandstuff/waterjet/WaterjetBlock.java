package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs above a belt or Depot, one block of air in between, and cuts steel with water. A cogwheel beside it drives it,
 * like Create's Mechanical Mixer. Its tank sticks half a block out of the top, where the water goes in. The filter is on
 * its front and back.
 */
public class WaterjetBlock extends HorizontalKineticBlock implements IBE<WaterjetBlockEntity>, ICogWheel {
    private static final VoxelShape TANK = Block.box(1, 16, 1, 15, 24, 15);
    private static final VoxelShape SHAPE_FOR_PLAYERS = Shapes.or(AllShapes.CASING_14PX.get(Direction.DOWN), TANK);
    private static final VoxelShape SHAPE = Shapes.or(AllShapes.MECHANICAL_PROCESSOR_SHAPE, TANK);

    public WaterjetBlock(Properties properties) {
        super(properties);
    }

    /** Whether this is the front or the back. */
    static boolean isFilterSide(BlockState state, Direction side) {
        return side.getAxis() == state.getValue(HORIZONTAL_FACING).getAxis();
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

        return isPlayer ? SHAPE_FOR_PLAYERS : SHAPE;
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
