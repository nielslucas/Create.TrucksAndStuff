package net.forshen.createtrucksandstuff.fixedaxle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Where a fixed axle runs: on a straight road on it, in a bend inside it. */
class AxleLineTest {
    private static final double EXACT = 1e-9;
    private static final double BEND_RADIUS = 12;
    private static final double BEND_LENGTH = BEND_RADIUS * Math.PI / 2;

    /** A circle around (0, 0). */
    private static AxleLine.Road circle(double radius) {
        return distance -> new double[] {radius * Math.cos(distance / radius), radius * Math.sin(distance / radius)};
    }

    /** Along x up to 0, a quarter turn with its middle at (0, 12), then along z. Seen from a place on it. */
    private static AxleLine.Road bendFrom(double place) {
        return distance -> bend(place + distance);
    }

    private static double[] bend(double distance) {
        if (distance < 0) {
            return new double[] {distance, 0};
        }

        if (distance > BEND_LENGTH) {
            return new double[] {BEND_RADIUS, BEND_RADIUS + distance - BEND_LENGTH};
        }

        double angle = distance / BEND_RADIUS;

        return new double[] {BEND_RADIUS * Math.sin(angle), BEND_RADIUS * (1 - Math.cos(angle))};
    }

    private static double inwards(double radius, double size) {
        double[] place = AxleLine.place(circle(radius), size);

        return radius - Math.hypot(place[0], place[1]);
    }

    private static double distance(double[] first, double[] second) {
        return Math.hypot(first[0] - second[0], first[1] - second[1]);
    }

    @Test
    void straightRoadStaysPut() {
        AxleLine.Road road = distance -> new double[] {3 + 0.6 * distance, 7 + 0.8 * distance};

        assertArrayEquals(new double[] {3, 7}, AxleLine.place(road, 9.5), EXACT);
    }

    @Test
    void sizeZeroStaysOnTheRoad() {
        assertArrayEquals(new double[] {20, 0}, AxleLine.place(circle(20), 0), EXACT);
    }

    /** A trailer pulled round a circle ends up at the root of radius² - size². */
    @Test
    void cutsInLikeARealTrailer() {
        assertEquals(20 - Math.sqrt(20 * 20 - 5 * 5), inwards(20, 5), 0.05);
        assertEquals(16 - Math.sqrt(16 * 16 - 9.5 * 9.5), inwards(16, 9.5), 0.6);
    }

    @Test
    void sameInBothDirections() {
        AxleLine.Road there = bendFrom(4);
        AxleLine.Road back = distance -> there.at(-distance);

        assertArrayEquals(AxleLine.place(there, 9.5), AxleLine.place(back, 9.5), EXACT);
    }

    @Test
    void movesInWithoutJumps() {
        double[] previous = AxleLine.place(bendFrom(-30), 9.5);

        for (double place = -29.9; place < BEND_LENGTH + 30; place += 0.1) {
            double[] current = AxleLine.place(bendFrom(place), 9.5);

            assertTrue(distance(previous, current) < 0.15, "jump at " + place);
            previous = current;
        }
    }

    @Test
    void backOnTheRoadPastItsReach() {
        double past = BEND_LENGTH + AxleLine.reach(9.5) + 0.01;

        assertArrayEquals(bend(past), AxleLine.place(bendFrom(past), 9.5), EXACT);
        assertTrue(distance(bend(BEND_LENGTH / 2), AxleLine.place(bendFrom(BEND_LENGTH / 2), 9.5)) > 1);
    }
}
