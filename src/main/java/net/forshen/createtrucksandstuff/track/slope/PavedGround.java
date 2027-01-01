package net.forshen.createtrucksandstuff.track.slope;

/** The ground that has to lie under a stepped road slope. Pure logic: no Minecraft types. */
public final class PavedGround {
    private PavedGround() {
    }

    /**
     * The height of the whole block under the road in a block column, a half more when a slab lies on it. Create itself
     * rounds down, which leaves half a block of air under many steps.
     *
     * @param roadY the height of the smooth curve there, for a column beside the road
     */
    public static double blockHeight(SteppedSlope slope, int cellX, int cellZ, double roadY) {
        Double known = slope.knownCellHeight(cellX, cellZ);
        double top = known == null ? Math.round(roadY / SteppedSlope.STEP) * SteppedSlope.STEP : known;

        return top - 1;
    }
}
