package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.bogey.AxleRoadPoints;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleRoad;
import net.forshen.createtrucksandstuff.ground.TruckMud;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create follows two points of the road per bogey. A truck bogey with independent suspension needs one more than it
 * has axles, so they are looked up right after Create worked out the bogey's own angles for this tick. In mud the
 * bogey tilts toward its deeper end, and on a slope it tilts like the road where its fixed axle really stands.
 */
@Mixin(value = CarriageBogey.class, remap = false)
public abstract class CarriageBogeyRoadMixin implements AxleRoadPoints.Holder {
    @Unique
    private AxleRoadPoints createTrucksAndStuff$roadPoints;

    @Override
    public AxleRoadPoints createTrucksAndStuff$roadPoints() {
        if (createTrucksAndStuff$roadPoints == null) {
            createTrucksAndStuff$roadPoints = new AxleRoadPoints();
        }

        return createTrucksAndStuff$roadPoints;
    }

    @Inject(method = "updateAngles", at = @At("TAIL"))
    private void createTrucksAndStuff$lookUpRoad(CarriageContraptionEntity entity, double distanceMoved,
        CallbackInfo callback) {
        CarriageBogey bogey = (CarriageBogey) (Object) this;

        if (bogey.getStyle() != TruckBogeyStyles.TRUCK) {
            return;
        }

        createTrucksAndStuff$roadPoints().tick(bogey, entity);
    }

    /** Create sets the wheel angle, the pitch and the yaw, in that order. */
    @ModifyArg(method = "updateAngles", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/createmod/catnip/animation/LerpedFloat;setValue(D)V"))
    private double createTrucksAndStuff$tilt(double pitch,
        @Local(argsOnly = true) CarriageContraptionEntity entity) {
        CarriageBogey bogey = (CarriageBogey) (Object) this;
        double[] depths = TruckMud.pointDepths(bogey, entity.level());
        FixedAxleRoad axleRoad = ((FixedAxleRoad.Holder) bogey).createTrucksAndStuff$fixedAxleRoad();
        // Create follows a point a block ahead of the middle and one behind it
        double rise = axleRoad.rise(1) - axleRoad.rise(-1) - (depths[0] - depths[1]);

        if (rise == 0) {
            return pitch;
        }

        Vec3 leading = bogey.leading().getPosition(bogey.carriage.train.graph);
        Vec3 trailing = bogey.trailing().getPosition(bogey.carriage.train.graph);
        double distance = Math.hypot(leading.x - trailing.x, leading.z - trailing.z);

        return Math.toDegrees(Math.atan(Math.tan(Math.toRadians(pitch)) + rise / distance));
    }
}
