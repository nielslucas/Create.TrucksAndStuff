package net.forshen.createtrucksandstuff.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.bogey.BogeyRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a truck bogey without Flywheel: per axle a frame piece, a wheel set and (when driven) a differential, and a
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

    private final PartialModel frame;
    private final PartialModel wheels;
    private final boolean driven;
    private final float[] axleOffsets;

    /**
     * A driven axle has a differential, where the drive shafts go in. The axle offsets are in blocks along the
     * direction of travel, 0 for an axle under the bogey's centre.
     */
    public TruckBogeyRenderer(PartialModel frame, PartialModel wheels, boolean driven, float... axleOffsets) {
        this.frame = frame;
        this.wheels = wheels;
        this.driven = driven;
        this.axleOffsets = axleOffsets;
    }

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
            CachedBuffers.partial(wheels, Blocks.AIR.defaultBlockState())
                .translate(-0.5f, WHEEL_CENTRE_Y - 0.5f, axleOffset - 0.5f)
                .center()
                .rotateXDegrees(wheelAngle)
                .uncenter()
                .light(light)
                .overlay(overlay)
                .renderInto(poseStack, buffer);

            if (!driven) {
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
