package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.processing.basin.BasinBlock;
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
 * Hangs above a Welding Table, one block of air in between, and welds the parts on it with lava. A cogwheel beside it
 * drives it, like Create's Mechanical Mixer. It takes its lava from the tank above it; a single Fluid Tank becomes one
 * whole with it, see {@link MachineTankBlock}.
 */
public class WelderBlock extends KineticBlock implements IBE<WelderBlockEntity>, ICogWheel {
    public WelderBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        return !BasinBlock.isBasin(level, position.below());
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
        Welders.WELDER_TANK.get().merge(level, position.above());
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
    public Class<WelderBlockEntity> getBlockEntityClass() {
        return WelderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WelderBlockEntity> getBlockEntityType() {
        return Welders.WELDER_ENTITY.get();
    }
}
