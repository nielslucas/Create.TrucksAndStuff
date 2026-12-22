package net.forshen.createtrucksandstuff.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.transform.Affine;
import java.util.List;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a truck bogey without Flywheel, as its {@link AxleAttributes} in the bogey data say: per axle a frame piece,
 * a left and a right wheel and (when driven) a differential, and a drive shaft between each two axles. Create hands
 * over a pose whose origin is the bottom centre of the track block; the models are block models centred on
 * x = 8, z = 8. On a truck that pose faces the body (see TruckBogeyPoseMixin), so the axles stay straight under the
 * truck. Where each axle stands and how far its wheels turn around their pivots comes from {@link TruckSteering}, as one
 * {@link AxlePose} per axle.
 */
public final class TruckBogeyRenderer implements BogeyRenderer {
    /**
     * Wheel centre above the origin: tyre radius 13 px standing on the rut (0.2 px), plus the 1/128 Create
     * subtracts.
     */
    public static final float WHEEL_CENTRE_Y = 13.2f / 16f + 1f / 128f;
    /** Centre of the drive shaft in its model (y 21-23 px: just under the truck frame), the point it spins around. */
    public static final float DRIVE_SHAFT_CENTRE_Y = 22f / 16f;
    /** A drive shaft turns this many times for each turn of the wheels, as through a differential. */
    public static final float DIFFERENTIAL_RATIO = 4f;
    /** Model x of the middle of the left rut, and of a single tyre: the point a steering wheel turns around. */
    public static final float LEFT_PIVOT_X = -7.45f / 16f;
    /** Model x of the middle of the right rut, and of a single tyre. */
    public static final float RIGHT_PIVOT_X = 23.45f / 16f;
    /** Each wheel is drawn this far further out than in its model: there its hub would pass the 32 px model limit. */
    public static final float WHEEL_OUTSET = 2.5f / 16f;
    /** Model z of the wheel centre. */
    public static final float PIVOT_Z = 0.5f;
    /** The two sides of an axle, left first. */
    static final boolean[] SIDES = {true, false};

    /**
     * Moves an axle into place: along the truck and up or down, tilted around the same point as Create tilts a bogey.
     * This and the other place methods are shared by both draw paths, so they cannot drift apart.
     */
    static <T extends Affine<T>> T placeAxle(T transform, AxlePose pose) {
        return transform
            .translate(0, pose.height() + AxlePose.PIVOT_Y, -pose.forward())
            .rotateXDegrees(pose.slope())
            .translate(0, -AxlePose.PIVOT_Y, 0);
    }

    /** Moves a frame piece or a differential, whose model is centred on x = 8, z = 8, to its axle. */
    static <T extends Affine<T>> T placeOnAxle(T transform, AxlePose pose) {
        return placeAxle(transform, pose).translate(-0.5f, 0, -0.5f);
    }

    /**
     * Moves a wheel into place: to its axle and out to its rut, turned by the steering angle around the pivot of its
     * side, and spun around its centre.
     */
    static <T extends Affine<T>> T placeWheel(T transform, AxlePose pose, boolean left, float wheelAngle) {
        float pivotX = left ? LEFT_PIVOT_X : RIGHT_PIVOT_X;
        float outset = left ? -WHEEL_OUTSET : WHEEL_OUTSET;

        return placeAxle(transform, pose)
            .translate(-0.5f, WHEEL_CENTRE_Y - 0.5f, -0.5f)
            .translate(pivotX + outset, 0, PIVOT_Z)
            .rotateYDegrees(pose.steeringAngle())
            .translate(-pivotX, 0, -PIVOT_Z)
            .center()
            .rotateXDegrees(wheelAngle)
            .uncenter();
    }

    /** Moves a drive shaft between its two axles, spun around its centre and stretched to reach both. */
    static <T extends Affine<T>> T placeShaft(T transform, ShaftPose shaft, float wheelAngle) {
        return transform
            .translate(0, shaft.y(), shaft.z())
            .rotateXDegrees(shaft.slope())
            .rotateZDegrees(wheelAngle * DIFFERENTIAL_RATIO)
            .scale(1, 1, shaft.length())
            .translate(-0.5f, -DRIVE_SHAFT_CENTRE_Y, -0.5f);
    }

    @Override
    public void render(CompoundTag bogeyData, float wheelAngle, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int light, int overlay, boolean inContraption) {
        AxleAttributes attributes = AxleAttributesData.read(bogeyData);
        // always taken, so what is offered for this bogey never reaches another one
        List<AxlePose> axles = TruckSteering.takeAxles(attributes);
        PartialModel frame = TruckBogeyPartials.frame(attributes.twinTyres());
        PartialModel leftWheel = TruckBogeyPartials.wheel(attributes.twinTyres(), true);
        PartialModel rightWheel = TruckBogeyPartials.wheel(attributes.twinTyres(), false);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        for (ShaftPose shaft : ShaftPose.between(axles, DRIVE_SHAFT_CENTRE_Y)) {
            placeShaft(CachedBuffers.partial(TruckBogeyPartials.DRIVE_SHAFT, Blocks.AIR.defaultBlockState()), shaft,
                wheelAngle)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);
        }

        for (AxlePose axle : axles) {
            placeOnAxle(CachedBuffers.partial(frame, Blocks.AIR.defaultBlockState()), axle)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);

            for (boolean left : SIDES) {
                PartialModel wheel = left ? leftWheel : rightWheel;

                placeWheel(CachedBuffers.partial(wheel, Blocks.AIR.defaultBlockState()), axle, left, wheelAngle)
                    .light(light)
                    .overlay(overlay)
                    .renderInto(poseStack, buffer);
            }

            if (!attributes.driven()) {
                continue;
            }

            placeOnAxle(CachedBuffers.partial(TruckBogeyPartials.DIFFERENTIAL, Blocks.AIR.defaultBlockState()), axle)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);
        }
    }
}
