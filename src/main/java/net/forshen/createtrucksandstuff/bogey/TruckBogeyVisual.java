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
 * Draws a truck bogey with Flywheel; the same placement as {@link TruckBogeyRenderer}: the frames face the body, and
 * the wheels of a steering axle turn around their pivots by the steering angle. The axle's attributes can
 * change while it stands in the world, so the instances are rebuilt when the bogey data no longer matches the
 * attributes they were made for.
 */
public final class TruckBogeyVisual implements BogeyVisual {
    private final VisualizationContext context;
    private AxleAttributes builtFor;
    private float[] axleOffsets;
    private float[] shaftOffsets;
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
        axleOffsets = attributes.axleOffsets();
        shaftOffsets = TruckBogeyRenderer.shaftOffsets(axleOffsets);
        frames = createInstances(TruckBogeyPartials.frame(attributes.twinTyres()), axleOffsets.length);
        leftWheels = createInstances(TruckBogeyPartials.wheel(attributes.twinTyres(), true), axleOffsets.length);
        rightWheels = createInstances(TruckBogeyPartials.wheel(attributes.twinTyres(), false), axleOffsets.length);
        shafts = createInstances(TruckBogeyPartials.DRIVE_SHAFT, shaftOffsets.length);
        differentials = createInstances(TruckBogeyPartials.DIFFERENTIAL, attributes.driven() ? axleOffsets.length : 0);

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
        // always taken, so an angle offered for this bogey never reaches another one
        float offeredAngle = TruckSteering.take();
        AxleAttributes attributes = AxleAttributesData.read(bogeyData);
        float steeringAngle = attributes.steering() ? offeredAngle : 0;

        if (!attributes.equals(builtFor)) {
            allInstances().forEach(TransformedInstance::delete);
            build(attributes);
        }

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

            for (boolean left : new boolean[] {true, false}) {
                TransformedInstance wheel = left ? leftWheels[axleIndex] : rightWheels[axleIndex];
                float pivotX = left ? TruckBogeyRenderer.LEFT_PIVOT_X : TruckBogeyRenderer.RIGHT_PIVOT_X;

                wheel.setTransform(poseStack)
                    .translate(-0.5f, TruckBogeyRenderer.WHEEL_CENTRE_Y - 0.5f, axleOffsets[axleIndex] - 0.5f)
                    .translate(pivotX, 0, TruckBogeyRenderer.PIVOT_Z)
                    .rotateYDegrees(steeringAngle)
                    .translate(-pivotX, 0, -TruckBogeyRenderer.PIVOT_Z)
                    .center()
                    .rotateXDegrees(wheelAngle)
                    .uncenter()
                    .setChanged();
            }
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
