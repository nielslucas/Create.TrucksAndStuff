package net.forshen.createtrucksandstuff.steering;

/**
 * Pure numbers for the dashboard steering wheel, throttle lever and speedometer needle of a truck.
 * No Minecraft types, so the renderer can use these directly and they can be unit tested.
 */
public final class SteeringWheelPose {
    /** How far the steering wheel turns per degree of the front wheels. */
    public static final float STEERING_RATIO = 3f;

    /** Needle angle at full scale, measured from the needle's rest position. */
    public static final float NEEDLE_FULL_SCALE_DEGREES = 270f;

    /** How far the throttle lever swings from its centre position. */
    public static final float LEVER_TRAVEL_DEGREES = 30f;

    /** Which bogey of the carriage the steering wheel follows. */
    public enum Front {
        LEADING,
        TRAILING,
        NONE
    }

    private SteeringWheelPose() {
    }

    /**
     * Picks the bogey that steers the wheel: the leading one when the block faces along the carriage
     * and is not inverted, the trailing one when inverted, and none when the block is sideways or
     * the carriage has only one bogey.
     */
    public static Front front(boolean facesAlongCarriage, boolean inverted, boolean onTwoBogeys) {
        if (!facesAlongCarriage || !onTwoBogeys) {
            return Front.NONE;
        }

        return inverted ? Front.TRAILING : Front.LEADING;
    }

    /**
     * Rotation of the steering wheel in degrees, for a front axle angle in degrees. The wheel stays
     * straight when there is no steering front axle.
     */
    public static float wheelDegrees(float steeringAngle, boolean frontAxleSteers) {
        if (!frontAxleSteers) {
            return 0f;
        }

        return steeringAngle * STEERING_RATIO;
    }

    /**
     * Where the throttle lever should go: 1 while forward is held, -1 while back is held, 0 when
     * neither or both are held, and centred when nobody drives.
     */
    public static float leverTarget(boolean driving, boolean forwardHeld, boolean backHeld) {
        if (!driving || forwardHeld == backHeld) {
            return 0f;
        }

        return forwardHeld ? 1f : -1f;
    }

    /**
     * Speedometer needle position as a fraction from 0 to 1 of the top speed. Uses the absolute
     * speed and clamps at full scale; rests at 0 when there is no top speed.
     */
    public static float needleFraction(double speed, double topSpeed) {
        if (topSpeed <= 0) {
            return 0f;
        }

        return (float) Math.min(1.0, Math.abs(speed) / topSpeed);
    }
}
