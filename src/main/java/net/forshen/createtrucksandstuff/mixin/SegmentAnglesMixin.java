package net.forshen.createtrucksandstuff.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.BezierConnection.SegmentAngles;
import net.createmod.catnip.data.Couple;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A road bend is drawn as its own mesh (see TrackVisualMixin), so every rail and tie of Create's baked drawing of it
 * is hidden right after baking: both Create's renderer and its Flywheel visual read the baked arrays.
 */
@Mixin(value = SegmentAngles.class, remap = false)
public abstract class SegmentAnglesMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void createTrucksAndStuff$hide(BezierConnection connection, CallbackInfo callback) {
        if (!RoadSlopes.isRoad(connection)) {
            return;
        }

        SegmentAngles target = (SegmentAngles) (Object) this;
        Pose hidden = hiddenPose();

        for (int slot = 1; slot < target.length; slot++) {
            target.tieTransform[slot] = hidden;
            target.railTransforms[slot] = Couple.create(hidden, hidden);
        }
    }

    /** A uniform scale of zero draws nothing and keeps the normal matrix free of NaN. */
    private static Pose hiddenPose() {
        PoseStack poseStack = new PoseStack();

        poseStack.scale(0, 0, 0);

        return poseStack.last();
    }
}
