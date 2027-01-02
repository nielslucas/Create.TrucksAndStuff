package net.forshen.createtrucksandstuff.ground;

/** The shape across a track in soft ground, in pixels. */
public enum RutProfile {
    /** Sticks together: ragged sides that stand up. */
    MUD(4.5, 9.5, 1.5, 1.1, true, 2),
    /** Runs back from the sides: wider and rounder. */
    SAND(1, 10.5, 1, 0.9, false, 2),
    /** Firm enough for a shallow track only; where the grass is gone, the earth shows. */
    EARTH(4.5, 9.5, 1.5, 0.6, true, 1),
    /** Pressed flat: an even bottom with steep, straight sides. */
    SNOW(7, 9, 0.5, 0.5, true, 2);

    /** The widest a track gets to each side of its middle. */
    static final double REACH = 12;

    /** To each side the middle of the track is flat this far, and from there it comes up to the edge. */
    final double flat;
    final double halfWidth;
    /** How far the edge wanders in and out. */
    final double edgeLumps;
    /** How much the bottom goes up and down. */
    final double bottomLumps;
    /** Whether its small steps have a shaded side; without it they flow together into a slope. */
    public final boolean hasShadedSteps;
    /** From this deep on the bottom looks different: wet mud, darker sand from below, bare earth or pressed snow. */
    public final int bottomFrom;

    RutProfile(double flat, double halfWidth, double edgeLumps, double bottomLumps,
        boolean hasShadedSteps, int bottomFrom) {
        this.flat = flat;
        this.halfWidth = halfWidth;
        this.edgeLumps = edgeLumps;
        this.bottomLumps = bottomLumps;
        this.hasShadedSteps = hasShadedSteps;
        this.bottomFrom = bottomFrom;
    }
}
