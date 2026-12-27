package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** A Fluid Tank that has become one whole with the machine below it. Without that machine it is a Fluid Tank again. */
public class MachineTankBlock extends Block
    implements IBE<MachineTankBlockEntity>, IWrenchable, IProxyHoveringInformation {
    // by then a new Fluid Tank has joined the tanks around it
    private static final int TICKS_TO_CHANGE = 2;
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 12, 15), box(0, 12, 0, 16, 14, 16),
        box(2, 14, 2, 14, 16, 14));

    final TagKey<Fluid> fluid;
    private final Supplier<? extends Block> machine;
    private final Supplier<BlockEntityType<MachineTankBlockEntity>> blockEntityType;

    public MachineTankBlock(Properties properties, TagKey<Fluid> fluid, Supplier<? extends Block> machine,
                            Supplier<BlockEntityType<MachineTankBlockEntity>> blockEntityType) {
        super(properties);

        this.fluid = fluid;
        this.machine = machine;
        this.blockEntityType = blockEntityType;
    }

    /** Has the block look, in a moment, whether it still fits the block above or below it. */
    public static void checkSoon(LevelAccessor level, BlockPos position, Block block) {
        level.scheduleTick(position, block, TICKS_TO_CHANGE);
    }

    /**
     * The tank above a machine: its own, or a Fluid Tank that is too big to become one whole with it; null without a
     * tank.
     */
    public static IFluidHandler above(Level level, BlockPos machine) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, machine.above(), Direction.DOWN);
    }

    /** Whether the tank above a machine holds this much of the fluid. */
    public static boolean holdsAbove(Level level, BlockPos machine, TagKey<Fluid> fluid, int amount) {
        IFluidHandler tank = above(level, machine);

        if (tank == null) {
            return false;
        }

        FluidStack held = tank.drain(amount, FluidAction.SIMULATE);

        return held.is(fluid) && held.getAmount() >= amount;
    }

    /** Has a contraption take the machine and its tank along together. */
    public void moveWithMachine() {
        BlockMovementChecks.registerAttachedCheck((state, level, position, side) ->
            state.is(machine.get()) && side == Direction.UP && level.getBlockState(position.above()).is(this)
                || state.is(this) && side == Direction.DOWN ? CheckResult.SUCCESS : CheckResult.PASS);
    }

    /** Turns a single Fluid Tank above the machine into this tank, fluid included. */
    public void merge(ServerLevel level, BlockPos position) {
        if (!level.getBlockState(position).is(AllBlocks.FLUID_TANK.get())
            || !(level.getBlockEntity(position) instanceof FluidTankBlockEntity fluidTank)
            || !fluidTank.isController() || fluidTank.getTotalTankSize() > 1) {
            return;
        }

        FluidStack held = fluidTank.getTankInventory().getFluid().copy();

        if (!held.isEmpty() && !held.is(fluid)) {
            return;
        }

        level.setBlockAndUpdate(position, defaultBlockState());

        if (level.getBlockEntity(position) instanceof MachineTankBlockEntity tank) {
            tank.tank().getPrimaryHandler().setFluid(held);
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
        if (level.getBlockState(position.below()).is(machine.get())
            || !(level.getBlockEntity(position) instanceof MachineTankBlockEntity tank)) {
            return;
        }

        FluidStack held = tank.tank().getPrimaryHandler().getFluid().copy();

        level.setBlockAndUpdate(position, AllBlocks.FLUID_TANK.getDefaultState());

        if (level.getBlockEntity(position) instanceof FluidTankBlockEntity fluidTank) {
            fluidTank.getTankInventory().setFluid(held);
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
    public Class<MachineTankBlockEntity> getBlockEntityClass() {
        return MachineTankBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends MachineTankBlockEntity> getBlockEntityType() {
        return blockEntityType.get();
    }
}
