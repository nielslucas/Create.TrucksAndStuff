package net.forshen.createtrucksandstuff.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WorkProgressTest {
    private final WorkProgress progress = new WorkProgress();

    @Test
    void speedIsThatOfTheMechanicalPress() {
        assertEquals(0, WorkProgress.ticksPerTick(0));
        assertEquals(1, WorkProgress.ticksPerTick(1));
        assertEquals(30, WorkProgress.ticksPerTick(256));
        assertEquals(30, WorkProgress.ticksPerTick(-256));
        assertEquals(60, WorkProgress.ticksPerTick(512));
    }

    @Test
    void isDoneAfterItsDuration() {
        progress.start(240);
        cut(512, 3);

        assertFalse(progress.isDone());

        cut(512, 1);

        assertTrue(progress.isDone());
        assertEquals(1, progress.share(0));
    }

    @Test
    void standingStillDropsTheCut() {
        progress.start(240);
        cut(0, 1);

        assertFalse(progress.isRunning());
    }

    // how a client takes over the job of the server
    @Test
    void goesOnFromTheGivenProgress() {
        progress.resume(240, 200);

        assertEquals(200, progress.progress());

        cut(512, 1);

        assertTrue(progress.isDone());
    }

    private void cut(float speed, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            progress.tick(speed);
        }
    }
}
