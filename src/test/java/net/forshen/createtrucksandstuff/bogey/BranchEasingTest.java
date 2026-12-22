package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.forshen.createtrucksandstuff.bogey.AxleRoad.Point;
import org.junit.jupiter.api.Test;

/** An axle that aimed at the wrong branch of a junction slides to the right one instead of jumping. */
class BranchEasingTest {
    private static final Point ORIGIN = new Point(0, 0, 0);
    private static final double TOLERANCE = 0.0001;

    @Test
    void withoutAStartNothingMoves() {
        assertEquals(new Point(1, 2, 3), new BranchEasing().apply(new Point(1, 2, 3)));
    }

    @Test
    void theOffsetShrinksEveryTick() {
        BranchEasing easing = new BranchEasing();

        easing.start(new Point(1, 0, 0), ORIGIN);

        assertEquals(0.7, easing.apply(ORIGIN).x(), TOLERANCE);
        assertEquals(0.49, easing.apply(ORIGIN).x(), TOLERANCE);
        assertEquals(0.343, easing.apply(ORIGIN).x(), TOLERANCE);
    }

    @Test
    void theOffsetEndsAtZero() {
        BranchEasing easing = new BranchEasing();
        Point point = ORIGIN;

        easing.start(new Point(1, 0, 0), ORIGIN);

        for (int tick = 0; tick < 15; tick++) {
            point = easing.apply(ORIGIN);
        }

        assertEquals(ORIGIN, point);
    }
}
