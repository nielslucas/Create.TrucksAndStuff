package net.forshen.createtrucksandstuff.steering.client;

import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.forshen.createtrucksandstuff.steering.SteeringWheelPose;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheelPartials;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Draws the moving parts of a Truck Steering Wheel on an assembled truck, where the block itself shows only its base
 * model: the wheel turned around its column, the throttle lever tilted and the speedometer needle swept. Modelled on
 * Create's ControlsRenderer. The partials face north (driver at z = 0, looking towards +z); the whole block is turned
 * to its facing around the block centre first, like Create turns its Train Controls.
 */
public final class TruckSteeringWheelRenderer {
    /**
     * Direction of the wheel's turn. The wheel turns around its column axis pointing from the driver into the
     * dashboard, so a positive turn is clockwise as seen by the driver. In a right bend the front bogey is turned
     * clockwise (seen from above) from the body, which TruckSteering.steeringAngle gives as a negative angle (Create's
     * yaws grow anticlockwise), and the wheel must then turn clockwise like the front wheels: hence -1. The one place
     * to flip if the wheel turns against the front wheels in game.
     */
    private static final float WHEEL_TURN_SIGN = -1f;

    /** How far the column axis is tilted from horizontal: the wheel plane's tilt measured from vertical. */
    private static final float COLUMN_TILT_DEGREES = 90 - TruckSteeringWheelPartials.WHEEL_TILT_DEGREES;

    private static final Vector3fc WHEEL_PIVOT = inBlocks(TruckSteeringWheelPartials.WHEEL_PIVOT);
    private static final Vector3fc LEVER_PIVOT = inBlocks(TruckSteeringWheelPartials.LEVER_PIVOT);
    private static final Vector3fc NEEDLE_PIVOT = inBlocks(TruckSteeringWheelPartials.NEEDLE_PIVOT);

    private TruckSteeringWheelRenderer() {
    }

    private static Vector3fc inBlocks(Vector3fc pixels) {
        return new Vector3f(pixels).div(16);
    }

    /**
     * Draws the wheel turned by {@code wheelDegrees} ({@link SteeringWheelPose#wheelDegrees}), the lever at
     * {@code lever} (-1 back .. 1 forward) and the needle at {@code needle} (0 rest .. 1 full scale).
     */
    public static void render(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices,
        MultiBufferSource buffer, float wheelDegrees, float lever, float needle) {
        float horizontalAngle = 180 + AngleHelper.horizontalAngle(context.state.getValue(ControlsBlock.FACING));

        SuperByteBuffer wheelModel = facing(TruckSteeringWheelPartials.WHEEL, context, matrices, horizontalAngle)
            .translate(WHEEL_PIVOT)
            .rotateXDegrees(COLUMN_TILT_DEGREES)
            .rotateZDegrees(wheelDegrees * WHEEL_TURN_SIGN)
            .rotateXDegrees(-COLUMN_TILT_DEGREES)
            .translateBack(WHEEL_PIVOT);

        draw(wheelModel, context, renderWorld, matrices, buffer);

        SuperByteBuffer leverModel = facing(TruckSteeringWheelPartials.LEVER, context, matrices, horizontalAngle)
            .translate(LEVER_PIVOT)
            .rotateXDegrees(lever * SteeringWheelPose.LEVER_TRAVEL_DEGREES)
            .translateBack(LEVER_PIVOT);

        draw(leverModel, context, renderWorld, matrices, buffer);

        SuperByteBuffer needleModel = facing(TruckSteeringWheelPartials.NEEDLE, context, matrices, horizontalAngle)
            .translate(NEEDLE_PIVOT)
            .rotateZDegrees(needle * SteeringWheelPose.NEEDLE_FULL_SCALE_DEGREES)
            .translateBack(NEEDLE_PIVOT);

        draw(needleModel, context, renderWorld, matrices, buffer);
    }

    /** The partial in the contraption's model pose, turned to the block's facing around the block centre. */
    private static SuperByteBuffer facing(PartialModel partial, MovementContext context, ContraptionMatrices matrices,
        float horizontalAngle) {
        return CachedBuffers.partial(partial, context.state)
            .transform(matrices.getModel())
            .center()
            .rotateYDegrees(horizontalAngle)
            .uncenter();
    }

    private static void draw(SuperByteBuffer model, MovementContext context, VirtualRenderWorld renderWorld,
        ContraptionMatrices matrices, MultiBufferSource buffer) {
        model.light(LevelRenderer.getLightColor(renderWorld, context.localPos))
            .useLevelLight(context.world, matrices.getWorld())
            .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.solid()));
    }
}
