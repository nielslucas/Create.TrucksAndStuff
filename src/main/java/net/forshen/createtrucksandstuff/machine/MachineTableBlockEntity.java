package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/**
 * The items on a machine's table, and what the machine should make of them. It has no fluid capability, and Create's
 * Mechanical Mixer and Press only work on a Basin that has one, so they do nothing here.
 */
public abstract class MachineTableBlockEntity<W extends TableWork> extends BasinBlockEntity {
    // package-private: Java gives no private access through a table of an unknown kind
    final IItemHandler automation = new PartsOutOnly();
    private FilteringBehaviour filter;
    // what came along in a package, and how many times it is left to do; it goes before the filter
    private ResourceLocation ordered;
    private int timesLeft;

    protected MachineTableBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event,
                                            BlockEntityType<? extends MachineTableBlockEntity<?>> type) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (table, side) -> table.automation);
    }

    /** Everything the machine could do now, as far as the table is concerned. */
    protected abstract List<W> possibleWork();

    /** Whether this may still be done: it is asked for, its items are there and there is room for what it makes. */
    protected abstract boolean isReadyFor(W work);

    /** Takes the items of this work off the table and puts what it makes on it. */
    protected abstract void doWork(W work);

    /** Finds out what a package was ordered for, from its recipe and the items that came out of it. */
    protected abstract void readOrder(List<BigItemStack> pattern, List<ItemStack> unpacked);

    /** Whether the items for another round of the order still lie on the table. */
    protected abstract boolean hasItemsForOrder();

    // the Basin's own filter slot sits too high for the table
    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.removeIf(FilteringBehaviour.class::isInstance);

        filter = new FilteringBehaviour(this, new MachineTableFilterSlot()).forRecipes();
        behaviours.add(filter);
    }

    @Override
    public FilteringBehaviour getFilter() {
        return filter;
    }

    @Override
    public void clearContent() {
        super.clearContent();
        timesLeft = 0;
        filter.setFilter(ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();

        if (!level.isClientSide) {
            passPartsOn();
        }
    }

    private void passPartsOn() {
        for (int slot = 0; slot < outputInventory.getSlots(); slot++) {
            ItemStack part = outputInventory.getStackInSlot(slot);

            if (part.isEmpty()) {
                continue;
            }

            ItemStack rest = BeltExit.insert(level, worldPosition, part);

            if (rest.getCount() == part.getCount()) {
                continue;
            }

            outputInventory.setStackInSlot(slot, rest);
            notifyChangeOfContents();
            notifyUpdate();
        }
    }

    // someone may take the items of an order off the table: the next package must not wait for it forever
    @Override
    public void lazyTick() {
        super.lazyTick();

        if (level.isClientSide || !hasOrder() || hasItemsForOrder()) {
            return;
        }

        timesLeft = 0;
        notifyChangeOfContents();
    }

    protected final boolean hasOrder() {
        return timesLeft > 0;
    }

    /** What the package was ordered for; only means something while there is an order. */
    protected final ResourceLocation ordered() {
        return ordered;
    }

    /** From now on the machine does this, whatever the filter says, until it has done it this many times. */
    protected final void order(ResourceLocation work, int times) {
        ordered = work;
        timesLeft = times;
        notifyChangeOfContents();
        setChanged();
    }

    /** Puts what a job made on the table, after its items were taken off. */
    protected final void finishWork(List<ItemStack> results) {
        if (hasOrder()) {
            timesLeft--;
        }

        acceptOutputs(results, List.of(), false);
        notifyChangeOfContents();
        notifyUpdate();
    }

    /** The slots with items that are still to be worked on. */
    protected final List<ItemStack> ingredients() {
        return IntStream.range(0, inputInventory.getSlots()).mapToObj(inputInventory::getStackInSlot).toList();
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
    public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);

        if (!hasOrder()) {
            return;
        }

        compound.putString("Ordered", ordered.toString());
        compound.putInt("TimesLeft", timesLeft);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        ordered = ResourceLocation.tryParse(compound.getString("Ordered"));
        timesLeft = ordered == null ? 0 : compound.getInt("TimesLeft");
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        List<ItemStack> items = itemsOnTop();

        if (items.isEmpty()) {
            return false;
        }

        ResourceLocation block = BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock());

        CreateLang.builder()
            .add(Component.translatable(block.getNamespace() + ".gui.goggles." + block.getPath() + "_contents"))
            .forGoggles(tooltip);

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
