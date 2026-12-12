package net.forshen.createtrucksandstuff.bogey;

/**
 * The steering angle of a truck bogey relative to its body, and the hand-over of that angle from the carriage
 * renderer to the truck bogey renderer. Pure Java so it can be unit tested.
 */
public final class TruckSteering {
    public static final float MAX_ANGLE = 40f;

    private static final ThreadLocal<Float> OFFERED_ANGLE = ThreadLocal.withInitial(() -> 0f);

    private TruckSteering() {
    }

    /** The body's direction in Create's bogey-yaw convention. */
    public static float bodyYaw(float viewYRot) {
        return viewYRot + 90;
    }

    /** How far the bogey is turned away from the body, folded to -90..90 and limited to {@link #MAX_ANGLE}. */
    public static float steeringAngle(float bogeyYaw, float viewYRot) {
        float difference = wrapDegrees(bogeyYaw - bodyYaw(viewYRot));

        if (difference > 90) {
            difference -= 180;
        }

        if (difference < -90) {
            difference += 180;
        }

        return Math.max(-MAX_ANGLE, Math.min(MAX_ANGLE, difference));
    }

    /** Records the angle for the next truck bogey drawn on this thread. */
    public static void offer(float angle) {
        OFFERED_ANGLE.set(angle);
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
