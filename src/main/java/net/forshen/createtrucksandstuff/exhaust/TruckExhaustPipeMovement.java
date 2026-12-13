package net.forshen.createtrucksandstuff.exhaust;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Puffs smoke out of the cut end of an exhaust pipe on a moving contraption, on the client: none while it stands, more
 * the faster it drives.
 */
public final class TruckExhaustPipeMovement implements MovementBehaviour {
    /** From the block centre to the middle of the pipe: a quarter block towards the clamps. */
    private static final double PIPE_OFFSET = 0.25;
    /** From the block centre up to the cut end. */
    private static final double TIP_HEIGHT = 0.5;
    private static final double RISING_SPEED = 0.05;

    @Override
    public ItemStack canBeDisabledVia(MovementContext context) {
        return null;
    }

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isClientSide || !context.state.getValue(TruckExhaustPipeBlock.TIP)) {
            return;
        }

        float chance = ExhaustSmoke.puffChance(context.motion.length(), fullSpeed());

        if (context.world.random.nextFloat() >= chance) {
            return;
        }

        Direction facing = context.state.getValue(TruckExhaustPipeBlock.FACING);
        Vec3 offset = Vec3.atLowerCornerOf(facing.getNormal()).scale(PIPE_OFFSET).add(0, TIP_HEIGHT, 0);
        Vec3 tip = context.position.add(context.rotation.apply(offset));

        context.world.addParticle(ParticleTypes.LARGE_SMOKE, tip.x, tip.y, tip.z, 0, RISING_SPEED, 0);
    }

    /** Create's powered top speed in blocks per tick, as the steering wheel's speedometer uses it. */
    private static double fullSpeed() {
        return AllConfigs.server().trains.poweredTrainTopSpeed.getF() / 20;
    }
}
