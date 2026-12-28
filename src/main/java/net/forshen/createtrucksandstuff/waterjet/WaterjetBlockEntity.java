package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.forshen.createtrucksandstuff.machine.BeltExit;
import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.machine.MachineTankBlock;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.forshen.createtrucksandstuff.machine.WorkProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;

public class WaterjetBlockEntity extends KineticBlockEntity {
    // how far past the middle of a belt block a belt sees an item as passed, like in Create's BeltInventory
    private static final float PAST_THE_MIDDLE = 1 / 512F;

    // of a Depot; the parts from the middle go to the slots after it
    private static final int MIDDLE_SLOT = 0;

    private static final double HEAD_REACH = 2 / 16.0;
    // any lower and the tip touches a block on the belt
    private static final double HEAD_DROP = 5 / 16.0;
    // the top of a block on the belt, seen from the bottom of the machine
    private static final double HIT_HEIGHT = -0.68;
    private static final double CHIP_SPEED = 0.125;
    private static final int TICKS_PER_SOUND = 20;
    private static final float SOUND_VOLUME = 0.5F;
    private static final float SOUND_PITCH = 1.6F;

    private final WorkProgress progress = new WorkProgress();
    private final FinishedPart finished = new FinishedPart();
    private ItemStack finishedStack = ItemStack.EMPTY;
    private ItemStack cutItem = ItemStack.EMPTY;
    private FilteringBehaviour filter;
    // the part a package was ordered for, and how many items are left to cut into it; it goes before the filter
    private Item orderedPart = Items.AIR;
    private int cutsLeft;
    private int ticksToSound;

