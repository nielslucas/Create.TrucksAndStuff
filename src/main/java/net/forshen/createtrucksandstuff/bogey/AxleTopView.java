package net.forshen.createtrucksandstuff.bogey;

import java.util.ArrayList;
import java.util.List;

/**
 * The top view of an axle set for the axle screen, as plain rectangles in a box (in GUI pixels). The truck drives
 * up and down in the box. The screen draws the parts in list order, so tyres come after the axle bars.
 */
public final class AxleTopView {
    private AxleTopView() {
    }

    public enum Part { FRAME, AXLE, TYRE, DIFFERENTIAL }

    public record Rect(int x, int y, int width, int height, Part part) {
    }

    /** Four axles fit under each other with 3 px between their tyres; fewer axles keep that size and centre. */
    private static final int TYRE_GAP = 3;
    private static final int FRAME_WIDTH = 4;
    private static final int DIFFERENTIAL_SIZE = 6;

    public static List<Rect> layout(AxleAttributes attributes, int width, int height) {
        List<Rect> rects = new ArrayList<>();
        int pitch = height / AxleAttributes.MAX_AXLES;
        int tyreHeight = pitch - TYRE_GAP;
        int tyreWidth = width / 8;
        int halfAxle = width * 5 / 24;
        int centreX = width / 2;
        int totalHeight = (attributes.axles() - 1) * pitch + tyreHeight;
        int startY = (height - totalHeight) / 2;

        rects.add(new Rect(centreX - FRAME_WIDTH / 2, startY, FRAME_WIDTH, totalHeight, Part.FRAME));

        for (int axleIndex = 0; axleIndex < attributes.axles(); axleIndex++) {
            int tyreY = startY + axleIndex * pitch;
            int axleY = tyreY + tyreHeight / 2;

            rects.add(new Rect(centreX - halfAxle, axleY - 1, halfAxle * 2, 2, Part.AXLE));
            rects.add(new Rect(centreX - halfAxle - tyreWidth, tyreY, tyreWidth, tyreHeight, Part.TYRE));
            rects.add(new Rect(centreX + halfAxle, tyreY, tyreWidth, tyreHeight, Part.TYRE));

            if (attributes.twinTyres()) {
                rects.add(new Rect(centreX - halfAxle - tyreWidth * 2 - 1, tyreY, tyreWidth, tyreHeight, Part.TYRE));
                rects.add(new Rect(centreX + halfAxle + tyreWidth + 1, tyreY, tyreWidth, tyreHeight, Part.TYRE));
            }

            if (attributes.driven()) {
                rects.add(new Rect(centreX - DIFFERENTIAL_SIZE / 2, axleY - DIFFERENTIAL_SIZE / 2,
                    DIFFERENTIAL_SIZE, DIFFERENTIAL_SIZE, Part.DIFFERENTIAL));
            }
        }

        return rects;
    }
}
