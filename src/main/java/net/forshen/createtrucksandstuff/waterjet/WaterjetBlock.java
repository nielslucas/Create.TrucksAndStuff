package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import net.forshen.createtrucksandstuff.machine.MachineTankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hangs above a belt or Depot, one block of air in between, and cuts steel with water. A cogwheel beside it drives it,
 * like Create's Mechanical Mixer. The filter is on its front and back. It takes its water from the
 * tank above it; a single Fluid Tank becomes one whole with it, see {@link MachineTankBlock}.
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
    public void onPlace(BlockState state, Level level, BlockPos position, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, position, oldState, isMoving);
        MachineTankBlock.checkSoon(level, position, this);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        if (side == Direction.UP) {
            MachineTankBlock.checkSoon(level, position, this);
        }

        return super.updateShape(state, side, neighbour, level, position, neighbourPosition);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        Waterjets.WATERJET_TANK.get().merge(level, position.above());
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
