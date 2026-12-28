package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.List;
import java.util.Optional;
import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.machine.MachineTankBlock;
import net.forshen.createtrucksandstuff.machine.WorkProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public class WelderBlockEntity extends KineticBlockEntity {
    // how often it looks whether there is something to weld
    private static final int TICKS_PER_LOOK = 5;

    private static final double HEAD_DROP = 9 / 16.0;
    // the tip on the parts, seen from the bottom of the machine
    private static final double HIT_HEIGHT = -17.5 / 16;
    private static final int SPARKS_PER_TICK = 2;
    private static final double SPARK_SPEED = 0.35;
    // one in so many ticks a glowing drop jumps off as well
    private static final int TICKS_PER_DROP = 6;
    private static final int TICKS_PER_SOUND = 8;
    private static final float SOUND_VOLUME = 0.12F;
    private static final float SOUND_PITCH = 2;

    private final WorkProgress progress = new WorkProgress();
    private WeldingRecipe recipe;
    private int ticksToSound;

    public WelderBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);

        setLazyTickRate(TICKS_PER_LOOK);
    }

    /** Shows a weld without a recipe, for a ponder. */
    public void playWeld(int duration) {
        progress.start(this, duration);
    }

    public boolean isWelding() {
        return progress.isRunning();
    }

    /** Whether the sparks fly: only while the torch is down. */
    public boolean isArcOn(float partialTicks) {
        return isWelding() && HeadStroke.isDown(weldShare(partialTicks));
    }

    /** How far the torch is below its place at rest, in blocks. */
    public double torchDrop(float partialTicks) {
        return HeadStroke.drop(weldShare(partialTicks)) * HEAD_DROP;
    }

    private float weldShare(float partialTicks) {
        return progress.share(partialTicks * WorkProgress.ticksPerTick(getSpeed()));
    }

    @Override
    public void lazyTick() {
        super.lazyTick();

        if (!level.isClientSide && !isWelding() && getSpeed() != 0 && startWeld()) {
            sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!isWelding()) {
            return;
        }

        // only the server knows what lies on the table; it tells the client when a weld ends
        if (level.isClientSide) {
            progress.visited();
            progress.tick(getSpeed());
            showWeld();

            return;
        }

        Optional<WeldingTableBlockEntity> table = table().filter(found -> canWeld(found, recipe));

        if (table.isEmpty()) {
            progress.stop();
            sendData();

            return;
        }

        progress.visited();
        progress.tick(getSpeed());

        if (isWelding() && !progress.isDone()) {
            return;
        }

        if (progress.isDone()) {
            finish(table.get());
        }

        sendData();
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

        compound.putBoolean("Welding", isWelding());
        compound.putInt("WeldDuration", progress.duration());
        compound.putInt("WeldProgress", progress.progress());
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        if (!clientPacket) {
            return;
        }

        progress.stop();

        if (compound.getBoolean("Welding")) {
            progress.resume(this, compound.getInt("WeldDuration"), compound.getInt("WeldProgress"));
        }
    }

    private Optional<WeldingTableBlockEntity> table() {
        return level.getBlockEntity(worldPosition.below(2)) instanceof WeldingTableBlockEntity table
            ? Optional.of(table) : Optional.empty();
    }

    private boolean canWeld(WeldingTableBlockEntity table, WeldingRecipe weld) {
        return table.isReadyFor(weld) && MachineTankBlock.holdsAbove(level, worldPosition, FluidTags.LAVA,
            weld.getRequiredFluid().amount());
    }

    private boolean startWeld() {
        Optional<WeldingTableBlockEntity> table = table();

        if (table.isEmpty() || table.get().isEmpty()) {
            return false;
        }

        List<WeldingRecipe> welds = WeldingRecipes.all(level).stream()
            .map(RecipeHolder::value)
            .filter(found -> canWeld(table.get(), found))
            .toList();

        if (welds.isEmpty()) {
            return false;
        }

        // without a filter it makes whatever it can, like a Mechanical Saw
        start(welds.get(level.random.nextInt(welds.size())));

        return true;
    }

    private void start(WeldingRecipe weld) {
        recipe = weld;
        progress.start(weld, weld.getProcessingDuration());
    }

    private void finish(WeldingTableBlockEntity table) {
        MachineTankBlock.above(level, worldPosition).drain(recipe.getRequiredFluid().amount(), FluidAction.EXECUTE);
        table.weld(recipe);
        progress.stop();
        startWeld();
    }

    private void showWeld() {
        ticksToSound--;

        if (!isArcOn(0)) {
            return;
        }

        Vec3 hit = Vec3.atBottomCenterOf(worldPosition).add(0, HIT_HEIGHT, 0);
        RandomSource random = level.random;

        for (int spark = 0; spark < SPARKS_PER_TICK; spark++) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, hit.x, hit.y, hit.z,
                (random.nextFloat() - 0.5) * SPARK_SPEED, random.nextFloat() * SPARK_SPEED,
                (random.nextFloat() - 0.5) * SPARK_SPEED);
        }

        if (random.nextInt(TICKS_PER_DROP) == 0) {
            level.addParticle(ParticleTypes.LAVA, hit.x, hit.y, hit.z, 0, 0, 0);
        }

        // a fast weld takes only a few ticks: it sounds at once, but quick welds in a row don't pile up
        if (ticksToSound <= 0) {
            ticksToSound = TICKS_PER_SOUND;
            level.playLocalSound(worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, SOUND_VOLUME,
                SOUND_PITCH, false);
        }
    }
}
