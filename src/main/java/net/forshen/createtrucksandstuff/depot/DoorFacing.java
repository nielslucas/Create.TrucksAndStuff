package net.forshen.createtrucksandstuff.depot;

/** The side of a truck depot that has its garage door: the side that faces the depot's track target. */
public enum DoorFacing {
    NORTH(180f),
    EAST(90f),
    SOUTH(0f),
    WEST(270f);

    /** How far a door model drawn facing south is turned around the block's centre to face this side. */
    private final float yRotDegrees;

    DoorFacing(float yRotDegrees) {
        this.yRotDegrees = yRotDegrees;
    }

    /** The side facing a target that lies (offsetX, offsetZ) blocks away; a tie goes to the x axis, so it never flickers. */
    public static DoorFacing towards(int offsetX, int offsetZ) {
        if (Math.abs(offsetX) >= Math.abs(offsetZ)) {
            return offsetX > 0 ? EAST : WEST;
        }

        return offsetZ > 0 ? SOUTH : NORTH;
    }

    public float yRotDegrees() {
        return yRotDegrees;
    }

    /** 0 = door closed, 1 = fully rolled up, from the station flag's value. */
    public static float doorOpenness(float flagValue) {
        return Math.max(0f, Math.min(1f, flagValue));
    }
}
