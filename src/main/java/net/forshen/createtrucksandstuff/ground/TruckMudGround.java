package net.forshen.createtrucksandstuff.ground;

/** A block or slab of mud that trucks, players and animals sink into. */
public interface TruckMudGround {
    /** How far a truck sinks into it, in blocks. */
    double sinkDepth();

    /** Whether players and animals sink to the block below. */
    boolean isBottomless();
}
