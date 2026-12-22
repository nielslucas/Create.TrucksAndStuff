package net.forshen.createtrucksandstuff.track.slope;

import com.simibubi.create.content.trains.track.BezierConnection;
import net.createmod.catnip.math.VecHelper;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Create's smooth curve of a bezier connection, computed here rather than through {@code getPosition}, which the
 * mixin turns stepped for road slopes.
 */
public final class RoadSlopes {
    private static final int SAMPLES_PER_BLOCK = 32;
    private static final int MINIMUM_SAMPLES = 64;
    /** From the middle of the road to the middle of a rut, in blocks; wider than Create's rails (0.965). */
    public static final double RAIL_OFFSET = 1.12125;

    private RoadSlopes() {
    }

    public static boolean isRoad(BezierConnection connection) {
        return connection.getMaterial().trackType == RoadTracks.ROAD;
    }

    /** Road track that goes up or down: the only connections that get steps. */
    public static boolean isSteppedSlope(BezierConnection connection) {
        return isRoad(connection) && connection.starts.getFirst().y != connection.starts.getSecond().y;
    }

    /** How many points a bend's curve is sampled at, for its stepped profile and its mesh alike. */
    public static int sampleCount(BezierConnection connection) {
        return Math.max(MINIMUM_SAMPLES, (int) Math.ceil(connection.getLength() * SAMPLES_PER_BLOCK));
    }

    public static @Nullable SteppedSlope build(BezierConnection connection) {
        if (!isSteppedSlope(connection)) {
            return null;
        }

        int samples = sampleCount(connection);
        double[] y = new double[samples];
        double[][] middle = new double[2][samples];
        double[][] firstRail = new double[2][samples];
        double[][] secondRail = new double[2][samples];

        for (int index = 0; index < samples; index++) {
            double t = index / (samples - 1.0);
            Vec3 position = smoothPosition(connection, t);
            Vec3 side = railSide(connection, t);

            y[index] = position.y;
            middle[0][index] = position.x;
            middle[1][index] = position.z;
            firstRail[0][index] = position.x + side.x;
            firstRail[1][index] = position.z + side.z;
            secondRail[0][index] = position.x - side.x;
            secondRail[1][index] = position.z - side.z;
        }

        return SteppedSlope.of(y, BlockPath.of(middle[0], middle[1]), BlockPath.of(firstRail[0], firstRail[1]),
            BlockPath.of(secondRail[0], secondRail[1]));
    }

    /**
     * From the middle of the road to the first rut at bezier {@code t} (the second rut is the other way):
     * sideways from the track's up direction, flat, by {@link #RAIL_OFFSET}.
     */
    public static Vec3 railSide(BezierConnection connection, double t) {
        Vec3 derivative = smoothDerivative(connection, t);
        Vec3 forward = new Vec3(derivative.x, 0, derivative.z).normalize();
        Vec3 firstFace = connection.normals.getFirst();
        Vec3 secondFace = connection.normals.getSecond();
        Vec3 face = firstFace.equals(secondFace) ? firstFace : VecHelper.slerp((float) t, firstFace, secondFace);

        return face.cross(forward)
            .normalize()
            .scale(RAIL_OFFSET);
    }

    /** The same point as Create's {@code BezierConnection.getPosition} without the steps. */
    public static Vec3 smoothPosition(BezierConnection connection, double t) {
        Vec3 start = connection.starts.getFirst();
        Vec3 end = connection.starts.getSecond();

        return VecHelper.bezier(start, end, handle(connection, start, true), handle(connection, end, false), (float) t);
    }

    public static Vec3 smoothDerivative(BezierConnection connection, double t) {
        Vec3 start = connection.starts.getFirst();
        Vec3 end = connection.starts.getSecond();

        return VecHelper.bezierDerivative(start, end, handle(connection, start, true), handle(connection, end, false),
            (float) t);
    }

    private static Vec3 handle(BezierConnection connection, Vec3 end, boolean first) {
        return connection.axes.get(first)
            .normalize()
            .scale(connection.getHandleLength())
            .add(end);
    }
}
