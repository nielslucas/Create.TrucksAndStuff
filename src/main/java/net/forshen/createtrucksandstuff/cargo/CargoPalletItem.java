package net.forshen.createtrucksandstuff.cargo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.forshen.createtrucksandstuff.cargo.CargoGroup.Cell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * on that pallet's load, and on a group it fills the whole layer, like Create's Fluid Tank.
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

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);

        if (result.consumesAction()) {
            fillLayer(context);
        }

        return result;
    }

    /**
     * After a pallet went on top of a group: pallets over the rest of that group, all linked. Only when the whole layer
     * fits and the player has enough pallets; sneaking places just the one.
     */
    private void fillLayer(BlockPlaceContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos placed = context.getClickedPos();
        int y = placed.getY();

        if (player == null || player.isShiftKeyDown() || context.getClickedFace() != Direction.UP) {
            return;
        }

        if (!(level.getBlockState(placed.below()).getBlock() instanceof CargoPalletHolder)) {
            return;
        }

        CargoGroup group = CargoGroup.of(new Cell(placed.getX(), placed.getZ()), CargoPalletLogic.links(level, y - 1));
        CargoGroup.Links layer = CargoPalletLogic.links(level, y);
        List<BlockPos> missing = new ArrayList<>();

        // a Corner carries no pallet, so its group never gets a whole layer
        if (group.pallets() == 1 || CargoPalletLogic.cutsCrates(level, group, y - 1) || !group.separate(layer)) {
            return;
        }

        for (Cell cell : group.cells()) {
            BlockPos position = new BlockPos(cell.x(), y, cell.z());

            if (layer.isPallet(cell)) {
                continue;
            }

            if (!level.getBlockState(position).canBeReplaced()) {
                return;
            }

            missing.add(position);
        }

        ItemStack stack = context.getItemInHand();

        if (!player.hasInfiniteMaterials() && stack.getCount() < missing.size()) {
            return;
        }

        for (BlockPos position : missing) {
            BlockPlaceContext next = BlockPlaceContext.at(context, position, Direction.UP);
            BlockState state = getPlacementState(next);

            // something in the way, such as the player
            if (state == null || !placeBlock(next, state)) {
                continue;
            }

            stack.consume(1, player);
        }

        if (level.isClientSide) {
            return;
        }

        List<Cell> pallets = group.cells().stream().filter(layer::isPallet).toList();

        CargoPalletLogic.setLinked(level, y, CargoGroup.seamsWithin(pallets), true);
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
