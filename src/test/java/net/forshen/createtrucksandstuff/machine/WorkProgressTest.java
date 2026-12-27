package net.forshen.createtrucksandstuff.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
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
        progress.start("item", 240);
        cut(512, 3);

        assertFalse(progress.isDone());

        cut(512, 1);

        assertTrue(progress.isDone());
        assertEquals(1, progress.share(0));
    }

    @Test
    void standingStillDropsTheCut() {
        progress.start("item", 240);
        cut(0, 1);

        assertFalse(progress.isRunning());
    }

    @Test
    void anotherItemIsNotThisCut() {
        List<String> item = List.of("casing");
        List<String> swapped = List.copyOf(new ArrayList<>(item));

        progress.start(item, 240);

        assertEquals(item, swapped);
        assertTrue(progress.isFor(item));
        assertFalse(progress.isFor(swapped));
    }

    @Test
    void anItemThatIsGoneDropsTheCut() {
        progress.start("item", 240);
        progress.tick(64);
        progress.tick(64);

        assertTrue(progress.isRunning());

        progress.tick(64);

        assertFalse(progress.isRunning());
        assertFalse(progress.isFor("item"));
    }

    @Test
    void aVisitedItemKeepsTheCut() {
        progress.start("item", 240);
        cut(64, 10);

        assertTrue(progress.isRunning());
    }

    // how a client takes over the job of the server
    @Test
    void goesOnFromTheGivenProgress() {
        progress.resume("item", 240, 200);

        assertEquals(200, progress.progress());

        cut(512, 1);

        assertTrue(progress.isDone());
    }

    private void cut(float speed, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            progress.visited();
            progress.tick(speed);
        }
    }
}
