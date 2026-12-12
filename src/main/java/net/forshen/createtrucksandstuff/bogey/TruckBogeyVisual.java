package net.forshen.createtrucksandstuff.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.bogey.BogeyVisual;
import com.simibubi.create.foundation.render.SpecialModels;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/** Draws a truck bogey with Flywheel; the same placement as {@link TruckBogeyRenderer}. */
public final class TruckBogeyVisual implements BogeyVisual {
    private final float[] axleOffsets;
    private final float[] shaftOffsets;
    private final TransformedInstance[] frames;
    private final TransformedInstance[] wheels;
    private final TransformedInstance[] shafts;
    private final TransformedInstance[] differentials;

    public TruckBogeyVisual(VisualizationContext context, PartialModel frameModel, PartialModel wheelsModel,
                            boolean driven, float... axleOffsets) {
        this.axleOffsets = axleOffsets;
        shaftOffsets = TruckBogeyRenderer.shaftOffsets(axleOffsets);
        frames = createInstances(context, frameModel, axleOffsets.length);
        wheels = createInstances(context, wheelsModel, axleOffsets.length);
        shafts = createInstances(context, TruckBogeyPartials.DRIVE_SHAFT, shaftOffsets.length);
        differentials = createInstances(context, TruckBogeyPartials.DIFFERENTIAL, driven ? axleOffsets.length : 0);
    }

    private static TransformedInstance[] createInstances(VisualizationContext context, PartialModel model, int count) {
        TransformedInstance[] instances = new TransformedInstance[count];

        for (int index = 0; index < count; index++) {
            instances[index] = context.instancerProvider()
                .instancer(InstanceTypes.TRANSFORMED, SpecialModels.smoothLit(model))
                .createInstance();
        }

        return instances;
    }

    @Override
    public void update(CompoundTag bogeyData, float wheelAngle, PoseStack poseStack) {
        for (int shaftIndex = 0; shaftIndex < shafts.length; shaftIndex++) {
            shafts[shaftIndex].setTransform(poseStack)
                .translate(0, TruckBogeyRenderer.DRIVE_SHAFT_CENTRE_Y, shaftOffsets[shaftIndex])
                .rotateZDegrees(wheelAngle * TruckBogeyRenderer.DIFFERENTIAL_RATIO)
                .translate(-0.5f, -TruckBogeyRenderer.DRIVE_SHAFT_CENTRE_Y, -0.5f)
                .setChanged();
        }

        for (int axleIndex = 0; axleIndex < axleOffsets.length; axleIndex++) {
            frames[axleIndex].setTransform(poseStack)
                .translate(-0.5f, 0, axleOffsets[axleIndex] - 0.5f)
                .setChanged();
            wheels[axleIndex].setTransform(poseStack)
                .translate(-0.5f, TruckBogeyRenderer.WHEEL_CENTRE_Y - 0.5f, axleOffsets[axleIndex] - 0.5f)
                .center()
                .rotateXDegrees(wheelAngle)
                .uncenter()
                .setChanged();
        }

        for (int axleIndex = 0; axleIndex < differentials.length; axleIndex++) {
            differentials[axleIndex].setTransform(poseStack)
                .translate(-0.5f, 0, axleOffsets[axleIndex] - 0.5f)
                .setChanged();
        }
    }

    @Override
    public void hide() {
        allInstances().forEach(instance -> instance.setZeroTransform().setChanged());
    }

    @Override
    public void updateLight(int packedLight) {
        allInstances().forEach(instance -> instance.light(packedLight).setChanged());
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        allInstances().forEach(consumer);
    }

    @Override
    public void delete() {
        allInstances().forEach(TransformedInstance::delete);
    }

    private List<TransformedInstance> allInstances() {
        List<TransformedInstance> instances = new ArrayList<>();

        instances.addAll(List.of(frames));
        instances.addAll(List.of(wheels));
        instances.addAll(List.of(shafts));
        instances.addAll(List.of(differentials));

        return instances;
    }
}
