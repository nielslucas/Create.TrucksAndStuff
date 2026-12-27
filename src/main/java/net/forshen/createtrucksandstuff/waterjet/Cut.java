package net.forshen.createtrucksandstuff.waterjet;

/** One step of the Waterjet: the part it leaves and how many, and the water and time it takes. */
public record Cut<T, R>(T part, int count, int water, int duration, R recipe) {
}
