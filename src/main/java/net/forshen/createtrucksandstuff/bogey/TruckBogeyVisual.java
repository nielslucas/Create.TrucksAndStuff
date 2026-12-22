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

/**
 * Draws a truck bogey with Flywheel; the same placement as {@link TruckBogeyRenderer}: one {@link AxlePose} per
 * axle. The axle's attributes can change while it stands in the world, so the instances are rebuilt when the bogey data
 * no longer matches the attributes they were made for.
 */
public final class TruckBogeyVisual implements BogeyVisual {
    private final VisualizationContext context;
    private AxleAttributes builtFor;
    private TransformedInstance[] frames;
    private TransformedInstance[] leftWheels;
    private TransformedInstance[] rightWheels;
    private TransformedInstance[] shafts;
    private TransformedInstance[] differentials;
    /** The last light handed to {@link #updateLight}; -1 while none has come yet. */
    private int lastLight = -1;

    public TruckBogeyVisual(VisualizationContext context) {
        this.context = context;
        build(AxleAttributes.DEFAULT);
    }

    private void build(AxleAttributes attributes) {
        builtFor = attributes;
        frames = createInstances(TruckBogeyPartials.frame(attributes.twinTyres()), attributes.axles());
        leftWheels = createInstances(TruckBogeyPartials.wheel(attributes.twinTyres(), true), attributes.axles());
        rightWheels = createInstances(TruckBogeyPartials.wheel(attributes.twinTyres(), false), attributes.axles());
        shafts = createInstances(TruckBogeyPartials.DRIVE_SHAFT, attributes.axles() - 1);
        differentials = createInstances(TruckBogeyPartials.DIFFERENTIAL, attributes.driven() ? attributes.axles() : 0);

        if (lastLight == -1) {
            return;
        }

        allInstances().forEach(instance -> instance.light(lastLight).setChanged());
    }

    private TransformedInstance[] createInstances(PartialModel model, int count) {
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
        AxleAttributes attributes = AxleAttributesData.read(bogeyData);
        // always taken, so what is offered for this bogey never reaches another one
        List<AxlePose> axles = TruckSteering.takeAxles(attributes);
        List<ShaftPose> shaftPoses = ShaftPose.between(axles, TruckBogeyRenderer.DRIVE_SHAFT_CENTRE_Y);

        if (!attributes.equals(builtFor)) {
            allInstances().forEach(TransformedInstance::delete);
            build(attributes);
        }

        for (int shaftIndex = 0; shaftIndex < shafts.length; shaftIndex++) {
            TruckBogeyRenderer.placeShaft(shafts[shaftIndex].setTransform(poseStack), shaftPoses.get(shaftIndex),
                wheelAngle)
                .setChanged();
        }

        for (int axleIndex = 0; axleIndex < frames.length; axleIndex++) {
            AxlePose axle = axles.get(axleIndex);

            TruckBogeyRenderer.placeOnAxle(frames[axleIndex].setTransform(poseStack), axle)
                .setChanged();

            for (boolean left : TruckBogeyRenderer.SIDES) {
                TransformedInstance wheel = left ? leftWheels[axleIndex] : rightWheels[axleIndex];

                TruckBogeyRenderer.placeWheel(wheel.setTransform(poseStack), axle, left, wheelAngle)
                    .setChanged();
            }
        }

        for (int axleIndex = 0; axleIndex < differentials.length; axleIndex++) {
            TruckBogeyRenderer.placeOnAxle(differentials[axleIndex].setTransform(poseStack), axles.get(axleIndex))
                .setChanged();
        }
    }

    @Override
    public void hide() {
        allInstances().forEach(instance -> instance.setZeroTransform().setChanged());
    }

    @Override
    public void updateLight(int packedLight) {
        lastLight = packedLight;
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
        instances.addAll(List.of(leftWheels));
        instances.addAll(List.of(rightWheels));
        instances.addAll(List.of(shafts));
        instances.addAll(List.of(differentials));

        return instances;
    }
}
