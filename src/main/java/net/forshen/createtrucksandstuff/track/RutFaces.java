package net.forshen.createtrucksandstuff.track;

import java.util.ArrayList;
import java.util.List;

/**
 * Picks the faces a road block shows: its model holds every rut in dirt and in mud, and each rut shows the one of the
 * ground it lies on. Pure logic: no Minecraft types.
 */
public final class RutFaces {
    /** A face with the place of its middle, in blocks from the corner of the road block. */
    public record Face<T>(T face, double middleX, double middleZ, boolean isMud) {
        private double squaredDistance(Face<T> other) {
            double distanceX = middleX - other.middleX;
            double distanceZ = middleZ - other.middleZ;

            return distanceX * distanceX + distanceZ * distanceZ;
        }
    }

    /** Whether the ground is mud, in blocks from the road block. */
    @FunctionalInterface
    public interface Ground {
        boolean isMud(int x, int z);
    }

    private RutFaces() {
    }

    /**
     * The faces to show. A dirt rut is one face, and the ground under its middle counts for the whole rut; the mud
     * faces belong to the nearest one. A model without mud faces stays as it is.
     */
    public static <T> List<T> onGround(List<Face<T>> faces, Ground ground) {
        List<Face<T>> ruts = faces.stream().filter(face -> !face.isMud).toList();
        boolean hasMudFaces = ruts.size() < faces.size();
        List<T> shown = new ArrayList<>();

        for (Face<T> face : faces) {
            Face<T> rut = face.isMud ? nearest(ruts, face) : face;
            boolean isOnMud = hasMudFaces
                && ground.isMud((int) Math.floor(rut.middleX), (int) Math.floor(rut.middleZ));

            if (face.isMud == isOnMud) {
                shown.add(face.face);
            }
        }

        return shown;
    }

    private static <T> Face<T> nearest(List<Face<T>> ruts, Face<T> face) {
        Face<T> nearest = face;
        double smallest = Double.MAX_VALUE;

        for (Face<T> rut : ruts) {
            double distance = rut.squaredDistance(face);

            if (distance < smallest) {
                nearest = rut;
                smallest = distance;
            }
        }

        return nearest;
    }
}
