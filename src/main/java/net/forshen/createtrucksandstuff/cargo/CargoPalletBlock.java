package net.forshen.createtrucksandstuff.cargo;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A flat wooden pallet that holds 27 Create packages. A package in hand goes onto it, an empty hand takes the last one
 * off. The crates its group shows are drawn by its block entity renderer, so only the pallet itself has a shape.
 */
public class CargoPalletBlock extends Block implements EntityBlock, IWrenchable {
    public static final MapCodec<CargoPalletBlock> CODEC = simpleCodec(CargoPalletBlock::new);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 2, 16);

    public CargoPalletBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<CargoPalletBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos position, BlockState state) {
        return new CargoPalletBlockEntity(position, state);
    }

    // a new pallet starts unlinked: links from a pallet that stood here before belong to the neighbours only
    @Override
    public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, position, state, placer, stack);

        if (level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet) {
            pallet.clearLinks();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        if (!PackageItem.isPackage(stack) || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }

        for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
            if (!pallet.slots.getStackInSlot(slot).isEmpty()) {
                continue;
            }

            pallet.slots.setStackInSlot(slot, stack.split(1));

            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos position, Player player,
        BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet)) {
            return InteractionResult.PASS;
        }

        for (int slot = pallet.slots.getSlots() - 1; slot >= 0; slot--) {
            ItemStack stack = pallet.slots.getStackInSlot(slot);

            if (stack.isEmpty()) {
                continue;
            }

            if (!level.isClientSide) {
                pallet.slots.setStackInSlot(slot, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(stack);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    // Create removes the block entity first when it takes a pallet onto a contraption, so this only drops when mined
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(position) instanceof CargoPalletBlockEntity pallet) {
            NonNullList<ItemStack> packages = NonNullList.create();

            for (int slot = 0; slot < pallet.slots.getSlots(); slot++) {
                packages.add(pallet.slots.getStackInSlot(slot));
            }

            Containers.dropContents(level, position, packages);
        }

        super.onRemove(state, level, position, newState, movedByPiston);
    }
}
