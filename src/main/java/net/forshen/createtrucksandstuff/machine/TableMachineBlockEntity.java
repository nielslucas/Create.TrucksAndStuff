package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** A machine that hangs above its table and works on what lies there, with the fluid in the tank on top of it. */
public abstract class TableMachineBlockEntity<W extends TableWork> extends KineticBlockEntity {
    // how often it looks whether there is something to do
    private static final int TICKS_PER_LOOK = 5;

    private final WorkProgress progress = new WorkProgress();
    private final Class<? extends MachineTableBlockEntity<W>> tableType;
    private final TagKey<Fluid> fluid;
    private W work;

    protected TableMachineBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state,
                                      Class<? extends MachineTableBlockEntity<W>> tableType, TagKey<Fluid> fluid) {
        super(type, position, state);

        this.tableType = tableType;
        this.fluid = fluid;

        setLazyTickRate(TICKS_PER_LOOK);
    }

    /** Particles and sound of the running work, every tick on the client. */
    protected abstract void showWork();

    /** Just before new work starts. */
    protected void onStart(W work) {
    }

    /** Shows work without a recipe, for a ponder. */
    public void playWork(int duration) {
        progress.start(duration);
    }

    /** Whether the head is down on the parts. */
    public boolean isHeadDown(float partialTicks) {
        return progress.isRunning() && HeadStroke.isDown(workShare(partialTicks));
    }

    protected final float workShare(float partialTicks) {
        return progress.share(partialTicks * WorkProgress.ticksPerTick(getSpeed()));
    }

    @Override
    public void lazyTick() {
        super.lazyTick();

        if (!level.isClientSide && !progress.isRunning() && getSpeed() != 0 && startWork()) {
            sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!progress.isRunning()) {
            return;
        }

        // only the server knows what lies on the table; it tells the client when the work ends
        if (level.isClientSide) {
            progress.tick(getSpeed());
            showWork();

            return;
        }

        Optional<? extends MachineTableBlockEntity<W>> table = table().filter(found -> canDo(found, work));

        if (table.isEmpty()) {
            progress.stop();
            sendData();

            return;
        }

        progress.tick(getSpeed());

        if (progress.isRunning() && !progress.isDone()) {
            return;
        }

        if (progress.isDone()) {
            finishWork(table.get());
        }

        sendData();
    }

    private Optional<? extends MachineTableBlockEntity<W>> table() {
        return Optional.ofNullable(level.getBlockEntity(worldPosition.below(2)))
            .filter(tableType::isInstance)
            .map(tableType::cast);
    }

    private boolean canDo(MachineTableBlockEntity<W> table, W work) {
        return table.isReadyFor(work) && MachineTankBlock.holdsAbove(level, worldPosition, fluid, work.fluid());
    }

    private boolean startWork() {
        Optional<? extends MachineTableBlockEntity<W>> table = table();

        if (table.isEmpty() || table.get().isEmpty()) {
            return false;
        }

        List<W> choices = table.get().possibleWork().stream().filter(found -> canDo(table.get(), found)).toList();

        if (choices.isEmpty()) {
            return false;
        }

        // without a filter it makes whatever it can, like a Mechanical Saw
        work = choices.get(level.random.nextInt(choices.size()));
        progress.start(work.duration());
        onStart(work);

        return true;
    }

    private void finishWork(MachineTableBlockEntity<W> table) {
        MachineTankBlock.above(level, worldPosition).drain(work.fluid(), FluidAction.EXECUTE);
        table.doWork(work);
        progress.stop();
        startWork();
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

        if (!clientPacket) {
            return;
        }

        compound.putBoolean("Working", progress.isRunning());
        compound.putInt("WorkDuration", progress.duration());
        compound.putInt("WorkProgress", progress.progress());
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        if (!clientPacket) {
            return;
        }

        progress.stop();

        if (compound.getBoolean("Working")) {
            progress.resume(compound.getInt("WorkDuration"), compound.getInt("WorkProgress"));
        }
    }
}
