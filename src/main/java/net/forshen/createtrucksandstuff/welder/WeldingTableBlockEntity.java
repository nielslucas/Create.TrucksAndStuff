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
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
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
    // the weld that came along in a package, and how many of it are left to do; it goes before the filter
    private ResourceLocation orderedWeld;
    private int weldsLeft;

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
        weldsLeft = 0;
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

    // someone may take the ingredients of an order off the table: the next package must not wait for it forever
    @Override
    public void lazyTick() {
        super.lazyTick();

        if (level.isClientSide || !hasOrder()) {
            return;
        }

        if (orderedRecipe().flatMap(this::ingredientsOf).isEmpty()) {
            weldsLeft = 0;
            notifyChangeOfContents();
        }
    }

    boolean hasOrder() {
        return weldsLeft > 0;
    }

    /** From now on the Welder makes this, whatever the filter says, until it has done it this many times. */
    void order(RecipeHolder<WeldingRecipe> weld, int times) {
        orderedWeld = weld.id();
        weldsLeft = times;
        notifyChangeOfContents();
        setChanged();
    }

    private Optional<WeldingRecipe> orderedRecipe() {
        return level.getRecipeManager().byKey(orderedWeld).map(RecipeHolder::value)
            .filter(WeldingRecipe.class::isInstance).map(WeldingRecipe.class::cast);
    }

    // without an order and without a filter it asks for nothing
    private boolean asksFor(WeldingRecipe recipe) {
        if (hasOrder()) {
            return orderedRecipe().filter(ordered -> ordered == recipe).isPresent();
        }

        return !filter.getFilter().isEmpty() && filter.test(recipe.part());
    }

    @Override
    public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);

        if (!hasOrder()) {
            return;
        }

        compound.putString("OrderedWeld", orderedWeld.toString());
        compound.putInt("WeldsLeft", weldsLeft);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        orderedWeld = ResourceLocation.tryParse(compound.getString("OrderedWeld"));
        weldsLeft = orderedWeld == null ? 0 : compound.getInt("WeldsLeft");
    }

    /** Whether everything for this weld lies on the table and there is room for the part. */
    boolean isReadyFor(WeldingRecipe recipe) {
        return asksFor(recipe) && canContinueProcessing() && ingredientsOf(recipe).isPresent()
            && acceptOutputs(List.of(recipe.part()), List.of(), true);
    }

    /** Turns the ingredients on the table into the part. */
    void weld(WeldingRecipe recipe) {
        int[] taken = ingredientsOf(recipe).orElseThrow();

        for (int slot = 0; slot < taken.length; slot++) {
            inputInventory.extractItem(slot, taken[slot], false);
        }

        if (hasOrder()) {
            weldsLeft--;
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
