package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** The upper half of the Waterjet. It only passes on: the machine below holds the water and drops the item. */
public class WaterjetTankBlock extends Block
    implements EntityBlock, IWrenchable, IProxyHoveringInformation {
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 12, 15), box(0, 12, 0, 16, 14, 16),
        box(2, 14, 2, 14, 16, 14));

    public WaterjetTankBlock(Properties properties) {
        super(properties);
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Waterjets.WATERJET_TANK_ENTITY.get(),
            WaterjetTankBlock::tankFrom);
    }

    private static IFluidHandler tankFrom(WaterjetTankBlockEntity tank, Direction side) {
        if (side == Direction.DOWN) {
            return null;
        }

        return tank.getLevel().getBlockEntity(tank.getBlockPos().below()) instanceof WaterjetBlockEntity waterjet
            ? waterjet.tank().getCapability() : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        // a contraption asks this before it sets the halves down, one by one: then nothing may be missing yet
        boolean isPlaced = level.getBlockState(position).is(this);

        if (isPlaced && side == Direction.DOWN && !neighbour.is(Waterjets.WATERJET)) {
            return Blocks.AIR.defaultBlockState();
        }

        return super.updateShape(state, side, neighbour, level, position, neighbourPosition);
    }

    // without this the machine below drops itself, also for a player in creative mode
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos position, BlockState state, Player player) {
        BlockPos machine = position.below();

        if (!level.isClientSide && player.isCreative() && level.getBlockState(machine).is(Waterjets.WATERJET)) {
            level.setBlock(machine, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
        }

        return super.playerWillDestroy(level, position, state, player);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new WaterjetTankBlockEntity(position, state);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        UseOnContext machine = onMachine(context);

        return Waterjets.WATERJET.get().onWrenched(stateAt(machine), machine);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        UseOnContext machine = onMachine(context);

        return Waterjets.WATERJET.get().onSneakWrenched(stateAt(machine), machine);
    }

    @Override
    public BlockPos getInformationSource(Level level, BlockPos position, BlockState state) {
        return position.below();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos position,
                                       Player player) {
        return Waterjets.WATERJET_ITEM.toStack();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    private static BlockState stateAt(UseOnContext context) {
        return context.getLevel().getBlockState(context.getClickedPos());
    }

    private static UseOnContext onMachine(UseOnContext context) {
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
            context.getClickedPos().below(), context.isInside());

        return new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
            hit);
    }
}
