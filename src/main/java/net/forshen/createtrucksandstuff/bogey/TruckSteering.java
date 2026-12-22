package net.forshen.createtrucksandstuff.bogey;

import java.util.List;

/**
 * The steering angle of a truck bogey relative to its body, and the hand-over of that angle and of the axle poses from
 * the carriage renderer to the truck bogey renderer. Pure Java so it can be unit tested.
 */
public final class TruckSteering {
    public static final float MAX_ANGLE = 40f;

    private static final ThreadLocal<Float> OFFERED_ANGLE = ThreadLocal.withInitial(() -> 0f);
    private static final ThreadLocal<List<AxlePose>> OFFERED_AXLES = ThreadLocal.withInitial(List::of);

    private TruckSteering() {
    }

    /** The body's direction in Create's bogey-yaw convention. */
    public static float bodyYaw(float viewYRot) {
        return viewYRot + 90;
    }

    /**
     * How far the bogey is turned away from the body, folded to -90..90 and limited to {@link #MAX_ANGLE}. The fold is
     * defensive: Create keeps a bogey's points in train order, so a bogey is never 180 degrees off its body, but if
     * one ever were, it would keep its own frame and steer by the small angle.
     */
    public static float steeringAngle(float bogeyYaw, float viewYRot) {
        return Math.max(-MAX_ANGLE, Math.min(MAX_ANGLE, foldedDifference(bogeyYaw, viewYRot)));
    }

    /**
     * The yaw to draw the bogey with: the body-facing yaw nearest to the bogey's own yaw. Always the body yaw (mod
     * 360), except for a bogey 180 degrees off its body, which keeps its own frame.
     */
    public static float poseYaw(float bogeyYaw, float viewYRot) {
        return bogeyYaw - foldedDifference(bogeyYaw, viewYRot);
    }

    private static float foldedDifference(float bogeyYaw, float viewYRot) {
        float difference = wrapDegrees(bogeyYaw - bodyYaw(viewYRot));

        if (difference > 90) {
            difference -= 180;
        }

        if (difference < -90) {
            difference += 180;
        }

        return difference;
    }

    /** Records the angle for the next truck bogey drawn on this thread, and drops axle poses left from another one. */
    public static void offer(float angle) {
        OFFERED_AXLES.remove();
        OFFERED_ANGLE.set(angle);
    }

    /** Records a pose per axle for the next truck bogey drawn on this thread; call it after {@link #offer}. */
    public static void offerAxles(List<AxlePose> poses) {
        OFFERED_AXLES.set(poses);
    }

    /**
     * The poses to draw a bogey with these attributes with, front first; clears what was offered. Without poses for this
     * number of axles they stand as one stiff whole. A fixed axle never steers.
     */
    public static List<AxlePose> takeAxles(AxleAttributes attributes) {
        List<AxlePose> offeredAxles = OFFERED_AXLES.get();
        float offeredAngle = take();

        OFFERED_AXLES.remove();

        if (offeredAxles.size() != attributes.axles()) {
            return AxlePose.rigid(attributes.axleOffsets(), attributes.steering() ? offeredAngle : 0);
        }

        if (attributes.steering()) {
            return offeredAxles;
        }

        return offeredAxles.stream()
            .map(pose -> pose.withSteeringAngle(0))
            .toList();
    }

    /** Returns the offered angle and clears it; 0 when nothing was offered on this thread. */
    public static float take() {
        float angle = OFFERED_ANGLE.get();

        OFFERED_ANGLE.set(0f);

        return angle;
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360;

        if (wrapped >= 180) {
            wrapped -= 360;
        }

        if (wrapped < -180) {
            wrapped += 360;
        }

        return wrapped;
    }
}
