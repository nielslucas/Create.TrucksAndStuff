package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * The items on the table. It has no fluid capability, and Create's Mechanical Mixer and Press only work on a Basin that
 * has one, so they do nothing here.
 */
public class WeldingTableBlockEntity extends BasinBlockEntity {
    private static final String CONTENTS = "create_trucksandstuff.gui.goggles.welding_table_contents";

    private final IItemHandlerModifiable automation = new PartsOutOnly();
    private FilteringBehaviour filter;

    public WeldingTableBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    static void registerTableCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, Welders.WELDING_TABLE_ENTITY.get(),
            (table, side) -> table.automation);
    }

    // the Basin's own filter slot sits too high for the table
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.removeIf(FilteringBehaviour.class::isInstance);

        filter = new FilteringBehaviour(this, new WeldingTableFilterSlot()).forRecipes();
        behaviours.add(filter);
    }

    @Override
    public FilteringBehaviour getFilter() {
        return filter;
    }

    @Override
    public void clearContent() {
        super.clearContent();
        filter.setFilter(ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();

        if (level.isClientSide) {
            return;
        }

        for (Direction side : Direction.Plane.HORIZONTAL) {
            passPartsOn(side);
        }
    }

    // a belt that runs away from the table takes the finished parts along, like behind a Mechanical Saw
    private void passPartsOn(Direction side) {
        BlockPos next = worldPosition.relative(side);

        if (outputInventory.isEmpty() || !(level.getBlockEntity(next) instanceof BeltBlockEntity belt)
            || belt.getSpeed() == 0 || belt.getMovementFacing() != side) {
            return;
        }

        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(belt, DirectBeltInputBehaviour.TYPE);

        if (input == null || !input.canInsertFromSide(side)) {
            return;
        }

        for (int slot = 0; slot < outputInventory.getSlots(); slot++) {
            ItemStack part = outputInventory.getStackInSlot(slot);

            if (part.isEmpty()) {
                continue;
            }

            ItemStack rest = input.handleInsertion(part.copy(), side, false);

            if (rest.getCount() == part.getCount()) {
                return;
            }

            outputInventory.setStackInSlot(slot, rest);
            notifyChangeOfContents();
            notifyUpdate();
        }
    }

    /** Whether the filter asks for this part. Without a filter it asks for nothing. */
    boolean wants(ItemStack part) {
        return !filter.getFilter().isEmpty() && filter.test(part);
    }

    /** Whether everything for this weld lies on the table and there is room for the part. */
    boolean isReadyFor(WeldingRecipe recipe) {
        return wants(recipe.part()) && canContinueProcessing() && ingredientsOf(recipe).isPresent()
            && acceptOutputs(List.of(recipe.part()), List.of(), true);
    }

    /** Turns the ingredients on the table into the part. */
    void weld(WeldingRecipe recipe) {
        int[] taken = ingredientsOf(recipe).orElseThrow();

        for (int slot = 0; slot < taken.length; slot++) {
            inputInventory.extractItem(slot, taken[slot], false);
        }

        acceptOutputs(recipe.rollResults(level.random), List.of(), false);
        notifyChangeOfContents();
        notifyUpdate();
    }

    private Optional<int[]> ingredientsOf(WeldingRecipe recipe) {
        List<ItemStack> stacks = IntStream.range(0, inputInventory.getSlots()).mapToObj(inputInventory::getStackInSlot)
            .toList();

        return IngredientPicker.pick(recipe.getIngredients(), stacks, slot -> stacks.get(slot).getCount());
    }

    /** Every stack on the table: first the ingredients, then the finished parts. */
    public List<ItemStack> itemsOnTop() {
        List<ItemStack> items = new ArrayList<>();

        for (int slot = 0; slot < itemCapability.getSlots(); slot++) {
            ItemStack stack = itemCapability.getStackInSlot(slot);

            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }

        return items;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        List<ItemStack> items = itemsOnTop();

        if (items.isEmpty()) {
            return false;
        }

        CreateLang.builder().add(Component.translatable(CONTENTS)).forGoggles(tooltip);

        for (ItemStack stack : items) {
            CreateLang.builder().add(stack.getHoverName().copy().withStyle(ChatFormatting.GRAY))
                .add(CreateLang.text(" x" + stack.getCount()).style(ChatFormatting.GREEN))
                .forGoggles(tooltip, 1);
        }

        return true;
    }

    /** What funnels and arms see: they put ingredients on the table and only take finished parts off it. */
    private class PartsOutOnly extends CombinedInvWrapper {
        PartsOutOnly() {
            super(inputInventory, outputInventory);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < inputInventory.getSlots() ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }
    }
}
