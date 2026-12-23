package net.forshen.createtrucksandstuff.part;

import com.simibubi.create.infrastructure.config.AllConfigs;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Extends a row of one truck part: a player who points at the part with the same part in hand, light or Industrial, sees
 * a ghost of the new block at the end of the row, and a click places it there. Sneaking places it the normal way.
 */
public final class PartPlacementHelper implements IPlacementHelper {
    private static final List<PartPlacementHelper> HELPERS = new ArrayList<>();

    private final TruckPart<?> part;

    private PartPlacementHelper(TruckPart<?> part) {
        this.part = part;
    }

    /** Call it on the main thread: Create keeps the helpers of all mods in one plain list. */
    public static <B extends Block & ExtendablePart> void register(TruckPart<B> part) {
        PartPlacementHelper helper = new PartPlacementHelper(part);

        HELPERS.add(helper);
        PlacementHelpers.register(helper);
    }

    /** For a part's useItemOn: extends its row when the stack is the same part, else leaves the click to the game. */
    public static ItemInteractionResult extend(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        for (PartPlacementHelper helper : HELPERS) {
            if (helper.matchesItem(stack) && helper.matchesState(state)) {
                return helper.getOffset(player, level, state, position, hit)
                    .placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hit);
            }
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public Predicate<ItemStack> getItemPredicate() {
        return part::is;
    }

    @Override
    public Predicate<BlockState> getStatePredicate() {
        return part::is;
    }

    @Override
    public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos position, BlockHitResult hit) {
        ExtendablePart clicked = (ExtendablePart) state.getBlock();
        int range = AllConfigs.server().equipment.placementAssistRange.get();

        for (Direction side : clicked.growSides(state, position, hit.getLocation())) {
            OptionalInt steps = RowEnd.find(range,
                step -> clicked.inRow(state, level.getBlockState(position.relative(side, step))),
                step -> level.getBlockState(position.relative(side, step)).canBeReplaced());

            if (steps.isPresent()) {
                BlockPos end = position.relative(side, steps.getAsInt());

                return PlacementOffset.success(end, placed -> clicked.grownState(placed, state, level, end));
            }
        }

        return PlacementOffset.fail();
    }
}
