package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The top view in the axle screen is a few rectangles: one per frame bar, axle bar, tyre and differential. */
class AxleTopViewTest {
    private static final int WIDTH = 48;
    private static final int HEIGHT = 60;

    private static long count(List<AxleTopView.Rect> rects, AxleTopView.Part part) {
        return rects.stream().filter(rect -> rect.part() == part).count();
    }

    @Test
    void countsMatchTheAttributes() {
        List<AxleTopView.Rect> single = AxleTopView.layout(new AxleAttributes(1, false, false, false, true, false), WIDTH, HEIGHT);
        List<AxleTopView.Rect> full = AxleTopView.layout(new AxleAttributes(4, true, false, true, true, false), WIDTH, HEIGHT);

        assertEquals(2, count(single, AxleTopView.Part.TYRE));
        assertEquals(1, count(single, AxleTopView.Part.AXLE));
        assertEquals(0, count(single, AxleTopView.Part.DIFFERENTIAL));
        assertEquals(16, count(full, AxleTopView.Part.TYRE));
        assertEquals(4, count(full, AxleTopView.Part.AXLE));
        assertEquals(4, count(full, AxleTopView.Part.DIFFERENTIAL));
        assertEquals(1, count(single, AxleTopView.Part.FRAME));
        assertEquals(1, count(full, AxleTopView.Part.FRAME));
    }

    @Test
    void everythingFitsInTheBox() {
        for (int axles = AxleAttributes.MIN_AXLES; axles <= AxleAttributes.MAX_AXLES; axles++) {
            for (boolean twinTyres : new boolean[] {false, true}) {
                for (boolean driven : new boolean[] {false, true}) {
                    for (AxleTopView.Rect rect : AxleTopView.layout(new AxleAttributes(axles, twinTyres, false, driven, true, false), WIDTH, HEIGHT)) {
                        assertTrue(rect.x() >= 0 && rect.y() >= 0, rect.toString());
                        assertTrue(rect.x() + rect.width() <= WIDTH, rect.toString());
                        assertTrue(rect.y() + rect.height() <= HEIGHT, rect.toString());
                        assertTrue(rect.width() > 0 && rect.height() > 0, rect.toString());
                    }
                }
            }
        }
    }

    @Test
    void tyresDoNotOverlap() {
        List<AxleTopView.Rect> tyres = AxleTopView.layout(new AxleAttributes(4, true, false, true, true, false), WIDTH, HEIGHT).stream()
            .filter(rect -> rect.part() == AxleTopView.Part.TYRE)
            .toList();

        for (int first = 0; first < tyres.size(); first++) {
            for (int second = first + 1; second < tyres.size(); second++) {
                AxleTopView.Rect one = tyres.get(first);
                AxleTopView.Rect other = tyres.get(second);
                boolean apart = one.x() + one.width() <= other.x() || other.x() + other.width() <= one.x()
                    || one.y() + one.height() <= other.y() || other.y() + other.height() <= one.y();

                assertTrue(apart, one + " overlaps " + other);
            }
        }
    }

    @Test
    void twinTyresAreWiderThanSingleTyres() {
        int single = widest(AxleTopView.layout(new AxleAttributes(1, false, false, false, true, false), WIDTH, HEIGHT));
        int twin = widest(AxleTopView.layout(new AxleAttributes(1, true, false, false, true, false), WIDTH, HEIGHT));

        assertFalse(single >= twin);
    }

    private static int widest(List<AxleTopView.Rect> rects) {
        return rects.stream().mapToInt(rect -> rect.x() + rect.width()).max().orElseThrow();
    }
}
