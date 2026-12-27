package net.forshen.createtrucksandstuff.bogey;

import java.util.ArrayList;
import java.util.List;

/**
 * Where one axle of a truck bogey is drawn, relative to the middle of the bogey and the direction of the truck body.
 * Pure Java so it can be unit tested.
 *
 * @param forward blocks towards the front of the truck
 * @param height blocks up
 * @param slope degrees, positive with the front up
 * @param steeringAngle degrees the wheels turn away from the body
 */
public record AxlePose(float forward, float height, float slope, float steeringAngle) {
    /** The point above the model's origin that an axle tilts around, the same as where Create tilts a whole bogey. */
    public static final float PIVOT_Y = 1 + 1 / 128f;

    /** The axles as one stiff whole: in a row at their offsets (model z, so the front is negative). */
    public static List<AxlePose> rigid(float[] axleOffsets, float steeringAngle) {
        List<AxlePose> poses = new ArrayList<>();

        for (float axleOffset : axleOffsets) {
            poses.add(new AxlePose(-axleOffset, 0, 0, steeringAngle));
        }

        return poses;
    }

    /** The poses between the previous and the current tick; without a previous pose for each axle, the current ones. */
    public static List<AxlePose> blend(List<AxlePose> previous, List<AxlePose> current, float partialTicks) {
        if (previous.size() != current.size()) {
            return current;
        }

        List<AxlePose> poses = new ArrayList<>();

        for (int index = 0; index < current.size(); index++) {
            AxlePose from = previous.get(index);
            AxlePose to = current.get(index);

            poses.add(new AxlePose(blend(from.forward, to.forward, partialTicks),
                blend(from.height, to.height, partialTicks), blend(from.slope, to.slope, partialTicks),
                blend(from.steeringAngle, to.steeringAngle, partialTicks)));
        }

        return poses;
    }

    private static float blend(float from, float to, float partialTicks) {
        return from + (to - from) * partialTicks;
    }

    public AxlePose withSteeringAngle(float steeringAngle) {
        return new AxlePose(forward, height, slope, steeringAngle);
    }
}
