package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.forshen.createtrucksandstuff.machine.MachineTableBlockEntity;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The items for the Waterjet. An order is for one part, however many cuts that takes. */
public class CuttingTableBlockEntity extends MachineTableBlockEntity<CutWork> {
    public CuttingTableBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    @Override
    protected List<CutWork> possibleWork() {
        return ingredients().stream()
            .filter(stack -> !stack.isEmpty())
            .map(ItemStack::getItem)
            .distinct()
            .flatMap(item -> plansFor(item).map(plan -> new CutWork(item, plan)))
            .filter(this::isReadyFor)
            .toList();
    }

    @Override
    protected boolean isReadyFor(CutWork work) {
        return asksFor(work.plan().part()) && canContinueProcessing() && slotOf(work.item()) >= 0
            && acceptOutputs(work.results(WaterjetCuttingRecipe::getRollableResultsAsItemStacks), List.of(), true);
    }

    @Override
    protected void doWork(CutWork work) {
        inputInventory.extractItem(slotOf(work.item()), 1, false);
        finishWork(work.results(cut -> cut.rollResults(level.random)));
    }

    @Override
    protected void readOrder(List<BigItemStack> pattern, List<ItemStack> unpacked) {
        int items = unpacked.stream().mapToInt(ItemStack::getCount).sum();

        CuttingOrder.read(level, pattern).ifPresent(part -> order(BuiltInRegistries.ITEM.getKey(part), items));
    }

    @Override
    protected boolean hasItemsForOrder() {
        return ingredients().stream().anyMatch(stack -> plansFor(stack.getItem()).findAny().isPresent());
    }

    // to what is asked for in as many cuts as it takes; when anything will do, every single cut
    private Stream<CutPlan<Item, WaterjetCuttingRecipe>> plansFor(Item item) {
        Function<Item, List<Cut<Item, WaterjetCuttingRecipe>>> cutsOf =
            reached -> WaterjetRecipes.cutsOf(level, reached);
        Predicate<Item> asksFor = this::asksFor;

        if (hasOrder() || !getFilter().getFilter().isEmpty()) {
            return CutPlanner.towards(item, cutsOf, asksFor, MachineTankBlockEntity.capacity()).stream();
        }

        return CutPlanner.singleCuts(item, cutsOf, MachineTankBlockEntity.capacity()).stream();
    }

    private boolean asksFor(Item part) {
        if (hasOrder()) {
            return BuiltInRegistries.ITEM.getKey(part).equals(ordered());
        }

        return getFilter().test(new ItemStack(part));
    }

    private int slotOf(Item item) {
        List<ItemStack> stacks = ingredients();

        for (int slot = 0; slot < stacks.size(); slot++) {
            if (stacks.get(slot).is(item)) {
                return slot;
            }
        }

        return -1;
    }
}
