package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.AllSoundEvents;
import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.machine.TableMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class WaterjetBlockEntity extends TableMachineBlockEntity<CutWork> {
    private static final double HEAD_REACH = 2 / 16.0;
    // any lower and the tip touches a block on the table
    private static final double HEAD_DROP = 5 / 16.0;
    // the top of a block on the table, seen from the bottom of the machine
    private static final double HIT_HEIGHT = -0.68;
    private static final double CHIP_SPEED = 0.125;
    private static final int TICKS_PER_SOUND = 20;
    private static final float SOUND_VOLUME = 0.5F;
    private static final float SOUND_PITCH = 1.6F;

    // what the chips look like
    private ItemStack cutItem = ItemStack.EMPTY;
    private int ticksToSound;

    public WaterjetBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state, CuttingTableBlockEntity.class, FluidTags.WATER);
    }

    /** Shows a cut of this item without a recipe, for a ponder. */
    public void playCut(ItemStack item, int duration) {
        cutItem = item;
        playWork(duration);
    }

    /** How far the cutting head is from its place at rest: down, and to the left or right seen from the front. */
    public Vec3 headOffset(float partialTicks) {
        float share = workShare(partialTicks);
        double drop = -HeadStroke.drop(share) * HEAD_DROP;
        double slide = HeadStroke.slide(share) * HEAD_REACH;

        return getBlockState().getValue(WaterjetBlock.HORIZONTAL_FACING).getAxis() == Direction.Axis.X
            ? new Vec3(0, drop, slide) : new Vec3(slide, drop, 0);
    }

    @Override
    protected void onStart(CutWork work) {
        cutItem = new ItemStack(work.item());
    }

    // the water runs only while the cutting head is down
    @Override
    protected void showWork() {
        ticksToSound--;

        if (!isHeadDown(0)) {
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

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);

        if (clientPacket) {
            compound.put("CutItem", cutItem.saveOptional(registries));
        }
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);

        if (clientPacket) {
            cutItem = ItemStack.parseOptional(registries, compound.getCompound("CutItem"));
        }
    }
}
