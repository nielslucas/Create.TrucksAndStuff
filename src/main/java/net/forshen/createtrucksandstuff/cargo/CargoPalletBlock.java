package net.forshen.createtrucksandstuff.cargo;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Side;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A flat wooden pallet that holds 27 Create packages. A package in hand goes onto it, an empty hand takes the last one
 * off. The crates its group shows are drawn by its block entity renderer, so only the pallet itself has a shape. On a
 * deck in the bottom half of its block the pallet goes into the deck instead. On a truck or train a pallet in a tower of
 * stacked pallets is {@link #STACKED}: it has no model, its crates stand right on the load below.
 */
public class CargoPalletBlock extends Block implements EntityBlock, IWrenchable, CargoPalletHolder {
    public static final MapCodec<CargoPalletBlock> CODEC = simpleCodec(CargoPalletBlock::new);
    /** Set only while it rides in a tower, see {@code ContraptionPalletTowerMixin}; never in the world. */
    public static final BooleanProperty STACKED = BooleanProperty.create("stacked");
    private static final int PALLET_TOP = 2;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, PALLET_TOP, 16);

    public CargoPalletBlock(Properties properties) {
        super(properties);
        registerDefaultState(CargoPalletLogic.unlinked(stateDefinition.any())
            .setValue(STACKED, false)
            .setValue(CargoPalletLogic.PALLET_HIDDEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STACKED, CargoPalletLogic.PALLET_HIDDEN);

        for (Side side : Side.values()) {
            builder.add(CargoPalletLogic.linked(side));
        }
    }

    @Override
    public int palletTop(BlockState state) {
        return state.getValue(STACKED) ? 0 : PALLET_TOP;
    }

    // Create places the captured state back when a carriage is disassembled: in the world it is a plain pallet again
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos position, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, position, oldState, movedByPiston);

        if (!state.getValue(STACKED)) {
            return;
        }

        level.setBlock(position, state.setValue(STACKED, false), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return CargoPalletLogic.rotateLinks(state, state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return CargoPalletLogic.mirrorLinks(state, state, mirror);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return CargoPalletLogic.wrenchLink(state, context);
    }

    @Override
    protected MapCodec<CargoPalletBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return CargoPalletLogic.shape(SHAPE, level, position, PALLET_TOP);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new CargoPalletBlockEntity(position, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return CargoPalletLogic.addPackage(stack, level, position);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
        BlockHitResult hit) {
        return CargoPalletLogic.takePackage(level, position, player);
    }

    // Create removes the block entity first when it takes a pallet onto a contraption, so this only drops when mined
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            CargoPalletLogic.dropPackages(level, position);
        }

        super.onRemove(state, level, position, newState, movedByPiston);
    }
}
