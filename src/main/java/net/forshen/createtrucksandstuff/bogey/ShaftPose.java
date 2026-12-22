package net.forshen.createtrucksandstuff.bogey;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the drive shaft between two neighbouring axles is drawn: its middle (model y and z, in blocks), its slope in
 * degrees (positive with the front up) and its length in blocks. Pure Java so it can be unit tested.
 */
public record ShaftPose(float y, float z, float slope, float length) {
    /** An axle's half of the shaft ends this far from the axle: there the differential's nose stops. */
    private static final float END_DISTANCE = 0.5f;

    /** The shafts that join each two neighbouring axles, front first. */
    public static List<ShaftPose> between(List<AxlePose> poses, float shaftHeight) {
        List<ShaftPose> shafts = new ArrayList<>();

        for (int index = 0; index + 1 < poses.size(); index++) {
            End front = End.of(poses.get(index), shaftHeight, END_DISTANCE);
            End rear = End.of(poses.get(index + 1), shaftHeight, -END_DISTANCE);
            double rise = front.y - rear.y;
            double run = rear.z - front.z;

            shafts.add(new ShaftPose((float) (front.y + rear.y) / 2, (float) (front.z + rear.z) / 2,
                (float) Math.toDegrees(Math.atan2(rise, run)), (float) Math.hypot(rise, run)));
        }

        return shafts;
    }

    private record End(double y, double z) {
        /** The point at this height and z in the axle's own model, after the axle is moved and tilted. */
        static End of(AxlePose pose, float modelY, float modelZ) {
            double slope = Math.toRadians(pose.slope());
            double abovePivot = modelY - AxlePose.PIVOT_Y;

            return new End(
                pose.height() + AxlePose.PIVOT_Y + abovePivot * Math.cos(slope) - modelZ * Math.sin(slope),
                -pose.forward() + abovePivot * Math.sin(slope) + modelZ * Math.cos(slope));
        }
    }
}
