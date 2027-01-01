package net.forshen.createtrucksandstuff.ground;

/** A block or slab of ground that trucks sink into, and mostly players and animals too. */
public interface SinkingGround {
    /** How far a truck sinks into it, in blocks. */
    double sinkDepth();

    /** The shape of the tracks a road leaves in it. */
    RutProfile rutProfile();

    /** Whether players and animals sink to the block below. */
    boolean isBottomless();
}
