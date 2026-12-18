package net.forshen.createtrucksandstuff.frame;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Spins the drive shaft of a truck frame on a moving truck. Each tick on the client the distance the frame moved along
 * its rails turns the shaft; the block entity renderer stays off on the truck, so the still shaft does not show.
 */
public class TruckFrameMovement implements MovementBehaviour {
    /** Tyre radius 13 px and the same differential as the bogey's own drive shafts. */
    private static final float DEGREES_PER_BLOCK =
        360f / (Mth.TWO_PI * 13f / 16f) * TruckBogeyRenderer.DIFFERENTIAL_RATIO;

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isClientSide || !context.state.getValue(TruckFrameBlock.DRIVE_SHAFT)) {
            return;
        }

        if (!(context.temporaryData instanceof ShaftSpin)) {
            context.temporaryData = new ShaftSpin();
        }

        ShaftSpin spin = (ShaftSpin) context.temporaryData;
        boolean alongX = context.state.getValue(TruckFrameBlock.AXIS) == Direction.Axis.X;
        double distance = alongX ? context.relativeMotion.x : context.relativeMotion.z;
        float angle = spin.angle + (float) distance * DEGREES_PER_BLOCK;
        float wrapped = angle % 360f;

        // wrap both angles by the same amount, so the interpolation between them never jumps a full turn
        spin.previousAngle = spin.angle + wrapped - angle;
        spin.angle = wrapped;
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
                                    ContraptionMatrices matrices, MultiBufferSource buffer) {
        BlockState state = context.state;

        if (!state.getValue(TruckFrameBlock.DRIVE_SHAFT)) {
            return;
        }

        float angle = 0;

        if (context.temporaryData instanceof ShaftSpin spin) {
            angle = Mth.lerp(AnimationTickHolder.getPartialTicks(), spin.previousAngle, spin.angle);
        }

        TruckFrameRenderer.renderInContraption(context, renderWorld, matrices, buffer, angle);
    }

    /** The shaft's angle in degrees, now and one tick ago. */
    private static final class ShaftSpin {
        float previousAngle;
        float angle;
    }
}
