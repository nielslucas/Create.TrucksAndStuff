package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidStack;

/** A Fluid Tank that has become one whole with the Waterjet below it. Without a Waterjet it is a Fluid Tank again. */
public class WaterjetTankBlock extends Block
    implements IBE<WaterjetTankBlockEntity>, IWrenchable, IProxyHoveringInformation {
    // by then a new Fluid Tank has joined the tanks around it
    private static final int TICKS_TO_CHANGE = 2;
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 12, 15), box(0, 12, 0, 16, 14, 16),
        box(2, 14, 2, 14, 16, 14));

    public WaterjetTankBlock(Properties properties) {
        super(properties);
    }

    /** Has the block look, in a moment, whether it still fits the block above or below it. */
    static void checkSoon(LevelAccessor level, BlockPos position, Block block) {
        level.scheduleTick(position, block, TICKS_TO_CHANGE);
    }

    /** Turns a single Fluid Tank into the tank of the Waterjet below it, water included. */
    static void merge(ServerLevel level, BlockPos position) {
        if (!level.getBlockState(position).is(AllBlocks.FLUID_TANK.get())
            || !(level.getBlockEntity(position) instanceof FluidTankBlockEntity fluidTank)
            || !fluidTank.isController() || fluidTank.getTotalTankSize() > 1) {
            return;
        }

        FluidStack fluid = fluidTank.getTankInventory().getFluid().copy();

        if (!fluid.isEmpty() && !fluid.is(FluidTags.WATER)) {
            return;
        }

        level.setBlockAndUpdate(position, Waterjets.WATERJET_TANK.get().defaultBlockState());

        if (level.getBlockEntity(position) instanceof WaterjetTankBlockEntity tank) {
            tank.tank().getPrimaryHandler().setFluid(fluid);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        if (side == Direction.DOWN) {
            checkSoon(level, position, this);
        }

        return super.updateShape(state, side, neighbour, level, position, neighbourPosition);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        if (level.getBlockState(position.below()).is(Waterjets.WATERJET)
            || !(level.getBlockEntity(position) instanceof WaterjetTankBlockEntity tank)) {
            return;
        }

        FluidStack water = tank.tank().getPrimaryHandler().getFluid().copy();

        level.setBlockAndUpdate(position, AllBlocks.FLUID_TANK.getDefaultState());

        if (level.getBlockEntity(position) instanceof FluidTankBlockEntity fluidTank) {
            fluidTank.getTankInventory().setFluid(water);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean isMoving) {
        IBE.onRemove(state, level, position, newState);
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos position, BlockState state) {
        return position.below();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos position,
                                       Player player) {
        return AllBlocks.FLUID_TANK.asStack();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos position) {
        return ComparatorUtil.levelOfSmartFluidTank(level, position);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<WaterjetTankBlockEntity> getBlockEntityClass() {
        return WaterjetTankBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WaterjetTankBlockEntity> getBlockEntityType() {
        return Waterjets.WATERJET_TANK_ENTITY.get();
    }
}
