package net.forshen.createtrucksandstuff.waterjet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeadStrokeTest {
    private static final float CLOSE = 0.001F;

    @Test
    void startsAndEndsUpInTheMiddle() {
        for (float share : new float[] {0, 1}) {
            assertEquals(0, HeadStroke.drop(share), CLOSE);
            assertEquals(0, HeadStroke.slide(share), CLOSE);
            assertFalse(HeadStroke.isDown(share));
        }
    }

    @Test
    void isDownHalfway() {
        assertEquals(1, HeadStroke.drop(0.5F), CLOSE);
        assertTrue(HeadStroke.isDown(0.5F));
    }

    @Test
    void slidesOnlyWhileItIsDown() {
        for (float share = 0; share <= 1; share += 0.01F) {
            if (!HeadStroke.isDown(share)) {
                assertEquals(0, HeadStroke.slide(share), CLOSE);
            }
        }
    }

    @Test
    void slidesToBothSides() {
        float leftmost = 0;
        float rightmost = 0;

        for (float share = 0; share <= 1; share += 0.01F) {
            leftmost = Math.min(leftmost, HeadStroke.slide(share));
            rightmost = Math.max(rightmost, HeadStroke.slide(share));
        }

        assertEquals(-1, leftmost, 0.01F);
        assertEquals(1, rightmost, 0.01F);
    }

    @Test
    void neverJumps() {
        for (float share = 0; share < 1; share += 0.01F) {
            assertEquals(HeadStroke.drop(share), HeadStroke.drop(share + 0.01F), 0.1F);
            assertEquals(HeadStroke.slide(share), HeadStroke.slide(share + 0.01F), 0.25F);
        }
    }
}
