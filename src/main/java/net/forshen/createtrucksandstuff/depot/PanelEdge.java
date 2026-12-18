package net.forshen.createtrucksandstuff.depot;

/**
 * Where a click lands on a block face: in its middle, or in the outer 4 px of one of its four edges. The face is given
 * as two coordinates along it (0 to 1); in a corner the closer edge wins.
 */
public enum PanelEdge {
    MIDDLE, FIRST_LOW, FIRST_HIGH, SECOND_LOW, SECOND_HIGH;

    private static final double EDGE_WIDTH = 4 / 16.0;

    public static PanelEdge of(double first, double second) {
        double firstDistance = Math.min(first, 1 - first);
        double secondDistance = Math.min(second, 1 - second);

        if (Math.min(firstDistance, secondDistance) >= EDGE_WIDTH) {
            return MIDDLE;
        }

        if (firstDistance <= secondDistance) {
            return first < 0.5 ? FIRST_LOW : FIRST_HIGH;
        }

        return second < 0.5 ? SECOND_LOW : SECOND_HIGH;
    }
}
