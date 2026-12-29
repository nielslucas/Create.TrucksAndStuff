package net.forshen.createtrucksandstuff.welder;

import net.forshen.createtrucksandstuff.machine.HeadStroke;
import net.forshen.createtrucksandstuff.machine.TableMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class WelderBlockEntity extends TableMachineBlockEntity<WeldingRecipe> {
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

    private int ticksToSound;

    public WelderBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state, WeldingTableBlockEntity.class, FluidTags.LAVA);
    }

    /** How far the torch is below its place at rest, in blocks. */
    public double torchDrop(float partialTicks) {
        return HeadStroke.drop(workShare(partialTicks)) * HEAD_DROP;
    }

    // the sparks fly only while the torch is down
    @Override
    protected void showWork() {
        ticksToSound--;

        if (!isHeadDown(0)) {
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
