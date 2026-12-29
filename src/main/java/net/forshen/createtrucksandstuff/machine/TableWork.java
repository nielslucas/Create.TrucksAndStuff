package net.forshen.createtrucksandstuff.machine;

/** One job that a machine does with the items on its table. */
public interface TableWork {
    /** How much of the fluid in the machine's tank it takes. */
    int fluid();

    int duration();
}
