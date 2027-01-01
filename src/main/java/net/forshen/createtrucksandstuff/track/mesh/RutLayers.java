package net.forshen.createtrucksandstuff.track.mesh;

/**
 * How far the ruts of fixed axles lie above the main ones, every line at its own height, or they would flicker where they
 * cross. Never below the main ruts: those already lie almost on the ground. Pure logic: no Minecraft types.
 */
public final class RutLayers {
    private static final double LAYER_HEIGHT = 1 / 512.0;
    private static final int LAYER_COUNT = 15;
    /** Bends at a fork draw over each other, so they take turns: each has every third layer. */
    private static final int BENDS_APART = 3;

    private RutLayers() {
    }

    /** @param rank the bend's place among the bends around it */
    public static double lift(int rank, int lineIndex) {
        int layer = rank % BENDS_APART + lineIndex * BENDS_APART;

        return (layer % LAYER_COUNT + 1) * LAYER_HEIGHT;
    }
}
