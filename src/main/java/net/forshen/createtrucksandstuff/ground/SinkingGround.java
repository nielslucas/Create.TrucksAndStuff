package net.forshen.createtrucksandstuff.ground;

/** A block or slab of mud or sand that trucks, players and animals sink into. */
public interface SinkingGround {
    /** How far a truck sinks into it, in blocks. */
    double sinkDepth();

    /** The shape of the tracks a road leaves in it. */
    RutProfile rutProfile();

    /** Whether players and animals sink to the block below. */
    boolean isBottomless();
}
