package net.forshen.createtrucksandstuff.depot;

/** The side of a truck depot that has its garage door and barrier: the side that faces the depot's track target. */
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

    /**
     * How far the barrier arm is turned around its hinge, from the station flag's value: 0 = down across the door,
     * -90 = straight up (the arm lies towards -x, so turning it up is a negative turn around z).
     */
    public static float armAngleDegrees(float flagValue) {
        return -90f * Math.max(0f, Math.min(1f, flagValue));
    }
}
