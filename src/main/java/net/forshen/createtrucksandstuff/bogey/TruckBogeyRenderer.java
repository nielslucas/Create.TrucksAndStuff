package net.forshen.createtrucksandstuff.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.List;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a truck bogey without Flywheel, as its {@link AxleAttributes} in the bogey data say: per axle a frame piece, a wheel set and (when driven) a differential, and a
 * drive shaft between each two axles. Create hands over a pose whose origin is the bottom centre of the track block; the models are block models
 * centred on x = 8, z = 8.
 */
public final class TruckBogeyRenderer implements BogeyRenderer {
    /** Wheel centre above the origin: tyre radius 10 px standing on the rut (0.2 px), plus the 1/128 Create subtracts. */
    public static final float WHEEL_CENTRE_Y = 10.2f / 16f + 1f / 128f;
    /** Centre of the drive shaft in its model (y 21-23 px: just under the truck frame), the point it spins around. */
    public static final float DRIVE_SHAFT_CENTRE_Y = 22f / 16f;
    /** A drive shaft turns this many times for each turn of the wheels, as through a differential. */
    public static final float DIFFERENTIAL_RATIO = 4f;
    /** Model x of the middle of the left side's tyre or tyre pair: the point a steering wheel will turn around. */
    public static final float LEFT_PIVOT_X = -7.45f / 16f;
    /** Model x of the middle of the right side's tyre or tyre pair. */
    public static final float RIGHT_PIVOT_X = 23.45f / 16f;
    /** Model z of the wheel centre. */
    public static final float PIVOT_Z = 0.5f;

    /** Where the drive shafts go: halfway between each two neighbouring axles. */
    static float[] shaftOffsets(float[] axleOffsets) {
        float[] shaftOffsets = new float[Math.max(0, axleOffsets.length - 1)];

        for (int shaftIndex = 0; shaftIndex < shaftOffsets.length; shaftIndex++) {
            shaftOffsets[shaftIndex] = (axleOffsets[shaftIndex] + axleOffsets[shaftIndex + 1]) / 2;
        }

        return shaftOffsets;
    }

    @Override
    public void render(CompoundTag bogeyData, float wheelAngle, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int light, int overlay, boolean inContraption) {
        AxleAttributes attributes = AxleAttributesData.read(bogeyData);
        PartialModel frame = TruckBogeyPartials.frame(attributes.twinTyres());
        PartialModel leftWheel = TruckBogeyPartials.wheel(attributes.twinTyres(), true);
        PartialModel rightWheel = TruckBogeyPartials.wheel(attributes.twinTyres(), false);
        float[] axleOffsets = attributes.axleOffsets();
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.cutoutMipped());

        for (float shaftOffset : shaftOffsets(axleOffsets)) {
            CachedBuffers.partial(TruckBogeyPartials.DRIVE_SHAFT, Blocks.AIR.defaultBlockState())
                .translate(0, DRIVE_SHAFT_CENTRE_Y, shaftOffset)
                .rotateZDegrees(wheelAngle * DIFFERENTIAL_RATIO)
                .translate(-0.5f, -DRIVE_SHAFT_CENTRE_Y, -0.5f)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);
        }

        for (float axleOffset : axleOffsets) {
            CachedBuffers.partial(frame, Blocks.AIR.defaultBlockState())
                .translate(-0.5f, 0, axleOffset - 0.5f)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);

            for (PartialModel wheel : List.of(leftWheel, rightWheel)) {
                CachedBuffers.partial(wheel, Blocks.AIR.defaultBlockState())
                    .translate(-0.5f, WHEEL_CENTRE_Y - 0.5f, axleOffset - 0.5f)
                    .center()
                    .rotateXDegrees(wheelAngle)
                    .uncenter()
                    .light(light)
                    .overlay(overlay)
                    .renderInto(poseStack, buffer);
            }

            if (!attributes.driven()) {
                continue;
            }

            CachedBuffers.partial(TruckBogeyPartials.DIFFERENTIAL, Blocks.AIR.defaultBlockState())
                .translate(-0.5f, 0, axleOffset - 0.5f)
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);
        }
    }
}
