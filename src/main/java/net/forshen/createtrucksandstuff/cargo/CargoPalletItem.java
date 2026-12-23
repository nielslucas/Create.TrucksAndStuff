package net.forshen.createtrucksandstuff.cargo;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The Cargo Pallet's item. Used on a deck in the bottom half of its block, or right above one, the pallet goes into that
 * deck instead of becoming a block of its own; a sneak-wrench takes it out again. Right above another pallet it stands
 * on that pallet's load.
 */
public class CargoPalletItem extends BlockItem {
    public CargoPalletItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos placeAt = new BlockPlaceContext(context).getClickedPos();
        Optional<BlockPos> target = targetDeck(level, context.getClickedPos(), placeAt);

        BlockState below = level.getBlockState(placeAt.below());

        // a pallet stands on the load below it, but a Corner has none on its cut to stand on
        if (target.isEmpty() && below.getBlock() instanceof CargoPalletHolder holder && !holder.holdsCrates(below)) {
            return InteractionResult.FAIL;
        }

        if (target.isEmpty()) {
            return super.useOn(context);
        }

        BlockPos position = target.get();
        BlockState deck = level.getBlockState(position);
        Block twin = CargoPallets.twinOf(deck.getBlock()).orElseThrow();
        SoundType sound = SoundType.WOOD;

        level.playSound(context.getPlayer(), position, sound.getPlaceSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch());

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        level.setBlock(position, twin.withPropertiesOf(deck), Block.UPDATE_ALL);
        context.getItemInHand().consume(1, context.getPlayer());

        return InteractionResult.CONSUME;
    }

    /** The deck the pallet goes into: the one clicked, else the one under where the pallet would be placed. */
    static Optional<BlockPos> targetDeck(BlockGetter level, BlockPos clicked, BlockPos placeAt) {
        if (takesPallet(level.getBlockState(clicked))) {
            return Optional.of(clicked);
        }

        BlockPos below = placeAt.below();

        return takesPallet(level.getBlockState(below)) ? Optional.of(below) : Optional.empty();
    }

    // a deck in the bottom half that has a twin with a pallet
    private static boolean takesPallet(BlockState state) {
        return state.getOptionalValue(BlockStateProperties.HALF).orElse(Half.TOP) == Half.BOTTOM
            && CargoPallets.twinOf(state.getBlock()).isPresent();
    }

    /** A sneak-wrench on a deck with a pallet: the plain deck again, its packages dropped, the pallet to the player. */
    public static InteractionResult takeOff(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        // the twin's onRemove drops the packages
        level.setBlock(context.getClickedPos(), ((PalletDeck) state.getBlock()).deck().withPropertiesOf(state), Block.UPDATE_ALL);

        if (player == null) {
            Block.popResource(level, context.getClickedPos(), new ItemStack(CargoPallets.CARGO_PALLET_ITEM.get()));

            return InteractionResult.SUCCESS;
        }

        if (!player.isCreative()) {
            player.getInventory().placeItemBackInInventory(new ItemStack(CargoPallets.CARGO_PALLET_ITEM.get()));
        }

        return InteractionResult.SUCCESS;
    }
}