    public WaterjetBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);

        filter = new FilteringBehaviour(this, new WaterjetFilterSlot()).forRecipes()
            .withCallback(newFilter -> onFilterChanged());

        behaviours.add(filter);
        behaviours.add(new BeltProcessingBehaviour(this).whenItemEnters(this::process).whileItemHeld(this::process));
    }

    /** Shows a cut of this item without a recipe, for a ponder. */
    public void playCut(ItemStack item, int duration) {
        cutItem = item;
        progress.start(item, duration);
    }

    public boolean isCutting() {
        return progress.isRunning();
    }

    /** Whether the water runs: only while the cutting head is down. */
    public boolean isJetOn(float partialTicks) {
        return isCutting() && HeadStroke.isDown(cutShare(partialTicks));
    }

    /** How far the cutting head is from its place at rest: down, and to the left or right seen from the front. */
    public Vec3 headOffset(float partialTicks) {
        float share = cutShare(partialTicks);
        double drop = -HeadStroke.drop(share) * HEAD_DROP;
        double slide = HeadStroke.slide(share) * HEAD_REACH;

        return getBlockState().getValue(WaterjetBlock.HORIZONTAL_FACING).getAxis() == Direction.Axis.X
            ? new Vec3(0, drop, slide) : new Vec3(slide, drop, 0);
    }

    private float cutShare(float partialTicks) {
        return progress.share(partialTicks * WorkProgress.ticksPerTick(getSpeed()));
    }

    @Override
    public void tick() {
        super.tick();

        // only the server knows whether the item is still there; it tells the client when a cut ends
        if (level.isClientSide) {
            progress.visited();
            progress.tick(getSpeed());
            showCut();

            return;
        }

        boolean wasCutting = isCutting();

        progress.tick(getSpeed());
        finished.tick();
        passPartsOn();

        if (wasCutting && !isCutting()) {
            sendData();
        }
    }

    // someone may take the items of an order off the Depot: the next package must not wait for it forever
    @Override
    public void lazyTick() {
        super.lazyTick();

        if (level.isClientSide || !hasOrder()) {
            return;
        }

        if (!(level.getBlockEntity(worldPosition.below(2)) instanceof DepotBlockEntity depot)
            || plan(depot.getHeldItem().getItem(), true).isEmpty()) {
            cutsLeft = 0;
        }
    }

    boolean hasOrder() {
        return cutsLeft > 0;
    }

    /** From now on it cuts the items on the Depot into this part, whatever the filter says, until so many are done. */
    void order(Item part, int items) {
        progress.stop();
        finished.forget();
        orderedPart = part;
        cutsLeft = items;
        setChanged();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean hasStress = super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        return containedFluidTooltip(tooltip, isPlayerSneaking, MachineTankBlock.above(level, worldPosition))
            || hasStress;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -2, 0).expandTowards(0, 1, 0);
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);

        if (clientPacket) {
            compound.putBoolean("Cutting", isCutting());
            compound.putInt("CutDuration", progress.duration());
            compound.putInt("WorkProgress", progress.progress());
            compound.put("CutItem", cutItem.saveOptional(registries));

            return;
        }

        if (hasOrder()) {
            compound.putString("OrderedPart", BuiltInRegistries.ITEM.getKey(orderedPart).toString());
            compound.putInt("CutsLeft", cutsLeft);
        }

        if (finished.isKnown()) {
            compound.put("FinishedPart", finishedStack.saveOptional(registries));
        }
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        if (clientPacket) {
            readCut(compound, registries);

            return;
        }

        orderedPart = BuiltInRegistries.ITEM.get(ResourceLocation.parse(compound.getString("OrderedPart")));
        cutsLeft = compound.getInt("CutsLeft");
        finishedStack = ItemStack.parseOptional(registries, compound.getCompound("FinishedPart"));

        if (!finishedStack.isEmpty()) {
            finished.awaitAfterLoading();
        }
    }

    private void readCut(CompoundTag compound, HolderLookup.Provider registries) {
        cutItem = ItemStack.parseOptional(registries, compound.getCompound("CutItem"));
        progress.stop();

        if (compound.getBoolean("Cutting")) {
            progress.resume(cutItem, compound.getInt("CutDuration"), compound.getInt("WorkProgress"));
        }
    }

    private void showCut() {
        ticksToSound--;

        if (!isJetOn(0)) {
            return;
        }

        Vec3 head = headOffset(0);
        Vec3 hit = Vec3.atBottomCenterOf(worldPosition).add(head.x, HIT_HEIGHT, head.z);
        RandomSource random = level.random;

        level.addParticle(ParticleTypes.SPLASH, hit.x, hit.y, hit.z, 0, 0, 0);

        if (random.nextBoolean()) {
            level.addParticle(new ItemParticleOption(ParticleTypes.ITEM, cutItem), hit.x, hit.y, hit.z,
                (random.nextFloat() - 0.5) * CHIP_SPEED, CHIP_SPEED, (random.nextFloat() - 0.5) * CHIP_SPEED);
        }

        // a fast cut takes only a few ticks: it sounds at once, but quick cuts in a row don't pile up
        if (ticksToSound <= 0) {
            ticksToSound = TICKS_PER_SOUND;
            AllSoundEvents.SPOUTING.playAt(level, worldPosition, SOUND_VOLUME, SOUND_PITCH, false);
        }
    }

    private void onFilterChanged() {
        progress.stop();
        finished.forget();
    }

    // called every tick for the item under the machine, and once for every item that passes on a belt
    private ProcessingResult process(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
        boolean looksFinished = ItemStack.isSameItemSameComponents(transported.stack, finishedStack);

        if (finished.isIt(transported, looksFinished)) {
            return passOn(transported, handler);
        }

        if (getSpeed() == 0) {
            return ProcessingResult.PASS;
        }

        Optional<CutPlan<Item, WaterjetCuttingRecipe>> plan = plan(transported.stack.getItem(),
            isOrdered(handler));

        if (plan.isEmpty()) {
            return passOn(transported, handler);
        }

        if (!MachineTankBlock.holdsAbove(level, worldPosition, FluidTags.WATER, plan.get().water())) {
            return ProcessingResult.HOLD;
        }

        if (!progress.isFor(transported)) {
            progress.start(transported, plan.get().duration());
            cutItem = transported.stack.copyWithCount(1);
            sendData();

            return ProcessingResult.HOLD;
        }

        progress.visited();

        if (progress.isDone()) {
            finish(plan.get(), transported, handler);
        }

        return ProcessingResult.HOLD;
    }

    // what it is done with, and what it can't cut, leaves a Depot over a belt; on a belt it just moves on
    private ProcessingResult passOn(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
        if (!(handler.blockEntity instanceof DepotBlockEntity depot)) {
            return ProcessingResult.PASS;
        }

        transported.stack = BeltExit.insert(level, depot.getBlockPos(), transported.stack);

        return transported.stack.isEmpty() ? ProcessingResult.REMOVE : ProcessingResult.PASS;
    }

    // the parts that lie around the middle of the Depot
    private void passPartsOn() {
        BlockPos position = worldPosition.below(2);

        if (!(level.getBlockEntity(position) instanceof DepotBlockEntity)) {
            return;
        }

        IItemHandler depot = level.getCapability(Capabilities.ItemHandler.BLOCK, position, null);

        for (int slot = MIDDLE_SLOT + 1; slot < depot.getSlots(); slot++) {
            ItemStack part = depot.getStackInSlot(slot);

            if (part.isEmpty()) {
                continue;
            }

            int passed = part.getCount() - BeltExit.insert(level, position, part).getCount();

            if (passed > 0) {
                depot.extractItem(slot, passed, false);
            }
        }
    }

    // an order is for the Depot it was unpacked onto, not for a belt that took its place
    private boolean isOrdered(TransportedItemStackHandlerBehaviour handler) {
        return hasOrder() && handler.blockEntity instanceof DepotBlockEntity;
    }

    private Optional<CutPlan<Item, WaterjetCuttingRecipe>> plan(Item item, boolean isOrdered) {
        Function<Item, List<Cut<Item, WaterjetCuttingRecipe>>> cutsOf =
            reached -> WaterjetRecipes.cutsOf(level, reached);

        if (isOrdered) {
            return CutPlanner.towards(item, cutsOf, orderedPart::equals, MachineTankBlockEntity.capacity());
        }

        if (filter.getFilter().isEmpty()) {
            return CutPlanner.oneStep(item, cutsOf, MachineTankBlockEntity.capacity());
        }

        return CutPlanner.towards(item, cutsOf, part -> filter.test(new ItemStack(part)),
            MachineTankBlockEntity.capacity());
    }

    private void finish(CutPlan<Item, WaterjetCuttingRecipe> plan, TransportedItemStack transported,
                        TransportedItemStackHandlerBehaviour handler) {
        boolean onBelt = handler.blockEntity instanceof BeltBlockEntity;
        boolean isOrdered = isOrdered(handler);
        List<TransportedItemStack> outputs = new ArrayList<>();

        for (ItemStack result : results(plan)) {
            TransportedItemStack output = transported.copy();

            output.stack = result;
            output.locked = false;
            output.clearFanProcessingData();

            if (onBelt) {
                movePastTheMiddle(output, (BeltBlockEntity) handler.blockEntity);
            }

            outputs.add(output);
        }

        progress.stop();
        MachineTankBlock.above(level, worldPosition).drain(plan.water(), FluidAction.EXECUTE);

        if (isOrdered) {
            cutsLeft--;
        }

        if (transported.stack.getCount() > 1) {
            TransportedItemStack rest = transported.copy();

            rest.stack.shrink(1);
            handler.handleProcessingOnItem(transported, TransportedResult.convertToAndLeaveHeld(outputs, rest));
            sendData();

            return;
        }

        // a Depot keeps the first output in its middle
        if (!onBelt && !outputs.isEmpty() && (isOrdered || filter.getFilter().isEmpty())) {
            finished.remember(outputs.getFirst());
            finishedStack = outputs.getFirst().stack.copy();
        }

        handler.handleProcessingOnItem(transported, TransportedResult.convertTo(outputs));
        sendData();
    }

    // the part the plan is for, then whatever else the cuts leave
    private List<ItemStack> results(CutPlan<Item, WaterjetCuttingRecipe> plan) {
        List<ItemStack> results = new ArrayList<>();
        List<ItemStack> byProducts = new ArrayList<>();

        for (Cut<Item, WaterjetCuttingRecipe> cut : plan.cuts()) {
            for (ItemStack result : cut.recipe().rollResults(level.random)) {
                boolean isPart = result.is(cut.part());

                if (!isPart) {
                    ItemHelper.addToList(result, byProducts);
                    continue;
                }

                // the parts of the cuts before the last one are cut on
                if (cut == plan.cuts().getLast()) {
                    results.add(result);
                }
            }
        }

        results.addAll(byProducts);

        return results;
    }

    // the rest of a stack lies just before the middle: the belt would offer its part to this machine again
    private static void movePastTheMiddle(TransportedItemStack output, BeltBlockEntity belt) {
        float middle = (int) output.beltPosition + 0.5F;
        boolean forwards = belt.getDirectionAwareBeltMovementSpeed() > 0;

        output.beltPosition = forwards ? middle + PAST_THE_MIDDLE : middle - PAST_THE_MIDDLE;
        output.prevBeltPosition = output.beltPosition;
    }
}
